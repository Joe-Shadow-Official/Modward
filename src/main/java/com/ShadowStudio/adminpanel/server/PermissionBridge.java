// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Проверка прав игрока.
 *
 * 1. Оператор (уровень из конфига и выше) - всегда можно.
 * 2. Иначе спрашиваем у Bukkit (на Arclight это LuckPerms): Bukkit.getPlayer(uuid).hasPermission(узел).
 *    Bukkit API вызывается через рефлексию, поэтому мод компилируется без него и на чистом Forge просто
 *    даёт доступ только операторам.
 */
public final class PermissionBridge {
    private static boolean initialized = false;
    private static Class<?> bukkitClass;
    private static Method getPlayer;
    private static Method hasPermission;
    private static boolean failureLogged = false;

    private PermissionBridge() {}

    public static boolean has(ServerPlayer player, String node) {
        return isOp(player) || bukkitHas(player, node);
    }

    public static boolean isOp(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        return server != null && server.getProfilePermissions(player.getGameProfile()) >= AdminPanelConfig.OP_LEVEL.get();
    }

    public static boolean bukkitHas(ServerPlayer player, String node) {
        init();
        if (getPlayer == null) return false;
        try {
            Object bukkitPlayer = getPlayer.invoke(null, player.getUUID());
            if (bukkitPlayer == null) return false;
            return (Boolean) hasPermission.invoke(bukkitPlayer, node);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!failureLogged) {
                failureLogged = true;
                AdminPanelMod.LOGGER.error("Bukkit permission check failed", e);
            }
            return false;
        }
    }

    /** Класс org.bukkit.Bukkit или null, если Bukkit API недоступен. */
    public static Class<?> bukkitClass() {
        init();
        return bukkitClass;
    }

    public static boolean bukkitAvailable() {
        init();
        return getPlayer != null;
    }

    private static synchronized void init() {
        if (initialized) return;
        initialized = true;
        ClassLoader[] loaders = {
                PermissionBridge.class.getClassLoader(),
                Thread.currentThread().getContextClassLoader(),
                ServerPlayer.class.getClassLoader(),
                ClassLoader.getSystemClassLoader()
        };
        for (ClassLoader cl : loaders) {
            if (cl == null) continue;
            try {
                Class<?> bukkit = Class.forName("org.bukkit.Bukkit", false, cl);
                Class<?> permissible = Class.forName("org.bukkit.permissions.Permissible", false, cl);
                bukkitClass = bukkit;
                getPlayer = bukkit.getMethod("getPlayer", UUID.class);
                hasPermission = permissible.getMethod("hasPermission", String.class);
                AdminPanelMod.LOGGER.info("Bukkit permission bridge enabled");
                return;
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // пробуем следующий загрузчик классов
            }
        }
        AdminPanelMod.LOGGER.warn("Bukkit API not reachable from the mod: only operators will pass permission checks");
    }
}
