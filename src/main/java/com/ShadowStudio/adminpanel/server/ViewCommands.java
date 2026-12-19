// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * /view inv|echest|curios|curios_cosmetic <ник>. Регистрируется, только если встроенный просмотр включён
 * (то есть мод Inv View не установлен). Кнопки панели вызывают сервис напрямую.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class ViewCommands {
    private ViewCommands() {}

    private static boolean can(CommandSourceStack src, ViewMenu.Kind kind) {
        return src.getEntity() instanceof ServerPlayer player && InventoryViewService.enabled()
                && PermissionBridge.has(player, AdminPanelConfig.permission(InventoryViewService.actionOf(kind)));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (!InventoryViewService.enabled()) return;
        var root = Commands.literal("view");
        for (ViewMenu.Kind kind : ViewMenu.Kind.values()) {
            root.then(Commands.literal(kind.id())
                    .requires(src -> can(src, kind))
                    .then(Commands.argument("player", StringArgumentType.word()).executes(ctx ->
                            InventoryViewService.open(ctx.getSource().getPlayerOrException(),
                                    StringArgumentType.getString(ctx, "player"), kind) ? 1 : 0)));
        }
        event.getDispatcher().register(root);
    }
}
