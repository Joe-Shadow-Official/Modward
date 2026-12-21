// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.Lang;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.PanelAction;
import com.ShadowStudio.adminpanel.net.TeleportPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Телепортация через команды EssentialsX от имени админа: /tp, /tphere, /tppos.
 * Права проверяет и мод (узлы из config/adminpanel.toml), и сама команда.
 */
public final class TeleportService {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final Pattern NUMBER = Pattern.compile("^-?\\d{1,8}(\\.\\d{1,3})?$");
    private static final Pattern WORLD = Pattern.compile("^[A-Za-z0-9_.\\-]{1,40}$");
    private static final long MIN_INTERVAL_MS = 400L;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private TeleportService() {}

    public static void handle(ServerPlayer admin, TeleportPacket pkt) {
        long now = System.currentTimeMillis();
        Long last = LAST.get(admin.getUUID());
        if (last != null && now - last < MIN_INTERVAL_MS) return;
        LAST.put(admin.getUUID(), now);

        String adminName = admin.getGameProfile().getName();
        PanelAction action = switch (pkt.mode()) {
            case "to" -> PanelAction.T_TO;
            case "here" -> PanelAction.T_HERE;
            case "pos" -> PanelAction.T_POS;
            default -> null;
        };
        if (action == null) {
            AuditLog.log(adminName, "TELEPORT_UNKNOWN_MODE", pkt.mode());
            return;
        }
        if (!PermissionBridge.has(admin, AdminPanelConfig.permission(action))) {
            AuditLog.log(adminName, "TELEPORT_DENIED", action.id());
            fail(admin, Lang.tr("common.no_permission"));
            return;
        }

        String command;
        switch (action) {
            case T_TO, T_HERE -> {
                String target = pkt.target();
                if (!NAME.matcher(target).matches()) {
                    fail(admin, Lang.tr("common.invalid_nick"));
                    return;
                }
                if (target.equalsIgnoreCase(adminName)) {
                    fail(admin, Lang.tr("tp.self"));
                    return;
                }
                command = (action == PanelAction.T_TO ? "tp " : "tphere ") + target;
            }
            default -> {
                if (!NUMBER.matcher(pkt.x()).matches() || !NUMBER.matcher(pkt.y()).matches() || !NUMBER.matcher(pkt.z()).matches()) {
                    fail(admin, Lang.tr("tp.bad_coords"));
                    return;
                }
                String world = pkt.world().trim();
                if (!world.isEmpty() && !WORLD.matcher(world).matches()) {
                    fail(admin, Lang.tr("tp.bad_world"));
                    return;
                }
                command = "tppos " + pkt.x() + " " + pkt.y() + " " + pkt.z() + (world.isEmpty() ? "" : " 0 0 " + world);
            }
        }

        AuditLog.log(adminName, "TELEPORT", "/" + command);
        admin.getServer().getCommands().performPrefixedCommand(admin.createCommandSourceStack(), command);
    }

    private static void fail(ServerPlayer admin, String message) {
        admin.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
    }
}
