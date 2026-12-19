// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Запомненный иммунитет игроков к наказаниям (kick/ban/mute/warn): adminpanel/exempt.json. Нужен для проверки игроков, которых нет в сети. */
public final class ExemptStore {
    private static final Map<UUID, Set<String>> DATA = new HashMap<>();
    private static boolean loaded = false;

    private ExemptStore() {}

    private static Path file() {
        return FMLPaths.GAMEDIR.get().resolve("adminpanel").resolve("exempt.json");
    }

    private static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                try {
                    Set<String> types = new TreeSet<>();
                    for (JsonElement t : e.getValue().getAsJsonArray()) types.add(t.getAsString());
                    DATA.put(UUID.fromString(e.getKey()), types);
                } catch (RuntimeException ex) {
                    AdminPanelMod.LOGGER.warn("Skipping broken exempt entry {}", e.getKey());
                }
            }
        } catch (IOException | RuntimeException e) {
            AdminPanelMod.LOGGER.error("Could not read exempt data", e);
        }
    }

    /** Сохраняет иммунитет игрока; файл перезаписывается только если данные изменились. */
    public static synchronized void put(UUID player, Set<String> types) {
        ensureLoaded();
        Set<String> old = DATA.get(player);
        if (types.isEmpty()) {
            if (old == null) return;
            DATA.remove(player);
        } else {
            if (types.equals(old)) return;
            DATA.put(player, new TreeSet<>(types));
        }
        save();
    }

    public static synchronized boolean has(UUID player, String type) {
        ensureLoaded();
        Set<String> types = DATA.get(player);
        return types != null && types.contains(type);
    }

    private static void save() {
        JsonObject root = new JsonObject();
        for (Map.Entry<UUID, Set<String>> e : DATA.entrySet()) {
            JsonArray array = new JsonArray();
            for (String t : e.getValue()) array.add(t);
            root.add(e.getKey().toString(), array);
        }
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.writeString(file, root.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AdminPanelMod.LOGGER.error("Could not save exempt data", e);
        }
    }
}
