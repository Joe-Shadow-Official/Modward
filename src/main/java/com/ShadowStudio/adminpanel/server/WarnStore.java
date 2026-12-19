// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Предупреждения (варны): файл adminpanel/warns.jsonl, одна запись = одна строка JSON.
 * Предупреждения никогда не удаляются: их "гасят", поэтому история нарушений сохраняется.
 *
 * Статусы: active (действует), expired (погашен по сроку без нарушений), used (погашен автобаном),
 * removed (погашен вручную админом).
 *
 * Погашение по сроку: пока у игрока есть действующие варны, каждые N дней без новых предупреждений гасят самый старый
 * из них (N - warnExpireDays в конфиге). Новый варн обнуляет отсчёт. Два варна = 2N дней без нарушений.
 * Все вызовы идут из серверного потока.
 */
public final class WarnStore {
    public static final String ACTIVE = "active";
    public static final String EXPIRED = "expired";
    public static final String USED = "used";
    public static final String REMOVED = "removed";

    public static final class Warn {
        public final String name;
        public final String uuid;
        public final String reason;
        public final String admin;
        public final long time;
        public String status = ACTIVE;
        public long closedAt = 0L;
        public String closedBy = "";

        Warn(String name, String uuid, String reason, String admin, long time) {
            this.name = name;
            this.uuid = uuid;
            this.reason = reason;
            this.admin = admin;
            this.time = time;
        }

        public boolean active() {
            return ACTIVE.equals(status);
        }
    }

    /** nextDecayIn - миллисекунд до ближайшего погашения по сроку, -1 если погашение по сроку выключено. */
    public record Summary(String name, int active, String lastReason, long lastTime, long nextDecayIn) {}

    private static final long DAY_MS = 86_400_000L;
    private static final Map<String, List<Warn>> BY_NAME = new HashMap<>();
    private static boolean loaded = false;

    private WarnStore() {}

    private static Path file() {
        return FMLPaths.GAMEDIR.get().resolve("adminpanel").resolve("warns.jsonl");
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private static long decayStepMs() {
        return AdminPanelConfig.WARN_EXPIRE_DAYS.get() * DAY_MS;
    }

    private static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                try {
                    JsonObject o = JsonParser.parseString(line).getAsJsonObject();
                    Warn w = new Warn(o.get("name").getAsString(), o.get("uuid").getAsString(),
                            o.get("reason").getAsString(), o.get("admin").getAsString(), o.get("time").getAsLong());
                    // старые записи (до версии 0.8.0) не имели статуса: они действующие
                    if (o.has("status")) w.status = o.get("status").getAsString();
                    if (o.has("closedAt")) w.closedAt = o.get("closedAt").getAsLong();
                    if (o.has("closedBy")) w.closedBy = o.get("closedBy").getAsString();
                    BY_NAME.computeIfAbsent(key(w.name), k -> new ArrayList<>()).add(w);
                } catch (RuntimeException e) {
                    AdminPanelMod.LOGGER.warn("Skipping broken warn line: {}", line);
                }
            }
        } catch (IOException e) {
            AdminPanelMod.LOGGER.error("Could not read warns file", e);
        }
    }

    private static int activeCount(List<Warn> list) {
        int n = 0;
        for (Warn w : list) if (w.active()) n++;
        return n;
    }

    /** Момент, с которого идёт отсчёт "без нарушений": последний варн или последнее погашение по сроку. */
    private static long cleanSince(List<Warn> list) {
        long t = 0L;
        for (Warn w : list) {
            t = Math.max(t, w.time);
            if (EXPIRED.equals(w.status)) t = Math.max(t, w.closedAt);
        }
        return t;
    }

    /** Гасит по сроку всё, что положено на момент now. Возвращает число погашенных. */
    private static int decayList(List<Warn> list, long now) {
        long step = decayStepMs();
        if (step <= 0L) return 0;
        int cleared = 0;
        long since = cleanSince(list);
        while (now - since >= step) {
            Warn oldest = null;
            for (Warn w : list) {
                if (w.active() && (oldest == null || w.time < oldest.time)) oldest = w;
            }
            if (oldest == null) break;
            since += step;
            oldest.status = EXPIRED;
            oldest.closedAt = since;
            oldest.closedBy = "auto";
            cleared++;
        }
        return cleared;
    }

    /** Применяет погашение по сроку ко всем игрокам. Возвращает ник -> сколько варнов погашено (только где что-то погасилось). */
    public static Map<String, Integer> decayAll() {
        ensureLoaded();
        long now = System.currentTimeMillis();
        Map<String, Integer> result = new LinkedHashMap<>();
        for (List<Warn> list : BY_NAME.values()) {
            int cleared = decayList(list, now);
            if (cleared > 0) result.put(list.get(list.size() - 1).name, cleared);
        }
        if (!result.isEmpty()) rewrite();
        return result;
    }

    /** Число действующих предупреждений игрока (после применения погашения по сроку). */
    public static int activeCount(String name) {
        ensureLoaded();
        List<Warn> list = BY_NAME.get(key(name));
        if (list == null) return 0;
        if (decayList(list, System.currentTimeMillis()) > 0) rewrite();
        return activeCount(list);
    }

    /** Добавляет предупреждение и возвращает число ДЕЙСТВУЮЩИХ предупреждений игрока. */
    public static int add(String name, String uuid, String reason, String admin) {
        ensureLoaded();
        List<Warn> list = BY_NAME.computeIfAbsent(key(name), k -> new ArrayList<>());
        long now = System.currentTimeMillis();
        decayList(list, now); // сначала погашаем то, что уже положено погасить, потом считаем новый варн
        list.add(new Warn(name, uuid == null ? "" : uuid, reason, admin, now));
        rewrite();
        return activeCount(list);
    }

    /** Погашает все действующие варны игрока (автобан). Возвращает сколько погашено. */
    public static int markUsed(String name) {
        return closeActive(name, USED, "autoban", false);
    }

    /** Погашает все действующие варны вручную. */
    public static int clearActive(String name, String byAdmin) {
        return closeActive(name, REMOVED, byAdmin, false);
    }

    /** Погашает последний действующий варн вручную. */
    public static boolean removeLastActive(String name, String byAdmin) {
        return closeActive(name, REMOVED, byAdmin, true) > 0;
    }

    private static int closeActive(String name, String status, String by, boolean onlyLast) {
        ensureLoaded();
        List<Warn> list = BY_NAME.get(key(name));
        if (list == null) return 0;
        long now = System.currentTimeMillis();
        int closed = 0;
        for (int i = list.size() - 1; i >= 0; i--) {
            Warn w = list.get(i);
            if (!w.active()) continue;
            w.status = status;
            w.closedAt = now;
            w.closedBy = by;
            closed++;
            if (onlyLast) break;
        }
        if (closed > 0) rewrite();
        return closed;
    }

    /** Игроки с действующими варнами: для списка в окне "Снятие наказаний". */
    public static List<Summary> summary() {
        decayAll();
        long now = System.currentTimeMillis();
        List<Summary> out = new ArrayList<>();
        for (List<Warn> list : BY_NAME.values()) {
            int active = activeCount(list);
            if (active == 0) continue;
            Warn last = list.get(list.size() - 1);
            long step = decayStepMs();
            long next = step <= 0L ? -1L : Math.max(0L, cleanSince(list) + step - now);
            out.add(new Summary(last.name, active, last.reason, last.time, next));
        }
        out.sort((a, b) -> Long.compare(b.lastTime(), a.lastTime()));
        return out;
    }

    /** Вся история предупреждений игрока (и действующие, и погашенные), от старых к новым. */
    public static List<Warn> history(String name) {
        decayAll();
        List<Warn> list = BY_NAME.get(key(name));
        return list == null ? List.of() : new ArrayList<>(list);
    }

    private static void rewrite() {
        List<Warn> all = new ArrayList<>();
        for (List<Warn> list : BY_NAME.values()) all.addAll(list);
        all.sort((a, b) -> Long.compare(a.time, b.time));
        StringBuilder sb = new StringBuilder();
        for (Warn w : all) {
            JsonObject o = new JsonObject();
            o.addProperty("name", w.name);
            o.addProperty("uuid", w.uuid);
            o.addProperty("reason", w.reason);
            o.addProperty("admin", w.admin);
            o.addProperty("time", w.time);
            o.addProperty("status", w.status);
            o.addProperty("closedAt", w.closedAt);
            o.addProperty("closedBy", w.closedBy);
            sb.append(o).append(System.lineSeparator());
        }
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AdminPanelMod.LOGGER.error("Could not rewrite warns file", e);
        }
    }
}
