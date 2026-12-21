// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.Lang;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Наблюдение: запускает команды AdminScope (spectate) и Inv View (view ...) для выбранного игрока.
 * Шаблоны команд лежат в config/adminpanel.toml, раздел [recon]; {player} заменяется проверенным ником.
 */
public final class ReconService {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final long MIN_INTERVAL_MS = 400L;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private ReconService() {}

    public static void handle(ServerPlayer admin, String type, String target) {
        long now = System.currentTimeMillis();
        Long last = LAST.get(admin.getUUID());
        if (last != null && now - last < MIN_INTERVAL_MS) return;
        LAST.put(admin.getUUID(), now);

        String adminName = admin.getGameProfile().getName();
        PanelAction action = switch (type) {
            case "spectate" -> PanelAction.RC_SPECTATE;
            case "inv" -> PanelAction.RC_INV;
            case "echest" -> PanelAction.RC_ECHEST;
            case "curios" -> PanelAction.RC_CURIOS;
            case "curios_cosmetic" -> PanelAction.RC_CURIOS_COSMETIC;
            default -> null;
        };
        if (action == null) {
            AuditLog.log(adminName, "RECON_UNKNOWN_TYPE", type);
            return;
        }
        if (!PermissionBridge.has(admin, AdminPanelConfig.permission(action))) {
            AuditLog.log(adminName, "RECON_DENIED", action.id());
            fail(admin, Lang.tr("common.no_permission"));
            return;
        }
        if (!NAME.matcher(target).matches()) {
            fail(admin, Lang.tr("common.invalid_nick"));
            return;
        }
        if (target.equalsIgnoreCase(adminName) && !InventoryViewService.handles(action)) {
            fail(admin, Lang.tr("recon.self"));
            return;
        }
        if (action == PanelAction.RC_SPECTATE && SpectateService.enabled()) {
            // встроенное наблюдение: вызываем напрямую, без команды и без тегов AdminScope
            SpectateService.start(admin, admin.getServer().getPlayerList().getPlayerByName(target));
            return;
        }
        if (InventoryViewService.handles(action) && InventoryViewService.enabled()) {
            // встроенный просмотр инвентарей: напрямую, без команды /view
            InventoryViewService.open(admin, target, InventoryViewService.kindOf(action));
            return;
        }
        String template = AdminPanelConfig.reconTemplate(action);
        if (template == null || template.isBlank()) {
            fail(admin, Lang.tr("recon.disabled"));
            return;
        }
        String command = template.trim().replace("{player}", target);
        if (command.startsWith("/")) command = command.substring(1);

        AuditLog.log(adminName, "RECON", "/" + command);
        admin.getServer().getCommands().performPrefixedCommand(admin.createCommandSourceStack(), command);
    }

    private static void fail(ServerPlayer admin, String message) {
        admin.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
    }
}
