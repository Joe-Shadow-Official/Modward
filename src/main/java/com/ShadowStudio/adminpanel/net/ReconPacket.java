// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.server.ReconService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент -> сервер: действие наблюдения над игроком. type: spectate / inv / echest / curios / curios_cosmetic. */
public record ReconPacket(String type, String target) {
    public static void encode(ReconPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.type, 16);
        buf.writeUtf(pkt.target, 32);
    }

    public static ReconPacket decode(FriendlyByteBuf buf) {
        return new ReconPacket(buf.readUtf(16), buf.readUtf(32));
    }

    public static void handle(ReconPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer sender = c.getSender();
        c.enqueueWork(() -> {
            if (sender != null) ReconService.handle(sender, pkt.type(), pkt.target());
        });
        c.setPacketHandled(true);
    }
}
