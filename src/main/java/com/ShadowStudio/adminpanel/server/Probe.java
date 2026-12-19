// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.UUID;

/** /adminpanel probe: показывает, какие источники данных о банах и мутах доступны на этом сервере. */
public final class Probe {
    private Probe() {}

    public static int run(CommandSourceStack src) {
        MinecraftServer server = src.getServer();
        send(src, "== Диагностика источников ==");
        send(src, "Bukkit API: " + (PermissionBridge.bukkitAvailable() ? "найден" : "НЕ найден"));
        send(src, "Бан-лист сервера (vanilla): " + server.getPlayerList().getBans().getEntries().size() + " записей");
        send(src, "Bukkit BanList NAME: " + describeCount(BukkitBridge.count("NAME")));
        send(src, "Bukkit BanList PROFILE: " + describeCount(BukkitBridge.count("PROFILE")));
        try {
            send(src, "Баны через мост: " + BukkitBridge.bans().size() + " записей");
        } catch (ReflectiveOperationException | RuntimeException e) {
            send(src, "Баны через мост: ОШИБКА " + e);
        }

        String version = EssentialsBridge.version();
        if (version == null) {
            send(src, "EssentialsX: НЕ найден через Bukkit API");
        } else {
            send(src, "EssentialsX: найден, версия " + version);
            List<UUID> ids = EssentialsBridge.allUserIds();
            send(src, "Игроков в базе Essentials: " + (ids == null ? "не удалось получить" : ids.size()));
            if (ids != null && !ids.isEmpty()) {
                Object user = EssentialsBridge.user(ids.get(0));
                for (String m : new String[]{"isMuted", "getMuteTimeout", "getMuteReason", "getLastAccountName", "getName"}) {
                    send(src, "  метод User." + m + ": " + (EssentialsBridge.hasMethod(user, m) ? "есть" : "НЕТ"));
                }
            }
        }
        EssentialsScan.cached().ifPresentOrElse(
                list -> send(src, "Последнее сканирование мутов: найдено " + list.size()),
                () -> send(src, "Сканирование мутов ещё не проводилось (откройте «Снятие наказаний → Муты»)"));
        if (EssentialsScan.isScanning()) send(src, "Сканирование сейчас идёт");
        return 1;
    }

    private static String describeCount(int n) {
        return n < 0 ? "недоступен" : n + " записей";
    }

    private static void send(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
    }
}
