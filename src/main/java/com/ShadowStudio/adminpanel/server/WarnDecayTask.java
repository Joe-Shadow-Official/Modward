// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.Map;

/** Раз в минуту проверяет, не пора ли погасить предупреждения по сроку, и сообщает об этом игрокам онлайн. */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class WarnDecayTask {
    private static final int INTERVAL_TICKS = 20 * 60;
    private static int counter = 0;

    private WarnDecayTask() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (++counter < INTERVAL_TICKS) return;
        counter = 0;
        if (AdminPanelConfig.WARN_EXPIRE_DAYS.get() <= 0) return;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        Map<String, Integer> cleared = WarnStore.decayAll();
        for (Map.Entry<String, Integer> entry : cleared.entrySet()) {
            String name = entry.getKey();
            AuditLog.log("system", "WARN_EXPIRED", name + " | cleared=" + entry.getValue());
            ServerPlayer player = server.getPlayerList().getPlayerByName(name);
            if (player != null) {
                int left = WarnStore.activeCount(name);
                int max = AdminPanelConfig.AUTOBAN_WARNS.get();
                String counter = max > 0 ? left + "/" + max : String.valueOf(left);
                player.sendSystemMessage(Component.literal("[i] Предупреждение погашено за период без нарушений. Осталось действующих: " + counter)
                        .withStyle(ChatFormatting.GREEN));
            }
        }
    }
}
