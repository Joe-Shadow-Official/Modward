// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Сканирует всех игроков EssentialsX и собирает тех, кто в муте (в том числе замученных через консоль).
 * Работает порциями по несколько игроков за тик, чтобы не вешать сервер. Результат кэшируется.
 */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class EssentialsScan {
    /** expires: момент окончания в мс, 0 = навсегда. */
    public record MuteInfo(String name, String reason, long expires) {}

    private static final int PER_TICK = 25;
    private static final long MIN_REFRESH_MS = 30_000L;

    private static volatile List<MuteInfo> result = null; // null = ещё ни разу не сканировали
    private static long lastFinished = 0L;
    private static boolean scanning = false;
    private static List<UUID> queue = List.of();
    private static int index = 0;
    private static List<MuteInfo> building = new ArrayList<>();
    private static final Set<UUID> WAITING = new HashSet<>();

    private EssentialsScan() {}

    public static boolean isScanning() {
        return scanning;
    }

    /** Последний готовый результат, если сканирование уже проводилось. */
    public static Optional<List<MuteInfo>> cached() {
        return Optional.ofNullable(result);
    }

    /** Запускает сканирование (если результат старше 30 секунд) и просит прислать админу обновлённый список по готовности. */
    public static void requestRefresh(ServerPlayer admin) {
        WAITING.add(admin.getUUID());
        if (!scanning && System.currentTimeMillis() - lastFinished > MIN_REFRESH_MS) {
            start();
        } else if (!scanning) {
            WAITING.remove(admin.getUUID()); // результат свежий, ждать нечего
        }
    }

    /** Убирает игрока из кэша (после снятия мута), чтобы он не висел в списке до следующего сканирования. */
    public static void forget(String name) {
        List<MuteInfo> current = result;
        if (current == null) return;
        List<MuteInfo> updated = new ArrayList<>(current);
        updated.removeIf(m -> m.name().equalsIgnoreCase(name));
        result = updated;
    }

    /** Сбрасывает давность результата: следующий запрос списка запустит новое сканирование. */
    public static void invalidate() {
        lastFinished = 0L;
    }

    private static void start() {
        List<UUID> ids = EssentialsBridge.allUserIds();
        if (ids == null) {
            WAITING.clear();
            return; // Essentials недоступен: result остаётся null, будет работать реестр панели
        }
        queue = ids;
        index = 0;
        building = new ArrayList<>();
        scanning = true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !scanning) return;
        int end = Math.min(queue.size(), index + PER_TICK);
        for (; index < end; index++) {
            inspect(queue.get(index));
        }
        if (index >= queue.size()) finish();
    }

    private static void inspect(UUID uuid) {
        Object user = EssentialsBridge.user(uuid);
        if (user == null) return;
        if (!(EssentialsBridge.call(user, "isMuted") instanceof Boolean muted) || !muted) return;

        Object name = EssentialsBridge.call(user, "getLastAccountName");
        if (name == null) name = EssentialsBridge.call(user, "getName");
        if (name == null) return;
        Object reason = EssentialsBridge.call(user, "getMuteReason");
        Object timeout = EssentialsBridge.call(user, "getMuteTimeout");
        long expires = timeout instanceof Number n && n.longValue() > 0 ? n.longValue() : 0L;
        building.add(new MuteInfo(String.valueOf(name), reason == null ? "" : String.valueOf(reason), expires));
    }

    private static void finish() {
        result = building;
        lastFinished = System.currentTimeMillis();
        scanning = false;
        AdminPanelMod.LOGGER.info("Essentials scan finished: {} users checked, {} muted", queue.size(), building.size());

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            for (UUID id : new ArrayList<>(WAITING)) {
                ServerPlayer admin = server.getPlayerList().getPlayer(id);
                if (admin != null) RevokeService.sendList(admin, "mute");
            }
        }
        WAITING.clear();
    }
}
