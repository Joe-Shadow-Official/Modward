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

/**
 * Сервер -> клиент: что доступно игроку.
 * allowedIds - id доступных действий (пусто = нет доступа),
 * rules      - пункты правил для причин (только если доступны наказания),
 * durations  - сроки для временных наказаний.
 */
public record PanelStatePacket(List<String> allowedIds, List<String> rules, List<String> durations) {
    private static final int MAX_IDS = 256;
    private static final int MAX_RULES = 64;
    private static final int MAX_DURATIONS = 32;

    public static void encode(PanelStatePacket pkt, FriendlyByteBuf buf) {
        writeList(buf, pkt.allowedIds, 64);
        writeList(buf, pkt.rules, 200);
        writeList(buf, pkt.durations, 16);
    }

    public static PanelStatePacket decode(FriendlyByteBuf buf) {
        return new PanelStatePacket(readList(buf, MAX_IDS, 64), readList(buf, MAX_RULES, 200), readList(buf, MAX_DURATIONS, 16));
    }

    private static void writeList(FriendlyByteBuf buf, List<String> list, int maxLen) {
        buf.writeVarInt(list.size());
        for (String s : list) buf.writeUtf(s, maxLen);
    }

    private static List<String> readList(FriendlyByteBuf buf, int max, int maxLen) {
        int n = buf.readVarInt();
        if (n < 0 || n > max) throw new IllegalArgumentException("Bad list size: " + n);
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(buf.readUtf(maxLen));
        return out;
    }

    public static void handle(PanelStatePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.open(pkt)));
        c.setPacketHandled(true);
    }
}
