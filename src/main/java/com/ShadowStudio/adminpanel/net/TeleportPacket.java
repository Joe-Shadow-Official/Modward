// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.server.TeleportService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Клиент -> сервер: телепортация.
 * mode: "to" (я к игроку target), "here" (игрок target ко мне), "pos" (я по координатам x y z, world необязателен).
 */
public record TeleportPacket(String mode, String target, String x, String y, String z, String world) {
    public static void encode(TeleportPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.mode, 8);
        buf.writeUtf(pkt.target, 32);
        buf.writeUtf(pkt.x, 16);
        buf.writeUtf(pkt.y, 16);
        buf.writeUtf(pkt.z, 16);
        buf.writeUtf(pkt.world, 48);
    }

    public static TeleportPacket decode(FriendlyByteBuf buf) {
        return new TeleportPacket(buf.readUtf(8), buf.readUtf(32), buf.readUtf(16), buf.readUtf(16), buf.readUtf(16), buf.readUtf(48));
    }

    public static void handle(TeleportPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer sender = c.getSender();
        c.enqueueWork(() -> {
            if (sender != null) TeleportService.handle(sender, pkt);
        });
        c.setPacketHandled(true);
    }
}
