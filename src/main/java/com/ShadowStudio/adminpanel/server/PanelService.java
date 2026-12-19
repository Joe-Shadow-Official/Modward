// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.PanelAction;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.PanelStatePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Серверная логика панели: что показать игроку и как выполнить простое действие. */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class PanelService {
    private static final long MIN_INTERVAL_MS = 250L; // защита от спама кнопкой
    private static final Map<UUID, Long> LAST_ACTION = new HashMap<>();

    private PanelService() {}

    /** Ответ на запрос "открыть панель": доступные действия, правила и сроки (если доступны наказания). */
    public static void sendState(ServerPlayer player) {
        List<String> allowed = new ArrayList<>();
        boolean punish = false;
        for (PanelAction action : PanelAction.values()) {
            if (InventoryViewService.enabled() && (action == PanelAction.RC_CURIOS || action == PanelAction.RC_CURIOS_COSMETIC)
                    && !CuriosBridge.installed()) {
                continue; // Curios не установлен: кнопок аксессуаров нет
            }
            String template = AdminPanelConfig.reconTemplate(action);
            if (action.section() == PanelAction.Section.RECON && action.runCommand() == null && template != null && template.isBlank()) {
                continue; // команда отключена в конфиге
            }
            if (PermissionBridge.has(player, AdminPanelConfig.permission(action))) {
                allowed.add(action.id());
                if (action.section() == PanelAction.Section.PUNISH) punish = true;
            }
        }
        List<String> rules = punish ? RulesFile.load() : List.of();
        List<String> durations = punish ? new ArrayList<String>(AdminPanelConfig.DURATIONS.get()) : List.of();
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PanelStatePacket(allowed, rules, durations));
    }

    /** Выполнение простого действия (режим игры, полёт, скорость). Всё проверяем заново: клиенту доверять нельзя. */
    public static void run(ServerPlayer player, String actionId, String arg) {
        long now = System.currentTimeMillis();
        Long last = LAST_ACTION.get(player.getUUID());
        if (last != null && now - last < MIN_INTERVAL_MS) return;
        LAST_ACTION.put(player.getUUID(), now);

        String name = player.getGameProfile().getName();
        Optional<PanelAction> found = PanelAction.byId(actionId);
        if (found.isEmpty()) {
            AuditLog.log(name, "UNKNOWN_ACTION", actionId);
            return;
        }
        PanelAction action = found.get();
        if (!PermissionBridge.has(player, AdminPanelConfig.permission(action))) {
            AuditLog.log(name, "DENIED", action.id());
            player.sendSystemMessage(Component.translatable("adminpanel.denied").withStyle(ChatFormatting.RED));
            return;
        }

        if (SpectateService.enabled() && (action == PanelAction.RC_STOP || action == PanelAction.RC_POV)) {
            if (action == PanelAction.RC_STOP) SpectateService.stop(player, null);
            else SpectateService.pov(player);
            return;
        }

        String command;
        if (action == PanelAction.FLY_SPEED || action == PanelAction.WALK_SPEED) {
            Integer speed = parseSpeed(arg);
            if (speed == null) return;
            command = (action == PanelAction.FLY_SPEED ? "speed fly " : "speed walk ") + speed;
        } else if (action.runCommand() != null) {
            command = action.runCommand();
        } else {
            return; // наказания идут отдельным пакетом
        }
        AuditLog.log(name, "ACTION", "/" + command);
        player.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
    }

    private static Integer parseSpeed(String arg) {
        try {
            int v = Integer.parseInt(arg.trim());
            return Math.max(1, Math.min(10, v));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_ACTION.remove(event.getEntity().getUUID());
    }
}
