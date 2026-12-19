// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
// Contains logic ported from Inv View, (c) RazorPlay01, MIT License: see LICENSE_InvView
package com.ShadowStudio.adminpanel.server;

import com.mojang.authlib.GameProfile;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Просмотр и правка инвентарей игроков (в сети и НЕ в сети): обычный, эндер-сундук, аксессуары Curios и их косметика.
 * Заменяет мод Inv View: включается автоматически только если мод Inv View (inv_view) НЕ установлен.
 * Логика (загрузка данных офлайн-игрока, окно со слотами цели, блокировка от одновременного открытия, сохранение данных,
 * закрытие окна при входе и выходе цели) перенесена из Inv View (c) RazorPlay01, MIT License, см. LICENSE_InvView.
 * Код написан заново под официальные имена Minecraft и права панели.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class InventoryViewService {
    private record Target(ServerPlayer player, boolean offlineCopy) {}

    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final Map<String, Set<UUID>> LOCKS = new ConcurrentHashMap<>();

    private InventoryViewService() {}

    public static boolean enabled() {
        return AdminPanelConfig.INV_VIEW_ENABLED.get() && !ModList.get().isLoaded("inv_view");
    }

    /** Действия панели, которые обслуживает этот сервис. */
    public static boolean handles(PanelAction action) {
        return action == PanelAction.RC_INV || action == PanelAction.RC_ECHEST
                || action == PanelAction.RC_CURIOS || action == PanelAction.RC_CURIOS_COSMETIC;
    }

    public static ViewMenu.Kind kindOf(PanelAction action) {
        return switch (action) {
            case RC_INV -> ViewMenu.Kind.INV;
            case RC_ECHEST -> ViewMenu.Kind.ECHEST;
            case RC_CURIOS -> ViewMenu.Kind.CURIOS;
            default -> ViewMenu.Kind.CURIOS_COSMETIC;
        };
    }

    public static PanelAction actionOf(ViewMenu.Kind kind) {
        return switch (kind) {
            case INV -> PanelAction.RC_INV;
            case ECHEST -> PanelAction.RC_ECHEST;
            case CURIOS -> PanelAction.RC_CURIOS;
            case CURIOS_COSMETIC -> PanelAction.RC_CURIOS_COSMETIC;
        };
    }

    /** Может ли зритель менять содержимое (иначе окно только для просмотра). */
    public static boolean canEdit(ServerPlayer viewer) {
        String node = AdminPanelConfig.INV_EDIT_PERMISSION.get();
        return node.isBlank() || PermissionBridge.has(viewer, node);
    }

    // ------------------------------------------------------------------ открыть

    /** Права на просмотр проверяет вызывающий. */
    public static boolean open(ServerPlayer viewer, String targetName, ViewMenu.Kind kind) {
        if (!NAME.matcher(targetName).matches()) {
            fail(viewer, "Некорректный ник игрока");
            return false;
        }
        MinecraftServer server = viewer.getServer();
        Target target = resolve(server, viewer, targetName);
        if (target == null) return false;

        UUID targetId = target.player().getUUID();
        if (kind == ViewMenu.Kind.INV && targetId.equals(viewer.getUUID())) {
            fail(viewer, "Свой инвентарь так открыть нельзя");
            return false;
        }
        if ((kind == ViewMenu.Kind.CURIOS || kind == ViewMenu.Kind.CURIOS_COSMETIC)
                && CuriosBridge.slots(target.player(), kind == ViewMenu.Kind.CURIOS_COSMETIC).isEmpty()) {
            if (!CuriosBridge.installed()) {
                fail(viewer, "Аксессуары недоступны: мод Curios не установлен");
            } else if (CuriosBridge.lastProblem() != null) {
                fail(viewer, "Не удалось прочитать слоты Curios (подробности в логе сервера, строка «Curios bridge problem»)");
            } else {
                fail(viewer, "У игрока нет слотов аксессуаров");
            }
            return false;
        }
        if (!lock(targetId, kind)) {
            fail(viewer, "Этот инвентарь уже открыт другим администратором");
            return false;
        }

        boolean edit = canEdit(viewer);
        Component title = Component.literal(kind.title() + ": " + target.player().getGameProfile().getName() + (edit ? "" : " (только просмотр)"));
        try {
            OptionalInt opened = viewer.openMenu(new SimpleMenuProvider(
                    (id, inventory, player) -> new ViewMenu(id, viewer, target.player(), target.offlineCopy(), kind, edit), title));
            if (opened.isEmpty()) {
                unlock(targetId, kind);
                return false;
            }
        } catch (RuntimeException e) {
            unlock(targetId, kind);
            AdminPanelMod.LOGGER.error("Could not open inventory view", e);
            fail(viewer, "Не удалось открыть окно: " + e.getMessage());
            return false;
        }
        AuditLog.log(viewer.getGameProfile().getName(), "VIEW_" + kind.id().toUpperCase(), targetName + (edit ? " | edit" : " | read-only"));
        return true;
    }

    /** Игрок в сети или копия данных офлайн-игрока. Сообщает администратору о причине, если не вышло. */
    private static Target resolve(MinecraftServer server, ServerPlayer viewer, String name) {
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) return new Target(online, false);

        Optional<GameProfile> profile = server.getProfileCache().get(name);
        if (profile.isEmpty()) {
            fail(viewer, "Игрок не найден (его нет в кэше профилей сервера)");
            return null;
        }
        try {
            ServerPlayer copy = server.getPlayerList().getPlayerForLogin(profile.get());
            CompoundTag data = server.getPlayerList().load(copy);
            if (data == null) {
                fail(viewer, "У игрока нет сохранённых данных");
                return null;
            }
            ResourceLocation dimension = ResourceLocation.tryParse(data.getString("Dimension"));
            ServerLevel level = dimension == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
            copy.setServerLevel(level != null ? level : server.overworld());
            return new Target(copy, true);
        } catch (RuntimeException e) {
            AdminPanelMod.LOGGER.error("Could not load offline player data for {}", name, e);
            fail(viewer, "Не удалось загрузить данные игрока: " + e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------ блокировки и сохранение

    private static String lockKey(ViewMenu.Kind kind) {
        return kind.id();
    }

    private static boolean lock(UUID target, ViewMenu.Kind kind) {
        return LOCKS.computeIfAbsent(lockKey(kind), k -> ConcurrentHashMap.newKeySet()).add(target);
    }

    private static void unlock(UUID target, ViewMenu.Kind kind) {
        Set<UUID> set = LOCKS.get(lockKey(kind));
        if (set != null) set.remove(target);
    }

    /** Вызывается при закрытии окна: снимает блокировку и сохраняет данные офлайн-игрока. */
    static void release(ViewMenu menu) {
        unlock(menu.targetId(), menu.kind());
        if (menu.offlineCopy()) {
            savePlayerData(menu.target().getServer(), menu.target());
        }
    }

    /** Записывает данные игрока в playerdata/<uuid>.dat (временный файл, затем замена с резервной копией .dat_old). */
    private static void savePlayerData(MinecraftServer server, ServerPlayer player) {
        try {
            Path dir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
            File dirFile = dir.toFile();
            CompoundTag tag = player.saveWithoutId(new CompoundTag());
            File temp = File.createTempFile(player.getStringUUID() + "-", ".dat", dirFile);
            try (FileOutputStream out = new FileOutputStream(temp)) {
                NbtIo.writeCompressed(tag, out);
            }
            File current = new File(dirFile, player.getStringUUID() + ".dat");
            File backup = new File(dirFile, player.getStringUUID() + ".dat_old");
            Util.safeReplaceFile(current.toPath(), temp.toPath(), backup.toPath());
        } catch (Exception e) {
            AdminPanelMod.LOGGER.warn("Failed to save player data for {}: {}", player.getGameProfile().getName(), e.toString());
        }
    }

    // ------------------------------------------------------------------ вход и выход цели

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        closeViewsOf(event.getEntity(), "вошёл на сервер");
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        closeViewsOf(event.getEntity(), "вышел с сервера");
    }

    /** Окна, открытые на игрока, закрываются (при закрытии офлайн-копия сохраняется). */
    private static void closeViewsOf(net.minecraft.world.entity.player.Player player, String reason) {
        if (!(player instanceof ServerPlayer joined) || joined.getServer() == null) return;
        for (ServerPlayer viewer : new ArrayList<>(joined.getServer().getPlayerList().getPlayers())) {
            if (viewer.containerMenu instanceof ViewMenu menu && menu.targetId().equals(joined.getUUID())) {
                viewer.closeContainer();
                viewer.sendSystemMessage(Component.literal("Окно закрыто: игрок " + joined.getGameProfile().getName() + " " + reason)
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    private static void fail(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.RED));
    }
}
