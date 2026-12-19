// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * /spectate <игрок>, /spectate stop, /spectate pov. Регистрируется, только если встроенное наблюдение включено
 * (то есть мод AdminScope не установлен). Кнопки панели вызывают SpectateService напрямую, не через эту команду.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class SpectateCommands {
    private SpectateCommands() {}

    private static boolean allowed(CommandSourceStack src) {
        return src.getEntity() instanceof ServerPlayer player && SpectateService.hasAccess(player);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (!SpectateService.enabled()) return;
        event.getDispatcher().register(Commands.literal("spectate")
                .requires(SpectateCommands::allowed)
                .then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    return SpectateService.start(admin, target) ? 1 : 0;
                }))
                .then(Commands.literal("stop").executes(ctx ->
                        SpectateService.stop(ctx.getSource().getPlayerOrException(), null) ? 1 : 0))
                .then(Commands.literal("pov").executes(ctx ->
                        SpectateService.pov(ctx.getSource().getPlayerOrException()) ? 1 : 0)));
    }
}
