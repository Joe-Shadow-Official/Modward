// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.server.RevokeService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Клиент -> сервер: снять наказание у выбранных игроков. mode для варнов: "last" или "all". */
public record RevokePacket(String category, List<String> players, String mode) {
    private static final int MAX_PLAYERS = 64;

    public static void encode(RevokePacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.category, 16);
        buf.writeVarInt(pkt.players.size());
        for (String p : pkt.players) buf.writeUtf(p, 32);
        buf.writeUtf(pkt.mode, 16);
    }

    public static RevokePacket decode(FriendlyByteBuf buf) {
        String category = buf.readUtf(16);
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_PLAYERS) throw new IllegalArgumentException("Bad player count: " + n);
        List<String> players = new ArrayList<>(n);
        for (int i = 0; i < n; i++) players.add(buf.readUtf(32));
        return new RevokePacket(category, players, buf.readUtf(16));
    }

    public static void handle(RevokePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer sender = c.getSender();
        c.enqueueWork(() -> {
            if (sender != null) RevokeService.handle(sender, pkt.category(), pkt.players(), pkt.mode());
        });
        c.setPacketHandled(true);
    }
}
