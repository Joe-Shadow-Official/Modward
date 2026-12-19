// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Админ-зона: отдельное измерение adminpanel:az (описано датапаком внутри мода).
 * Админ может уйти туда и вернуться, а также привести игрока "на допрос" и вернуть его обратно.
 * Место, откуда игрок ушёл, хранится на диске (AzStore). Граница зоны и защита от ломания/ударов/команд для игроков
 * без права на зону реализованы здесь: в 1.20.1 граница мира общая для всех измерений, поэтому своя.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class AzService {
    public static final ResourceKey<Level> AZ = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(AdminPanelMod.MODID, "az"));

    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final long MIN_INTERVAL_MS = 400L;
    private static final Map<UUID, Long> LAST = new HashMap<>();
    private static int tickCounter = 0;

    private AzService() {}

    public static boolean enabled() {
        return AdminPanelConfig.AZ_ENABLED.get();
    }

    /** Есть ли у игрока право на админ-зону (персонал). */
    public static boolean isStaff(ServerPlayer player) {
        return PermissionBridge.has(player, AdminPanelConfig.permission(PanelAction.AZ_GO));
    }

    public static boolean inAz(Entity entity) {
        return entity.level().dimension().equals(AZ);
    }

    // ------------------------------------------------------------------ панель

    public static void handle(ServerPlayer admin, String type, String target) {
        long now = System.currentTimeMillis();
        Long last = LAST.get(admin.getUUID());
        if (last != null && now - last < MIN_INTERVAL_MS) return;
        LAST.put(admin.getUUID(), now);

        String adminName = admin.getGameProfile().getName();
        PanelAction action = switch (type) {
            case "go" -> PanelAction.AZ_GO;
            case "back" -> PanelAction.AZ_BACK;
            case "bring" -> PanelAction.AZ_BRING;
            case "return" -> PanelAction.AZ_RETURN;
            default -> null;
        };
        if (action == null) {
            AuditLog.log(adminName, "AZ_UNKNOWN_TYPE", type);
            return;
        }
        if (!enabled()) {
            fail(admin, "Админ-зона отключена в конфиге");
            return;
        }
        if (!PermissionBridge.has(admin, AdminPanelConfig.permission(action))) {
            AuditLog.log(adminName, "AZ_DENIED", action.id());
            fail(admin, "У вас нет прав на это действие");
            return;
        }
        switch (action) {
            case AZ_GO -> go(admin);
            case AZ_BACK -> back(admin);
            case AZ_BRING -> bring(admin, target);
            default -> returnPlayer(admin, target);
        }
    }

    // ------------------------------------------------------------------ операции (права проверяет вызывающий)

    public static boolean go(ServerPlayer player) {
        ServerLevel az = level(player.getServer());
        if (az == null) {
            fail(player, "Админ-зона не загружена. Проверьте лог сервера (измерение adminpanel:az)");
            return false;
        }
        if (inAz(player)) {
            fail(player, "Вы уже в админ-зоне");
            return false;
        }
        AzStore.put(player.getUUID(), spotOf(player));
        teleportToSpawn(player, az);
        info(player, "Вы в админ-зоне. Вернуться: панель → Админ-зона → «Вернуться» или /az back");
        AuditLog.log(player.getGameProfile().getName(), "AZ_GO", "");
        return true;
    }

    public static boolean back(ServerPlayer player) {
        AzStore.Spot spot = AzStore.get(player.getUUID());
        if (spot == null) {
            fail(player, "Нет сохранённого места, куда можно вернуться");
            return false;
        }
        teleportBack(player, spot);
        AzStore.remove(player.getUUID());
        info(player, "Вы вернулись на прежнее место");
        AuditLog.log(player.getGameProfile().getName(), "AZ_BACK", "");
        return true;
    }

    public static boolean bring(ServerPlayer admin, String name) {
        ServerPlayer target = findPlayer(admin, name);
        if (target == null) return false;
        ServerLevel az = level(admin.getServer());
        if (az == null) {
            fail(admin, "Админ-зона не загружена. Проверьте лог сервера (измерение adminpanel:az)");
            return false;
        }
        if (inAz(target)) {
            fail(admin, name + " уже в админ-зоне");
            return false;
        }
        AzStore.put(target.getUUID(), spotOf(target));
        teleportToSpawn(target, az);
        target.sendSystemMessage(Component.literal("Вас вызвали в админ-зону для разговора с администрацией. Не покидайте её, пока вам не разрешат.")
                .withStyle(ChatFormatting.GOLD));
        info(admin, name + " перемещён в админ-зону. Вернуть: «Вернуть игрока обратно» или /az return " + name);
        AuditLog.log(admin.getGameProfile().getName(), "AZ_BRING", name);
        return true;
    }

    public static boolean returnPlayer(ServerPlayer admin, String name) {
        ServerPlayer target = findPlayer(admin, name);
        if (target == null) return false;
        AzStore.Spot spot = AzStore.get(target.getUUID());
        if (spot == null) {
            fail(admin, "Для " + name + " нет сохранённого места (его не приводили через админ-зону)");
            return false;
        }
        teleportBack(target, spot);
        AzStore.remove(target.getUUID());
        target.sendSystemMessage(Component.literal("Разговор окончен: вы возвращены на прежнее место.").withStyle(ChatFormatting.GREEN));
        info(admin, name + " возвращён на прежнее место");
        AuditLog.log(admin.getGameProfile().getName(), "AZ_RETURN", name);
        return true;
    }

    // ------------------------------------------------------------------ события

    /** Граница зоны: игрок не может уйти дальше borderRadius от центра (проверка каждые 5 тиков). */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled() || ++tickCounter % 5 != 0) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerLevel az = server.getLevel(AZ);
        if (az == null || az.players().isEmpty()) return;

        double cx = AdminPanelConfig.AZ_BORDER_CENTER_X.get();
        double cz = AdminPanelConfig.AZ_BORDER_CENTER_Z.get();
        double r = AdminPanelConfig.AZ_BORDER_RADIUS.get();
        for (ServerPlayer player : new ArrayList<>(az.players())) {
            double nx = Mth.clamp(player.getX(), cx - r, cx + r);
            double nz = Mth.clamp(player.getZ(), cz - r, cz + r);
            if (nx != player.getX() || nz != player.getZ()) {
                teleport(player, az, nx, player.getY(), nz, player.getYRot(), player.getXRot());
                player.displayClientMessage(Component.literal("Граница админ-зоны"), true);
            }
        }
    }

    private static boolean blocked(Entity entity) {
        return entity instanceof ServerPlayer player && enabled() && AdminPanelConfig.AZ_PROTECT.get()
                && inAz(player) && !isStaff(player);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (blocked(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (blocked(event.getEntity())) event.setCanceled(true);
    }

    /** В админ-зоне игроки без права на неё не бьют других; персонал тоже не бьёт игроков, чтобы не покалечить допрашиваемого. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!enabled() || !AdminPanelConfig.AZ_PROTECT.get()) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof ServerPlayer && blocked(attacker)) {
            event.setCanceled(true);
        } else if (attacker instanceof ServerPlayer && event.getEntity() instanceof ServerPlayer victim && inAz(victim)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        if (!enabled() || !AdminPanelConfig.AZ_BLOCK_COMMANDS.get()) return;
        CommandSourceStack source = event.getParseResults().getContext().getSource();
        if (source.getEntity() instanceof ServerPlayer player && inAz(player) && !isStaff(player)) {
            event.setCanceled(true);
            player.sendSystemMessage(Component.literal("В админ-зоне команды недоступны").withStyle(ChatFormatting.RED));
        }
    }

    // ------------------------------------------------------------------ вспомогательное

    private static ServerLevel level(MinecraftServer server) {
        return server.getLevel(AZ);
    }

    private static AzStore.Spot spotOf(ServerPlayer p) {
        return new AzStore.Spot(p.level().dimension().location().toString(), p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
    }

    private static void teleportToSpawn(ServerPlayer player, ServerLevel az) {
        teleport(player, az, AdminPanelConfig.AZ_SPAWN_X.get(), AdminPanelConfig.AZ_SPAWN_Y.get(), AdminPanelConfig.AZ_SPAWN_Z.get(),
                AdminPanelConfig.AZ_SPAWN_YAW.get().floatValue(), 0.0F);
    }

    private static void teleportBack(ServerPlayer player, AzStore.Spot spot) {
        MinecraftServer server = player.getServer();
        ResourceLocation id = ResourceLocation.tryParse(spot.dimension());
        ServerLevel level = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) level = server.overworld();
        teleport(player, level, spot.x(), spot.y(), spot.z(), spot.yaw(), spot.pitch());
    }

    private static boolean teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        try {
            return player.teleportTo(level, x, y, z, EnumSet.noneOf(RelativeMovement.class), yaw, pitch);
        } catch (RuntimeException e) {
            AdminPanelMod.LOGGER.warn("Teleport failed for {}: {}", player.getGameProfile().getName(), e.toString());
            return false;
        }
    }

    private static ServerPlayer findPlayer(ServerPlayer admin, String name) {
        if (!NAME.matcher(name).matches()) {
            fail(admin, "Некорректный ник игрока");
            return null;
        }
        if (name.equalsIgnoreCase(admin.getGameProfile().getName())) {
            fail(admin, "Выберите другого игрока");
            return null;
        }
        ServerPlayer target = admin.getServer().getPlayerList().getPlayerByName(name);
        if (target == null) fail(admin, "Игрок не найден или не в сети");
        return target;
    }

    private static void info(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GREEN));
    }

    private static void fail(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.RED));
    }
}
