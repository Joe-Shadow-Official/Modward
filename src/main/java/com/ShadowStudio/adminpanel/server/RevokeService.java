// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.Lang;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.ShadowStudio.adminpanel.RevokeCategory;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.RevokeListPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraftforge.network.PacketDistributor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Снятие наказаний: списки (баны, муты, варны) и сама операция.
 * Баны берутся из бан-листа сервера, муты - из реестра панели (с проверкой в EssentialsX), варны - из WarnStore.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = AdminPanelMod.MODID)
public final class RevokeService {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final int MAX_PLAYERS = 20;
    private static final long MIN_INTERVAL_MS = 500L;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private RevokeService() {}

    // ------------------------------------------------------------------ списки

    public static void sendList(ServerPlayer admin, String categoryId) {
        Optional<RevokeCategory> found = RevokeCategory.byId(categoryId);
        if (found.isEmpty()) return;
        RevokeCategory category = found.get();
        if (!PermissionBridge.has(admin, AdminPanelConfig.permission(category.action()))) return;

        List<String> names = new ArrayList<>();
        List<String> infos = new ArrayList<>();
        MinecraftServer server = admin.getServer();
        switch (category) {
            case BAN -> fillBans(server, names, infos);
            case MUTE -> {
                EssentialsScan.requestRefresh(admin);
                fillMutes(names, infos);
            }
            case WARN -> fillWarns(names, infos);
        }
        boolean scanning = category == RevokeCategory.MUTE && EssentialsScan.isScanning();
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> admin), new RevokeListPacket(category.id(), names, infos, scanning));
    }

    private static void fillBans(MinecraftServer server, List<String> names, List<String> infos) {
        long now = System.currentTimeMillis();
        // Источники: бан-лист сервера и бан-листы Bukkit (там видны баны плагинов). Совпадения по нику объединяются.
        Map<String, BukkitBridge.BanInfo> merged = new LinkedHashMap<>();

        for (UserBanListEntry entry : server.getPlayerList().getBans().getEntries()) {
            // getUser() в 1.20.1 недоступен снаружи пакета, поэтому берём ник из отображаемого имени записи
            String name = entry.getDisplayName().getString();
            Date expires = entry.getExpires();
            Date created = entry.getCreated();
            merged.putIfAbsent(name.toLowerCase(Locale.ROOT), new BukkitBridge.BanInfo(name,
                    entry.getReason() == null ? "" : entry.getReason(),
                    expires == null ? 0L : expires.getTime(), created == null ? 0L : created.getTime()));
        }
        try {
            for (BukkitBridge.BanInfo b : BukkitBridge.bans()) {
                merged.putIfAbsent(b.name().toLowerCase(Locale.ROOT), b);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            AdminPanelMod.LOGGER.warn("Could not read Bukkit ban lists: {}", e.toString());
        }

        List<BukkitBridge.BanInfo> all = new ArrayList<>(merged.values());
        all.removeIf(b -> b.expires() > 0 && b.expires() < now); // срок истёк
        all.sort((a, b) -> Long.compare(b.created(), a.created()));
        for (BukkitBridge.BanInfo b : all) {
            if (names.size() >= RevokeListPacket.MAX) break;
            if (!NAME.matcher(b.name()).matches()) continue;
            String until = b.expires() == 0 ? Lang.tr("revoke.forever") : Lang.tr("revoke.until", DATE.format(Instant.ofEpochMilli(b.expires())));
            names.add(b.name());
            infos.add(clip(b.reason() + " | " + until, 140));
        }
    }

    private static void fillMutes(List<String> names, List<String> infos) {
        long now = System.currentTimeMillis();
        Optional<List<EssentialsScan.MuteInfo>> scan = EssentialsScan.cached();
        if (scan.isPresent()) {
            // Essentials доступен: показываем всех, кто сейчас в муте, в том числе замученных через консоль
            List<EssentialsScan.MuteInfo> mutes = new ArrayList<>(scan.get());
            mutes.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
            for (EssentialsScan.MuteInfo m : mutes) {
                if (names.size() >= RevokeListPacket.MAX) break;
                if (m.expires() > 0 && m.expires() < now) continue;
                if (!NAME.matcher(m.name()).matches()) continue;
                String until = m.expires() == 0 ? Lang.tr("revoke.forever") : Lang.tr("revoke.until", DATE.format(Instant.ofEpochMilli(m.expires())));
                names.add(m.name());
                infos.add(clip(m.reason() + " | " + until, 140));
            }
            return;
        }

        // Запасной вариант: реестр мутов панели (если Essentials недоступен для сканирования)
        List<MuteStore.Mute> mutes = new ArrayList<>(MuteStore.all());
        mutes.sort((a, b) -> Long.compare(b.time(), a.time()));
        for (MuteStore.Mute m : mutes) {
            if (names.size() >= RevokeListPacket.MAX) break;
            if (m.expires() > 0 && m.expires() < now) continue;
            Optional<Boolean> real = parseUuid(m.uuid()).flatMap(EssentialsBridge::isMuted);
            if (real.isPresent() && !real.get()) {
                MuteStore.remove(m.name());
                continue;
            }
            String until = m.expires() == 0 ? Lang.tr("revoke.forever") : Lang.tr("revoke.until", DATE.format(Instant.ofEpochMilli(m.expires())));
            names.add(m.name());
            infos.add(clip(m.reason() + " | " + until, 140));
        }
    }

    private static void fillWarns(List<String> names, List<String> infos) {
        for (WarnStore.Summary s : WarnStore.summary()) {
            if (names.size() >= RevokeListPacket.MAX) break;
            names.add(s.name());
            String next = s.nextDecayIn() < 0 ? "" : Lang.tr("revoke.next_decay", formatDuration(s.nextDecayIn()));
            infos.add(clip(Lang.tr("revoke.warn_info", s.active(), s.lastReason(), next), 140));
        }
    }

    // ------------------------------------------------------------------ снятие

    public static void handle(ServerPlayer admin, String categoryId, List<String> rawNames, String mode) {
        long now = System.currentTimeMillis();
        Long last = LAST.get(admin.getUUID());
        if (last != null && now - last < MIN_INTERVAL_MS) return;
        LAST.put(admin.getUUID(), now);

        String adminName = admin.getGameProfile().getName();
        Optional<RevokeCategory> found = RevokeCategory.byId(categoryId);
        if (found.isEmpty()) {
            AuditLog.log(adminName, "REVOKE_UNKNOWN_CATEGORY", categoryId);
            return;
        }
        RevokeCategory category = found.get();
        if (!PermissionBridge.has(admin, AdminPanelConfig.permission(category.action()))) {
            AuditLog.log(adminName, "REVOKE_DENIED", category.id());
            admin.sendSystemMessage(Component.literal(Lang.tr("common.no_permission")).withStyle(ChatFormatting.RED));
            return;
        }

        Set<String> names = new LinkedHashSet<>();
        for (String n : rawNames) {
            if (NAME.matcher(n).matches()) names.add(n);
        }
        if (names.isEmpty() || names.size() > MAX_PLAYERS) {
            admin.sendSystemMessage(Component.literal(Lang.tr("revoke.invalid_request", MAX_PLAYERS)).withStyle(ChatFormatting.RED));
            return;
        }

        MinecraftServer server = admin.getServer();
        List<String> done = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (String name : names) {
            switch (category) {
                case BAN -> {
                    String command = "unban " + name;
                    AuditLog.log(adminName, "UNBAN", "/" + command);
                    server.getCommands().performPrefixedCommand(admin.createCommandSourceStack(), command);
                    done.add(name);
                }
                case MUTE -> {
                    if (revokeMute(server, admin, name)) {
                        done.add(name);
                    } else {
                        skipped.add(Lang.tr("revoke.skip_not_muted", name));
                    }
                }
                case WARN -> {
                    boolean all = "all".equals(mode);
                    int removed = all ? WarnStore.clearActive(name, adminName) : (WarnStore.removeLastActive(name, adminName) ? 1 : 0);
                    if (removed > 0) {
                        AuditLog.log(adminName, all ? "UNWARN_ALL" : "UNWARN_LAST", name + " | removed=" + removed);
                        done.add(name);
                    } else {
                        skipped.add(Lang.tr("revoke.skip_no_warns", name));
                    }
                }
            }
        }

        String summary = Lang.tr("revoke.done", category.id(), done.size()) + (done.isEmpty() ? "" : " - " + String.join(", ", done))
                + (skipped.isEmpty() ? "" : Lang.tr("punish.skipped", String.join(", ", skipped)));
        admin.sendSystemMessage(Component.literal(summary).withStyle(ChatFormatting.GREEN));
    }

    /** /mute переключает состояние, поэтому сначала убеждаемся, что игрок действительно в муте. */
    private static boolean revokeMute(MinecraftServer server, ServerPlayer admin, String name) {
        String uuid = PunishService.resolveUuid(server, name);
        Optional<Boolean> real = parseUuid(uuid).flatMap(EssentialsBridge::isMuted);
        boolean muted = real.orElseGet(() -> MuteStore.get(name).isPresent());
        if (!muted) {
            MuteStore.remove(name);
            return false;
        }
        String command = "mute " + name;
        AuditLog.log(admin.getGameProfile().getName(), "UNMUTE", "/" + command);
        server.getCommands().performPrefixedCommand(admin.createCommandSourceStack(), command);
        MuteStore.remove(name);
        EssentialsScan.forget(name);
        EssentialsScan.invalidate();
        return true;
    }

    private static Optional<UUID> parseUuid(String s) {
        if (s == null || s.isEmpty()) return Optional.empty();
        try {
            return Optional.of(UUID.fromString(s));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static String formatDuration(long millis) {
        long minutes = millis / 60_000L;
        if (minutes >= 1440) return Lang.tr("unit.days", minutes / 1440);
        if (minutes >= 60) return Lang.tr("unit.hours", minutes / 60);
        return Lang.tr("unit.minutes", Math.max(1, minutes));
    }

    private static String clip(String s, int max) {
        String flat = s.replace('\n', ' ').replace('\r', ' ');
        return flat.length() > max ? flat.substring(0, max) : flat;
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }
}
