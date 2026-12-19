// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Иммунитет к наказаниям через панель. Для игрока в сети узел проверяется сразу. Для игрока НЕ в сети права узнать нельзя,
 * поэтому мод запоминает иммунитет персонала: через 2 секунды после входа и затем раз в 5 минут, пока игрок онлайн
 * (сразу при входе права в LuckPerms ещё могут быть не загружены). Если узел выдали недавно, для офлайн-проверки он начнёт
 * действовать после ближайшего входа игрока или очередной проверки.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class ExemptService {
    private static final String[] TYPES = {"kick", "ban", "mute", "warn"};
    private static final int LOGIN_DELAY_TICKS = 40;
    private static final int SWEEP_TICKS = 20 * 60 * 5;

    private static final Map<UUID, Integer> DELAY = new HashMap<>();
    private static int counter = 0;

    private ExemptService() {}

    public static boolean isExempt(MinecraftServer server, String name, String type) {
        String node = AdminPanelConfig.exemptNode(type);
        if (node == null || node.isBlank()) return false;
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) return PermissionBridge.bukkitHas(online, node);
        String uuid = PunishService.resolveUuid(server, name);
        if (uuid.isEmpty()) return false;
        try {
            return ExemptStore.has(UUID.fromString(uuid), type);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static void update(ServerPlayer player) {
        Set<String> types = new TreeSet<>();
        for (String type : TYPES) {
            String node = AdminPanelConfig.exemptNode(type);
            if (node != null && !node.isBlank() && PermissionBridge.bukkitHas(player, node)) types.add(type);
        }
        ExemptStore.put(player.getUUID(), types);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) DELAY.put(player.getUUID(), LOGIN_DELAY_TICKS);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DELAY.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        if (!DELAY.isEmpty()) {
            for (UUID id : new ArrayList<>(DELAY.keySet())) {
                int left = DELAY.get(id) - 1;
                if (left > 0) {
                    DELAY.put(id, left);
                    continue;
                }
                DELAY.remove(id);
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) update(player);
            }
        }
        if (++counter >= SWEEP_TICKS) {
            counter = 0;
            for (ServerPlayer player : new ArrayList<>(server.getPlayerList().getPlayers())) update(player);
        }
    }
}
