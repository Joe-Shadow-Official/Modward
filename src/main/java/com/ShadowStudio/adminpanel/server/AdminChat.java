// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.Lang;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Админ-чат: /a <сообщение>.
 * Писать и читать может тот, у кого есть узел из config/adminpanel.toml (permissions.adminChat, по умолчанию adminpanel.chat),
 * а также операторы.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class AdminChat {
    private static final int MAX_LENGTH = 256;

    private AdminChat() {}

    private static boolean canChat(CommandSourceStack src) {
        if (src.getEntity() instanceof ServerPlayer p) {
            return PermissionBridge.has(p, AdminPanelConfig.CHAT_PERMISSION.get());
        }
        return src.hasPermission(2); // консоль и командные блоки
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("a")
                .requires(AdminChat::canChat)
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> send(ctx.getSource(), StringArgumentType.getString(ctx, "message")))));

        // Диагностика (только операторы): /adminpanel check
        event.getDispatcher().register(Commands.literal("adminpanel")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("probe").executes(ctx -> Probe.run(ctx.getSource())))
                .then(Commands.literal("check").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    boolean bukkit = PermissionBridge.bukkitAvailable();
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            Lang.tr("check.bukkit", bukkit ? Lang.tr("check.found") : Lang.tr("check.not_found"), PermissionBridge.isOp(player))), false);
                    for (PanelAction a : PanelAction.values()) {
                        String node = AdminPanelConfig.permission(a);
                        boolean has = PermissionBridge.bukkitHas(player, node);
                        ctx.getSource().sendSuccess(() -> Component.literal(
                                Lang.tr("check.node", a.id(), node, has ? Lang.tr("check.yes") : Lang.tr("check.no"))), false);
                    }
                    String chatNode = AdminPanelConfig.CHAT_PERMISSION.get();
                    boolean chat = PermissionBridge.bukkitHas(player, chatNode);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            Lang.tr("check.chat", chatNode, chat ? Lang.tr("check.yes") : Lang.tr("check.no"))), false);
                    return 1;
                })));
    }

    private static int send(CommandSourceStack source, String raw) {
        String message = raw.replace('§', ' ').trim();
        if (message.length() > MAX_LENGTH) message = message.substring(0, MAX_LENGTH);
        if (message.isEmpty()) return 0;

        String senderName = source.getTextName();
        Component line = Component.literal(Lang.tr("adminchat.prefix")).withStyle(ChatFormatting.RED)
                .append(Component.literal(senderName).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(message).withStyle(ChatFormatting.WHITE));

        MinecraftServer server = source.getServer();
        String chatNode = AdminPanelConfig.CHAT_PERMISSION.get();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (PermissionBridge.has(p, chatNode)) {
                p.sendSystemMessage(line);
            }
        }
        server.sendSystemMessage(line); // копия в консоль сервера
        AuditLog.log(senderName, "ADMINCHAT", message);
        return 1;
    }
}
