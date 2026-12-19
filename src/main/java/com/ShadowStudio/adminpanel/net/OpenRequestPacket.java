// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.server.PanelService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент -> сервер: "хочу открыть панель, скажи, что мне доступно". */
public record OpenRequestPacket() {
    public static void encode(OpenRequestPacket pkt, FriendlyByteBuf buf) {}

    public static OpenRequestPacket decode(FriendlyByteBuf buf) { return new OpenRequestPacket(); }

    public static void handle(OpenRequestPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer sender = c.getSender();
        c.enqueueWork(() -> {
            if (sender != null) PanelService.sendState(sender);
        });
        c.setPacketHandled(true);
    }
}
