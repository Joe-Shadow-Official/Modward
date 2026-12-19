// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.server.PunishService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Клиент -> сервер: наказание для одного или нескольких игроков. Сервер перепроверяет всё. */
public record PunishPacket(String type, List<String> players, String duration, String reason) {
    private static final int MAX_PLAYERS = 64;

    public static void encode(PunishPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.type, 16);
        buf.writeVarInt(pkt.players.size());
        for (String p : pkt.players) buf.writeUtf(p, 32);
        buf.writeUtf(pkt.duration, 16);
        buf.writeUtf(pkt.reason, 256);
    }

    public static PunishPacket decode(FriendlyByteBuf buf) {
        String type = buf.readUtf(16);
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_PLAYERS) throw new IllegalArgumentException("Bad player count: " + n);
        List<String> players = new ArrayList<>(n);
        for (int i = 0; i < n; i++) players.add(buf.readUtf(32));
        return new PunishPacket(type, players, buf.readUtf(16), buf.readUtf(256));
    }

    public static void handle(PunishPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer sender = c.getSender();
        c.enqueueWork(() -> {
            if (sender != null) PunishService.handle(sender, pkt.type(), pkt.players(), pkt.duration(), pkt.reason());
        });
        c.setPacketHandled(true);
    }
}
