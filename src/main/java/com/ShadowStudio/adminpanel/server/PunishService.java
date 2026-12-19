// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.PunishType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Выдача наказаний. Кик/бан/тембан/мут выполняются командами EssentialsX от имени админа (права проверяет и сама команда),
 * варн хранится в WarnStore. Всё, что прислал клиент, проверяется заново.
 */
public final class PunishService {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final int MAX_PLAYERS = 20;
    private static final int MAX_REASON = 200;
    private static final long MIN_INTERVAL_MS = 500L;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private PunishService() {}

    public static void handle(ServerPlayer admin, String typeId, List<String> rawNames, String duration, String rawReason) {
        long now = System.currentTimeMillis();
        Long last = LAST.get(admin.getUUID());
        if (last != null && now - last < MIN_INTERVAL_MS) return;
        LAST.put(admin.getUUID(), now);

        String adminName = admin.getGameProfile().getName();
        Optional<PunishType> found = PunishType.byId(typeId);
        if (found.isEmpty()) {
            AuditLog.log(adminName, "PUNISH_UNKNOWN_TYPE", typeId);
            return;
        }
        PunishType type = found.get();

        if (!PermissionBridge.has(admin, AdminPanelConfig.permission(type.action()))) {
            AuditLog.log(adminName, "PUNISH_DENIED", type.id());
            admin.sendSystemMessage(Component.literal("У вас нет прав на это действие").withStyle(ChatFormatting.RED));
            return;
        }

        // ---- проверка входных данных ----
        Set<String> names = new LinkedHashSet<>();
        for (String n : rawNames) {
            if (NAME.matcher(n).matches()) names.add(n);
        }
        String reason = sanitizeReason(rawReason);
        if (names.isEmpty() || names.size() > MAX_PLAYERS || reason.isEmpty()) {
            fail(admin, "Некорректный запрос: нужен хотя бы один игрок (не больше " + MAX_PLAYERS + ") и причина");
            return;
        }
        boolean permanentMute = type == PunishType.MUTE && "perm".equals(duration);
        if (type.usesDuration() && !permanentMute && !AdminPanelConfig.DURATIONS.get().contains(duration)) {
            fail(admin, "Некорректный срок наказания");
            return;
        }

        // ---- выполнение ----
        MinecraftServer server = admin.getServer();
        List<String> done = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (String name : names) {
            if (name.equalsIgnoreCase(adminName)) {
                skipped.add(name + " (это вы)");
                continue;
            }
            if (ExemptService.isExempt(server, name, exemptKey(type))) {
                skipped.add(name + " (иммунитет)");
                continue;
            }
            if (type == PunishType.WARN) {
                issueWarn(server, admin, name, reason);
            } else {
                String command = buildCommand(type, name, duration, permanentMute, reason);
                AuditLog.log(adminName, "PUNISH", "/" + command);
                server.getCommands().performPrefixedCommand(admin.createCommandSourceStack(), command);
                if (type == PunishType.MUTE) {
                    long expires = permanentMute ? 0L : System.currentTimeMillis() + DurationUtil.toMillis(duration);
                    MuteStore.add(name, resolveUuid(server, name), reason, adminName, expires);
                }
            }
            done.add(name);
        }

        String summary = "Готово: " + type.id() + " - " + done.size() + " игрок(ов)"
                + (done.isEmpty() ? "" : ": " + String.join(", ", done))
                + (skipped.isEmpty() ? "" : ". Пропущены: " + String.join(", ", skipped));
        admin.sendSystemMessage(Component.literal(summary).withStyle(ChatFormatting.GREEN));
    }

    private static String buildCommand(PunishType type, String name, String duration, boolean permanentMute, String reason) {
        return switch (type) {
            case KICK -> "kick " + name + " " + reason;
            case BAN -> "ban " + name + " " + reason;
            case TEMPBAN -> "tempban " + name + " " + duration + " " + reason;
            case MUTE -> permanentMute ? "mute " + name + " " + reason : "mute " + name + " " + duration + " " + reason;
            case WARN -> throw new IllegalStateException("warn has no command");
        };
    }

    private static void issueWarn(MinecraftServer server, ServerPlayer admin, String name, String reason) {
        String adminName = admin.getGameProfile().getName();
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        String uuid = resolveUuid(server, name);
        int active = WarnStore.add(name, uuid, reason, adminName); // число ДЕЙСТВУЮЩИХ варнов после добавления
        int total = WarnStore.history(name).size();
        AuditLog.log(adminName, "WARN", name + " | " + reason + " | active=" + active + " total=" + total);

        int max = AdminPanelConfig.AUTOBAN_WARNS.get();
        String counter = max > 0 ? active + "/" + max : String.valueOf(active);

        boolean autoBan = max > 0 && active >= max;
        admin.sendSystemMessage(Component.literal("Предупреждений у " + name + ": " + counter + " (всего за всё время: " + total + ")").withStyle(ChatFormatting.YELLOW));

        if (online != null && !autoBan) {
            if (AdminPanelConfig.KICK_ON_WARN.get()) {
                // кик с понятным сообщением: в чате предупреждение легко пропустить
                online.connection.disconnect(Component.literal(warnKickText(reason, active, max)));
                admin.sendSystemMessage(Component.literal(name + " отключён от сервера с сообщением о предупреждении").withStyle(ChatFormatting.GRAY));
            } else {
                online.sendSystemMessage(Component.literal("[!] Вы получили предупреждение (" + counter + "): " + reason).withStyle(ChatFormatting.GOLD));
            }
        }

        // Автобан: когда набралось нужное число действующих варнов. Бан записывается в бан-лист от ИМЕНИ ВЫДАВШЕГО ВАРН
        // (источник бана = ник админа), при этом права админа на /tempban не нужны. Если записать через Bukkit не удалось,
        // запасной вариант: команда /tempban от имени консоли.
        if (autoBan) {
            String duration = AdminPanelConfig.AUTOBAN_DURATION.get();
            String banReason = AdminPanelConfig.AUTOBAN_REASON.get()
                    .replace("{count}", String.valueOf(active)).replace("{max}", String.valueOf(max));
            WarnStore.markUsed(name); // варны гасятся, но остаются в истории
            long expires = System.currentTimeMillis() + DurationUtil.toMillis(duration);
            if (BukkitBridge.addBan(name, banReason, expires, adminName)) {
                AuditLog.log(adminName, "AUTOBAN", name + " | " + duration + " | " + banReason + " | source=" + adminName);
                if (online != null) {
                    online.connection.disconnect(Component.literal("Вы забанены\n\nПричина: " + banReason + "\n\nСрок: " + duration));
                }
            } else {
                String command = "tempban " + name + " " + duration + " " + banReason;
                AuditLog.log(adminName, "AUTOBAN_CONSOLE", "/" + command);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
            }
            admin.sendSystemMessage(Component.literal("Автобан: " + name + " на " + duration + " (" + active + "/" + max + " варнов). Варны погашены, история сохранена").withStyle(ChatFormatting.RED));
        }
    }

    private static String exemptKey(PunishType type) {
        return switch (type) {
            case KICK -> "kick";
            case BAN, TEMPBAN -> "ban";
            case MUTE -> "mute";
            case WARN -> "warn";
        };
    }

    /** Текст на экране отключения при предупреждении. */
    private static String warnKickText(String reason, int active, int max) {
        StringBuilder sb = new StringBuilder();
        sb.append("Вы получили предупреждение");
        if (max > 0) sb.append(" (").append(active).append("/").append(max).append(")");
        sb.append("\n\nПричина: ").append(reason);
        sb.append("\n\nДействующих предупреждений: ").append(active);
        if (max > 0) {
            sb.append(" из ").append(max).append(".\nПри ").append(max).append("/").append(max).append(" вы будете забанены на ")
                    .append(AdminPanelConfig.AUTOBAN_DURATION.get()).append(".");
        }
        int days = AdminPanelConfig.WARN_EXPIRE_DAYS.get();
        if (days > 0) {
            sb.append("\nКаждые ").append(days).append(" дн. без нарушений гасят одно предупреждение.");
        }
        sb.append("\n\nВы можете зайти на сервер снова.");
        return sb.toString();
    }

    /** UUID игрока по нику: онлайн или из кэша профилей сервера; пустая строка, если неизвестен. */
    public static String resolveUuid(MinecraftServer server, String name) {
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) return online.getUUID().toString();
        return server.getProfileCache().get(name).map(p -> p.getId().toString()).orElse("");
    }

    /** Убирает управляющие символы и цветовые коды, сжимает пробелы, ограничивает длину. */
    private static String sanitizeReason(String raw) {
        StringBuilder sb = new StringBuilder();
        for (char c : raw.toCharArray()) {
            if (c < 0x20 || c == 0x7F || c == '§') {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        String s = sb.toString().trim().replaceAll("\\s+", " ");
        return s.length() > MAX_REASON ? s.substring(0, MAX_REASON) : s;
    }

    private static void fail(ServerPlayer admin, String message) {
        admin.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
    }
}
