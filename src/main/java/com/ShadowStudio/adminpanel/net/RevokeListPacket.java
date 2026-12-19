// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Сервер -> клиент: список ников и пояснение к каждому (причина, срок, число варнов). scanning = сервер ещё собирает данные. */
public record RevokeListPacket(String category, List<String> names, List<String> infos, boolean scanning) {
    public static final int MAX = 500;

    public static void encode(RevokeListPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.category, 16);
        buf.writeVarInt(pkt.names.size());
        for (int i = 0; i < pkt.names.size(); i++) {
            buf.writeUtf(pkt.names.get(i), 32);
            buf.writeUtf(pkt.infos.get(i), 150);
        }
        buf.writeBoolean(pkt.scanning);
    }

    public static RevokeListPacket decode(FriendlyByteBuf buf) {
        String category = buf.readUtf(16);
        int n = buf.readVarInt();
        if (n < 0 || n > MAX) throw new IllegalArgumentException("Bad list size: " + n);
        List<String> names = new ArrayList<>(n);
        List<String> infos = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            names.add(buf.readUtf(32));
            infos.add(buf.readUtf(150));
        }
        return new RevokeListPacket(category, names, infos, buf.readBoolean());
    }

    public static void handle(RevokeListPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onRevokeList(pkt)));
        c.setPacketHandled(true);
    }
}
