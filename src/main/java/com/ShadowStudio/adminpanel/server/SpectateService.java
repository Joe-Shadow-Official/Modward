// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
// Contains logic ported from AdminScope, (c) 2026 Abdo9616, MIT License: see LICENSE_AdminScope
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Встроенное наблюдение за игроком. Логика (режим наблюдателя + камера на цели, сохранение и возврат позиции,
 * пауза между наблюдениями, проверка опасности, лимит свободной камеры, откат достижений, восстановление после
 * выхода) перенесена из мода AdminScope (c) 2026 Abdo9616, MIT License, см. LICENSE_AdminScope. Код написан заново
 * под официальные имена Minecraft и права панели; поведение упрощено.
 *
 * Включается автоматически только если мод AdminScope НЕ установлен (иначе команды /spectate конфликтовали бы).
 * Права: узел rc_spectate из config/adminpanel.toml (теги не нужны). Все вызовы - из серверного потока.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class SpectateService {
    public record Session(UUID admin, UUID target, String targetName, double x, double y, double z,
                          float yaw, float pitch, String gameMode, String dimension, long start) {}

    private static final int CAMERA_LOCK_TICKS = 20;
    private static final int RESTORE_DELAY_TICKS = 40;
    private static final long WARN_INTERVAL_MS = 1500L;

    private static final Map<UUID, Session> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN_UNTIL = new HashMap<>();
    private static final Map<UUID, Set<ResourceLocation>> ADVANCEMENT_SNAPSHOT = new HashMap<>();
    private static final Map<UUID, Long> WARN_UNTIL = new HashMap<>();
    private static final Map<UUID, Integer> CAMERA_LOCK = new HashMap<>();
    private static final Map<UUID, Integer> RESTORE_DELAY = new HashMap<>();
    private static int tickCounter = 0;

    private SpectateService() {}

    /** Работает ли встроенное наблюдение (включено в конфиге и AdminScope не установлен). */
    public static boolean enabled() {
        return AdminPanelConfig.SPECTATE_ENABLED.get() && !ModList.get().isLoaded("adminscope");
    }

    public static boolean hasAccess(ServerPlayer player) {
        return PermissionBridge.has(player, AdminPanelConfig.permission(PanelAction.RC_SPECTATE));
    }

    public static boolean isSpectating(UUID admin) {
        return ACTIVE.containsKey(admin);
    }

    // ------------------------------------------------------------------ старт / пов / стоп

    public static boolean start(ServerPlayer admin, ServerPlayer target) {
        if (target == null) {
            message(admin, "Игрок не найден или не в сети", false);
            return false;
        }
        UUID adminId = admin.getUUID();
        if (adminId.equals(target.getUUID())) {
            message(admin, "Нельзя наблюдать за самим собой", false);
            return false;
        }
        if (SpectateStore.has(adminId) && !ACTIVE.containsKey(adminId)) {
            message(admin, "Идёт восстановление вашей позиции после перезахода, подождите пару секунд", false);
            return false;
        }
        if (ACTIVE.containsKey(adminId)) {
            message(admin, "Вы уже наблюдаете за игроком. Сначала выйдите из наблюдения", false);
            return false;
        }
        if (ACTIVE.containsKey(target.getUUID())) {
            message(admin, "Этот игрок сам наблюдает за другим игроком", false);
            return false;
        }
        long wait = cooldownRemainingSeconds(adminId);
        if (wait > 0) {
            message(admin, "Подождите " + wait + " с. до следующего наблюдения", false);
            return false;
        }
        if (AdminPanelConfig.SPECTATE_PREVENT_DANGER.get() && inDanger(admin)) {
            message(admin, "Нельзя начать наблюдение в бою или рядом с враждебными мобами", false);
            return false;
        }

        MinecraftServer server = admin.getServer();
        endSessionsWatching(admin, server);

        Session session = new Session(adminId, target.getUUID(), target.getGameProfile().getName(),
                admin.getX(), admin.getY(), admin.getZ(), admin.getYRot(), admin.getXRot(),
                admin.gameMode.getGameModeForPlayer().getName(), admin.level().dimension().location().toString(),
                System.currentTimeMillis());
        ADVANCEMENT_SNAPSHOT.put(adminId, snapshotAdvancements(admin));
        ACTIVE.put(adminId, session);
        SpectateStore.put(session);
        CAMERA_LOCK.put(adminId, CAMERA_LOCK_TICKS);

        admin.setGameMode(GameType.SPECTATOR);
        if (!admin.level().dimension().equals(target.level().dimension())) {
            teleport(admin, target.serverLevel(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
        }
        admin.setCamera(target);

        message(admin, "Вы наблюдаете за " + session.targetName() + ". Выйти: панель → Наблюдение → «Выйти из наблюдения» или /spectate stop", false);
        AuditLog.log(admin.getGameProfile().getName(), "SPECTATE_START", session.targetName());
        return true;
    }

    /** Вернуть камеру на вид наблюдаемого игрока. */
    public static boolean pov(ServerPlayer admin) {
        Session session = ACTIVE.get(admin.getUUID());
        if (session == null) {
            message(admin, "Вы сейчас ни за кем не наблюдаете", false);
            return false;
        }
        ServerPlayer target = admin.getServer().getPlayerList().getPlayer(session.target());
        if (target == null) {
            message(admin, "Наблюдаемый игрок вышел с сервера", false);
            return false;
        }
        admin.setGameMode(GameType.SPECTATOR);
        if (!admin.level().dimension().equals(target.level().dimension())) {
            teleport(admin, target.serverLevel(), target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
        }
        admin.setCamera(target);
        CAMERA_LOCK.remove(admin.getUUID());
        message(admin, "Вы снова смотрите глазами " + session.targetName(), true);
        return true;
    }

    /** Закончить наблюдение и вернуть админа на сохранённое место. reason - необязательное сообщение. */
    public static boolean stop(ServerPlayer admin, String reason) {
        UUID adminId = admin.getUUID();
        Session session = ACTIVE.remove(adminId);
        if (session == null) {
            message(admin, "Вы сейчас ни за кем не наблюдаете", false);
            return false;
        }
        rollbackAdvancements(admin);
        ADVANCEMENT_SNAPSHOT.remove(adminId);
        CAMERA_LOCK.remove(adminId);
        WARN_UNTIL.remove(adminId);

        admin.setCamera(admin);
        restore(admin, session);
        SpectateStore.remove(adminId);
        COOLDOWN_UNTIL.put(adminId, System.currentTimeMillis() + AdminPanelConfig.SPECTATE_COOLDOWN.get() * 1000L);

        long seconds = (System.currentTimeMillis() - session.start()) / 1000L;
        message(admin, reason != null && !reason.isBlank() ? reason : "Наблюдение закончено (" + seconds + " с.)", false);
        AuditLog.log(admin.getGameProfile().getName(), "SPECTATE_STOP", session.targetName() + " | " + seconds + "s");
        return true;
    }

    /** Возвращает админа на место, где он был до начала наблюдения, и возвращает ему прежний режим игры. */
    private static void restore(ServerPlayer admin, Session session) {
        MinecraftServer server = admin.getServer();
        ResourceLocation id = ResourceLocation.tryParse(session.dimension());
        ServerLevel level = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) level = server.overworld();
        if (!teleport(admin, level, session.x(), session.y(), session.z(), session.yaw(), session.pitch())) {
            AdminPanelMod.LOGGER.warn("Could not return {} to the saved position", admin.getGameProfile().getName());
        }
        admin.setGameMode(GameType.byName(session.gameMode(), GameType.SURVIVAL));
    }

    private static void endSessionsWatching(ServerPlayer watched, MinecraftServer server) {
        for (Session s : new ArrayList<>(ACTIVE.values())) {
            if (!s.target().equals(watched.getUUID())) continue;
            ServerPlayer other = server.getPlayerList().getPlayer(s.admin());
            if (other != null) stop(other, "Наблюдение закончено: за этим игроком теперь наблюдает другой админ");
        }
    }

    // ------------------------------------------------------------------ события

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !enabled()) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        tickCounter++;

        // восстановление админов, которые вышли во время наблюдения и зашли снова
        if (!RESTORE_DELAY.isEmpty()) {
            for (UUID id : new ArrayList<>(RESTORE_DELAY.keySet())) {
                int left = RESTORE_DELAY.get(id) - 1;
                if (left > 0) {
                    RESTORE_DELAY.put(id, left);
                    continue;
                }
                RESTORE_DELAY.remove(id);
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                Session saved = SpectateStore.get(id);
                if (player != null && saved != null && !ACTIVE.containsKey(id)) {
                    restore(player, saved);
                    SpectateStore.remove(id);
                    message(player, "Вы вышли во время наблюдения: позиция и режим игры восстановлены", false);
                }
            }
        }

        if (ACTIVE.isEmpty()) return;
        for (Session session : new ArrayList<>(ACTIVE.values())) {
            ServerPlayer admin = server.getPlayerList().getPlayer(session.admin());
            if (admin == null) continue; // выход обрабатывается в onLogout
            if (!hasAccess(admin)) {
                stop(admin, "Наблюдение прекращено: у вас больше нет прав");
                continue;
            }
            ServerPlayer target = server.getPlayerList().getPlayer(session.target());
            if (target == null) {
                stop(admin, "Наблюдение прекращено: игрок вышел с сервера");
                continue;
            }
            if (admin.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
                CAMERA_LOCK.remove(admin.getUUID());
                continue; // режим сменили вручную: ничего не навязываем, выйти можно в любой момент
            }
            if (tickCounter % 20 == 0) rollbackAdvancements(admin);

            if (!admin.level().dimension().equals(target.level().dimension())) {
                teleport(admin, target.serverLevel(), target.getX(), target.getY(), target.getZ(), admin.getYRot(), admin.getXRot());
            }

            Integer lock = CAMERA_LOCK.get(admin.getUUID());
            if (lock != null) { // сразу после старта камера может сбиться: первые 20 тиков закрепляем её на цели
                admin.setCamera(target);
                if (lock <= 1) CAMERA_LOCK.remove(admin.getUUID());
                else CAMERA_LOCK.put(admin.getUUID(), lock - 1);
                continue;
            }
            enforceFreecamLimit(admin, target);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!enabled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();
        RESTORE_DELAY.remove(id);
        CAMERA_LOCK.remove(id);
        WARN_UNTIL.remove(id);
        if (ACTIVE.remove(id) != null) {
            // Состояние остаётся в SpectateStore: при следующем входе админ будет возвращён на место.
            rollbackAdvancements(player);
            ADVANCEMENT_SNAPSHOT.remove(id);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!enabled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (SpectateStore.has(player.getUUID()) && !ACTIVE.containsKey(player.getUUID())) {
            RESTORE_DELAY.put(player.getUUID(), RESTORE_DELAY_TICKS);
        }
    }

    // ------------------------------------------------------------------ вспомогательное

    private static void enforceFreecamLimit(ServerPlayer admin, ServerPlayer target) {
        double limit = AdminPanelConfig.SPECTATE_FREECAM_LIMIT.get();
        if (limit <= 0.0D) return;

        Entity camera = admin.getCamera();
        if (camera != target && camera != admin) { // камеру увели на чужую сущность: возвращаем на цель
            admin.setCamera(target);
            warn(admin, "Можно наблюдать только за выбранным игроком");
            return;
        }
        if (camera == target) return; // админ следует за целью, расстояние не растёт

        double dx = admin.getX() - target.getX();
        double dy = admin.getY() - target.getY();
        double dz = admin.getZ() - target.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist <= limit) return;

        if (dist > limit * 3.0D) { // улетел слишком далеко: возвращаем на вид игрока
            teleport(admin, target.serverLevel(), target.getX(), target.getY(), target.getZ(), admin.getYRot(), admin.getXRot());
            admin.setCamera(target);
            warn(admin, "Достигнут предел свободной камеры. Возвращаю на вид игрока");
        } else { // чуть дальше предела: ставим на границу
            double k = limit / dist;
            teleport(admin, target.serverLevel(), target.getX() + dx * k, target.getY() + dy * k, target.getZ() + dz * k,
                    admin.getYRot(), admin.getXRot());
            warn(admin, "Нельзя удаляться от игрока дальше " + Math.round(limit) + " блоков");
        }
    }

    /** В бою (получал урон от моба за последние 5 секунд) или рядом есть враждебные мобы. */
    private static boolean inDanger(ServerPlayer player) {
        if (player.getLastHurtByMobTimestamp() > player.tickCount - 100) return true;
        double radius = AdminPanelConfig.SPECTATE_DANGER_RADIUS.get();
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(radius))) {
            if (entity instanceof Monster) return true;
        }
        return false;
    }

    private static long cooldownRemainingSeconds(UUID adminId) {
        Long until = COOLDOWN_UNTIL.get(adminId);
        if (until == null) return 0L;
        long left = until - System.currentTimeMillis();
        if (left <= 0L) {
            COOLDOWN_UNTIL.remove(adminId);
            return 0L;
        }
        return (left + 999L) / 1000L;
    }

    private static boolean teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        try {
            return player.teleportTo(level, x, y, z, EnumSet.noneOf(RelativeMovement.class), yaw, pitch);
        } catch (RuntimeException e) {
            AdminPanelMod.LOGGER.warn("Teleport failed for {}: {}", player.getGameProfile().getName(), e.toString());
            return false;
        }
    }

    private static void warn(ServerPlayer admin, String text) {
        long now = System.currentTimeMillis();
        if (now < WARN_UNTIL.getOrDefault(admin.getUUID(), 0L)) return;
        WARN_UNTIL.put(admin.getUUID(), now + WARN_INTERVAL_MS);
        message(admin, text, true);
    }

    private static void message(ServerPlayer player, String text, boolean actionBar) {
        player.displayClientMessage(Component.literal(text), actionBar);
    }

    // ------------------------------------------------------------------ достижения

    /** Пока админ в режиме наблюдателя, он не должен получать достижения: запоминаем, какие были, и откатываем лишние. */
    private static Set<ResourceLocation> snapshotAdvancements(ServerPlayer player) {
        Set<ResourceLocation> done = new HashSet<>();
        try {
            PlayerAdvancements advancements = player.getAdvancements();
            for (Advancement advancement : player.getServer().getAdvancements().getAllAdvancements()) {
                AdvancementProgress progress = advancements.getOrStartProgress(advancement);
                if (progress.isDone()) done.add(advancement.getId());
            }
        } catch (RuntimeException e) {
            AdminPanelMod.LOGGER.warn("Could not snapshot advancements for {}", player.getGameProfile().getName(), e);
        }
        return done;
    }

    private static void rollbackAdvancements(ServerPlayer player) {
        Set<ResourceLocation> snapshot = ADVANCEMENT_SNAPSHOT.get(player.getUUID());
        if (snapshot == null) return;
        try {
            PlayerAdvancements advancements = player.getAdvancements();
            for (Advancement advancement : player.getServer().getAdvancements().getAllAdvancements()) {
                if (snapshot.contains(advancement.getId())) continue;
                AdvancementProgress progress = advancements.getOrStartProgress(advancement);
                if (!progress.isDone()) continue;
                List<String> criteria = new ArrayList<>();
                for (String criterion : progress.getCompletedCriteria()) criteria.add(criterion);
                for (String criterion : criteria) advancements.revoke(advancement, criterion);
            }
        } catch (RuntimeException e) {
            AdminPanelMod.LOGGER.warn("Could not roll back advancements for {}", player.getGameProfile().getName(), e);
        }
    }
}
