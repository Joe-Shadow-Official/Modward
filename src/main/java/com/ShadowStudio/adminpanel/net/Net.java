// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.net;

import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class Net {
    public static final String PROTOCOL = "1";

    // acceptMissingOr: игрок без мода не блокируется при входе (панель у него просто не откроется).
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AdminPanelMod.MODID, "main"),
            () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private Net() {}

    public static void init() {
        int id = 0;
        CHANNEL.registerMessage(id++, OpenRequestPacket.class,
                OpenRequestPacket::encode, OpenRequestPacket::decode, OpenRequestPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, PanelStatePacket.class,
                PanelStatePacket::encode, PanelStatePacket::decode, PanelStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, RunActionPacket.class,
                RunActionPacket::encode, RunActionPacket::decode, RunActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, PunishPacket.class,
                PunishPacket::encode, PunishPacket::decode, PunishPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, RevokeListRequestPacket.class,
                RevokeListRequestPacket::encode, RevokeListRequestPacket::decode, RevokeListRequestPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, RevokeListPacket.class,
                RevokeListPacket::encode, RevokeListPacket::decode, RevokeListPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, RevokePacket.class,
                RevokePacket::encode, RevokePacket::decode, RevokePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ReconPacket.class,
                ReconPacket::encode, ReconPacket::decode, ReconPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, AzPacket.class,
                AzPacket::encode, AzPacket::decode, AzPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, TeleportPacket.class,
                TeleportPacket::encode, TeleportPacket::decode, TeleportPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
