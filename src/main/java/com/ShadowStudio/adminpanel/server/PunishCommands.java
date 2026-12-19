// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** /warns <ник> - история предупреждений. Доступна тем же, кто может выдавать варны. */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class PunishCommands {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final int SHOWN = 10;

    private PunishCommands() {}

    private static boolean canView(CommandSourceStack src) {
        if (src.getEntity() instanceof ServerPlayer p) {
            return PermissionBridge.has(p, AdminPanelConfig.permission(PanelAction.P_WARN));
        }
        return src.hasPermission(2);
    }

    private static String statusText(WarnStore.Warn w) {
        return switch (w.status) {
            case WarnStore.ACTIVE -> "ДЕЙСТВУЕТ";
            case WarnStore.EXPIRED -> "погашен по сроку (" + DATE.format(Instant.ofEpochMilli(w.closedAt)) + ")";
            case WarnStore.USED -> "погашен автобаном (" + DATE.format(Instant.ofEpochMilli(w.closedAt)) + ")";
            case WarnStore.REMOVED -> "снят: " + w.closedBy + " (" + DATE.format(Instant.ofEpochMilli(w.closedAt)) + ")";
            default -> w.status;
        };
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("warns")
                .requires(PunishCommands::canView)
                .then(Commands.argument("player", StringArgumentType.word()).executes(ctx -> {
                    String name = StringArgumentType.getString(ctx, "player");
                    List<WarnStore.Warn> history = WarnStore.history(name);
                    if (history.isEmpty()) {
                        ctx.getSource().sendSuccess(() -> Component.literal("У " + name + " нет предупреждений"), false);
                        return 0;
                    }
                    long activeCount = history.stream().filter(WarnStore.Warn::active).count();
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "Предупреждения " + name + ": действующих " + activeCount + ", всего " + history.size()
                                    + (history.size() > SHOWN ? " (последние " + SHOWN + ")" : "")), false);
                    for (WarnStore.Warn w : history.subList(Math.max(0, history.size() - SHOWN), history.size())) {
                        ctx.getSource().sendSuccess(() -> Component.literal(
                                DATE.format(Instant.ofEpochMilli(w.time)) + " | " + w.admin + ": " + w.reason + " | " + statusText(w)), false);
                    }
                    return history.size();
                })));
    }
}
