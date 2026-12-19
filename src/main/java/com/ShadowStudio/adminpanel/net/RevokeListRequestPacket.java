// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.server.RevokeService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент -> сервер: пришли список для категории (ban / mute / warn). */
public record RevokeListRequestPacket(String category) {
    public static void encode(RevokeListRequestPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.category, 16);
    }

    public static RevokeListRequestPacket decode(FriendlyByteBuf buf) {
        return new RevokeListRequestPacket(buf.readUtf(16));
    }

    public static void handle(RevokeListRequestPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer sender = c.getSender();
        c.enqueueWork(() -> {
            if (sender != null) RevokeService.sendList(sender, pkt.category());
        });
        c.setPacketHandled(true);
    }
}
