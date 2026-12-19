// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.net.PanelStatePacket;
import com.ShadowStudio.adminpanel.net.RevokeListPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.HashSet;

public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    /** Сервер прислал, что доступно игроку. Нет доступных действий - окно не открываем. */
    public static void open(PanelStatePacket state) {
        Minecraft mc = Minecraft.getInstance();
        if (state.allowedIds().isEmpty()) {
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.translatable("adminpanel.no_access"), true);
            }
            return;
        }
        PanelContext ctx = new PanelContext(new HashSet<>(state.allowedIds()), state.rules(), state.durations());
        mc.setScreen(new MainScreen(ctx));
    }

    /** Сервер прислал список для окна снятия наказаний. */
    public static void onRevokeList(RevokeListPacket packet) {
        if (Minecraft.getInstance().screen instanceof RevokeScreen screen) {
            screen.setList(packet);
        }
    }
}
