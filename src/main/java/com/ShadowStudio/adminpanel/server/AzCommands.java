// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /az, /az back, /az bring <игрок>, /az return <игрок>. Права те же, что у кнопок панели. */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class AzCommands {
    private AzCommands() {}

    private static boolean can(CommandSourceStack src, PanelAction action) {
        return src.getEntity() instanceof ServerPlayer player && AzService.enabled()
                && PermissionBridge.has(player, AdminPanelConfig.permission(action));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("az")
                .requires(src -> can(src, PanelAction.AZ_GO))
                .executes(ctx -> AzService.go(ctx.getSource().getPlayerOrException()) ? 1 : 0)
                .then(Commands.literal("back")
                        .executes(ctx -> AzService.back(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("bring")
                        .requires(src -> can(src, PanelAction.AZ_BRING))
                        .then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            return AzService.bring(admin, target.getGameProfile().getName()) ? 1 : 0;
                        })))
                .then(Commands.literal("return")
                        .requires(src -> can(src, PanelAction.AZ_RETURN))
                        .then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            return AzService.returnPlayer(admin, target.getGameProfile().getName()) ? 1 : 0;
                        }))));
    }
}
