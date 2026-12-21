// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.Lang;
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
        send(src, Lang.tr("probe.title"));
        send(src, Lang.tr("probe.bukkit", PermissionBridge.bukkitAvailable() ? Lang.tr("probe.found") : Lang.tr("probe.not_found")));
        send(src, Lang.tr("probe.vanilla_bans", server.getPlayerList().getBans().getEntries().size()));
        send(src, "Bukkit BanList NAME: " + describeCount(BukkitBridge.count("NAME")));
        send(src, "Bukkit BanList PROFILE: " + describeCount(BukkitBridge.count("PROFILE")));
        try {
            send(src, Lang.tr("probe.bridge_bans", BukkitBridge.bans().size()));
        } catch (ReflectiveOperationException | RuntimeException e) {
            send(src, Lang.tr("probe.bridge_error", e));
        }

        String version = EssentialsBridge.version();
        if (version == null) {
            send(src, Lang.tr("probe.ess_missing"));
        } else {
            send(src, Lang.tr("probe.ess_found", version));
            List<UUID> ids = EssentialsBridge.allUserIds();
            send(src, Lang.tr("probe.ess_users", ids == null ? Lang.tr("probe.unavailable_get") : ids.size()));
            if (ids != null && !ids.isEmpty()) {
                Object user = EssentialsBridge.user(ids.get(0));
                for (String m : new String[]{"isMuted", "getMuteTimeout", "getMuteReason", "getLastAccountName", "getName"}) {
                    send(src, Lang.tr("probe.method", m, EssentialsBridge.hasMethod(user, m) ? Lang.tr("probe.present") : Lang.tr("probe.missing")));
                }
            }
        }
        EssentialsScan.cached().ifPresentOrElse(
                list -> send(src, Lang.tr("probe.mute_scan", list.size())),
                () -> send(src, Lang.tr("probe.mute_scan_none")));
        if (EssentialsScan.isScanning()) send(src, Lang.tr("probe.scanning"));
        return 1;
    }

    private static String describeCount(int n) {
        return n < 0 ? Lang.tr("probe.unavailable") : Lang.tr("probe.entries", n);
    }

    private static void send(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
    }
}
