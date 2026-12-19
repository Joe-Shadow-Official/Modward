// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.server.PanelService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент -> сервер: "выполни действие с таким id" (arg - необязательный параметр, например скорость). Права проверяются на сервере заново. */
public record RunActionPacket(String actionId, String arg) {
    public static void encode(RunActionPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.actionId, 64);
        buf.writeUtf(pkt.arg, 32);
    }

    public static RunActionPacket decode(FriendlyByteBuf buf) {
        return new RunActionPacket(buf.readUtf(64), buf.readUtf(32));
    }

    public static void handle(RunActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer sender = c.getSender();
        c.enqueueWork(() -> {
            if (sender != null) PanelService.run(sender, pkt.actionId(), pkt.arg());
        });
        c.setPacketHandled(true);
    }
}
