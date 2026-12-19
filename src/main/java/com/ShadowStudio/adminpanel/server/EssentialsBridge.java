// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelMod;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Мост к плагину EssentialsX через рефлексию (мод компилируется без его классов).
 * Все вызовы идут из серверного потока. Любая ошибка превращается в "нет данных", а не в падение.
 */
public final class EssentialsBridge {
    private static final Map<String, Optional<Method>> METHODS = new ConcurrentHashMap<>();
    private static boolean failureLogged = false;

    private EssentialsBridge() {}

    /** Объект плагина Essentials или null, если он не найден. */
    public static Object plugin() {
        try {
            Class<?> bukkit = PermissionBridge.bukkitClass();
            if (bukkit == null) return null;
            Object pluginManager = bukkit.getMethod("getPluginManager").invoke(null);
            Class<?> pmClass = Class.forName("org.bukkit.plugin.PluginManager", false, bukkit.getClassLoader());
            return pmClass.getMethod("getPlugin", String.class).invoke(pluginManager, "Essentials");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            logOnce(e);
            return null;
        }
    }

    public static String version() {
        try {
            Object essentials = plugin();
            if (essentials == null) return null;
            Object description = essentials.getClass().getMethod("getDescription").invoke(essentials);
            return String.valueOf(description.getClass().getMethod("getVersion").invoke(description));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Объект Essentials-пользователя (com.earth2me.essentials.User) или null. */
    public static Object user(UUID uuid) {
        try {
            Object essentials = plugin();
            if (essentials == null) return null;
            Method getUser = null;
            for (Class<?> param : new Class<?>[]{UUID.class, Object.class}) {
                try {
                    getUser = essentials.getClass().getMethod("getUser", param);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // пробуем следующую сигнатуру
                }
            }
            return getUser == null ? null : getUser.invoke(essentials, uuid);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            logOnce(e);
            return null;
        }
    }

    /** UUID всех игроков, известных Essentials, или null, если получить не удалось. */
    public static List<UUID> allUserIds() {
        try {
            Object essentials = plugin();
            if (essentials == null) return null;
            Object userMap = essentials.getClass().getMethod("getUserMap").invoke(essentials);
            Object ids = userMap.getClass().getMethod("getAllUniqueUsers").invoke(userMap);
            List<UUID> out = new ArrayList<>();
            for (Object o : (Collection<?>) ids) {
                if (o instanceof UUID u) out.add(u);
            }
            return out;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            logOnce(e);
            return null;
        }
    }

    /** Вызывает метод без аргументов; null, если метода нет или он упал. */
    public static Object call(Object target, String method) {
        if (target == null) return null;
        Optional<Method> m = METHODS.computeIfAbsent(target.getClass().getName() + "#" + method, k -> {
            try {
                return Optional.of(target.getClass().getMethod(method));
            } catch (NoSuchMethodException e) {
                return Optional.empty();
            }
        });
        if (m.isEmpty()) return null;
        try {
            return m.get().invoke(target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static boolean hasMethod(Object target, String method) {
        if (target == null) return false;
        try {
            target.getClass().getMethod(method);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** В муте ли игрок. Optional.empty(), если Essentials недоступен. */
    public static Optional<Boolean> isMuted(UUID uuid) {
        Object user = user(uuid);
        Object muted = call(user, "isMuted");
        return muted instanceof Boolean b ? Optional.of(b) : Optional.empty();
    }

    private static void logOnce(Throwable e) {
        if (!failureLogged) {
            failureLogged = true;
            AdminPanelMod.LOGGER.warn("EssentialsX bridge problem: {}", e.toString());
        }
    }
}
