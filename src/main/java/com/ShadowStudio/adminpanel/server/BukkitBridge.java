// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/** Чтение бан-листов через Bukkit API (рефлексия): там видны баны, выданные плагинами. */
public final class BukkitBridge {
    /** expires и created - миллисекунды; expires = 0 означает "навсегда". */
    public record BanInfo(String name, String reason, long expires, long created) {}

    private BukkitBridge() {}

    /** Баны из Bukkit-списков NAME и PROFILE. При ошибке бросает исключение (его покажет /adminpanel probe). */
    public static List<BanInfo> bans() throws ReflectiveOperationException {
        List<BanInfo> out = new ArrayList<>();
        for (String type : new String[]{"NAME", "PROFILE"}) {
            Collection<?> entries = entries(type);
            if (entries == null) continue;
            for (Object entry : entries) {
                Object target = EssentialsBridge.call(entry, "getTarget");
                if (target == null) target = EssentialsBridge.call(entry, "getBanTarget");
                if (target == null) continue;
                Object reason = EssentialsBridge.call(entry, "getReason");
                Object expiration = EssentialsBridge.call(entry, "getExpiration");
                Object created = EssentialsBridge.call(entry, "getCreated");
                out.add(new BanInfo(String.valueOf(target), reason == null ? "" : String.valueOf(reason),
                        expiration instanceof Date d ? d.getTime() : 0L,
                        created instanceof Date c ? c.getTime() : 0L));
            }
        }
        return out;
    }

    /**
     * Записывает бан в бан-лист Bukkit с указанным источником (кто забанил). expires = момент окончания в мс, 0 = навсегда.
     * Возвращает false, если сделать это не удалось. Игрока при этом нужно выгнать отдельно.
     */
    public static boolean addBan(String name, String reason, long expires, String source) {
        try {
            Class<?> bukkit = PermissionBridge.bukkitClass();
            if (bukkit == null) return false;
            ClassLoader cl = bukkit.getClassLoader();
            Class<?> typeClass = Class.forName("org.bukkit.BanList$Type", false, cl);
            Class<?> banListClass = Class.forName("org.bukkit.BanList", false, cl);
            Object banList = bukkit.getMethod("getBanList", typeClass).invoke(null, typeClass.getField("NAME").get(null));
            if (banList == null) return false;
            Method add = null;
            for (Method m : banListClass.getMethods()) {
                if (m.getName().equals("addBan") && m.getParameterCount() == 4 && m.getParameterTypes()[2] == Date.class) {
                    add = m;
                    break;
                }
            }
            if (add == null) return false;
            add.invoke(banList, name, reason, expires > 0 ? new Date(expires) : null, source);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** Количество записей в Bukkit-списке данного типа или -1, если такого типа/списка нет. */
    public static int count(String type) {
        try {
            Collection<?> entries = entries(type);
            return entries == null ? -1 : entries.size();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return -1;
        }
    }

    private static Collection<?> entries(String type) throws ReflectiveOperationException {
        Class<?> bukkit = PermissionBridge.bukkitClass();
        if (bukkit == null) return null;
        ClassLoader cl = bukkit.getClassLoader();
        Class<?> typeClass = Class.forName("org.bukkit.BanList$Type", false, cl);
        Class<?> banListClass = Class.forName("org.bukkit.BanList", false, cl);
        Object typeValue;
        try {
            typeValue = typeClass.getField(type).get(null);
        } catch (NoSuchFieldException e) {
            return null; // такого типа нет в этой версии API
        }
        Method getBanList = bukkit.getMethod("getBanList", typeClass);
        Object banList = getBanList.invoke(null, typeValue);
        if (banList == null) return null;
        Object entries = banListClass.getMethod("getBanEntries").invoke(banList);
        return (Collection<?>) entries;
    }
}
