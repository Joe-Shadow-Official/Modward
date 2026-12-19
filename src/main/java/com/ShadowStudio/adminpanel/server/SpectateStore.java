// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
// Contains logic ported from AdminScope, (c) 2026 Abdo9616, MIT License: see LICENSE_AdminScope
package com.ShadowStudio.adminpanel.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Сохранённые состояния админов, начавших наблюдение: adminpanel/spectate_sessions.json.
 * Нужны, чтобы вернуть админа на место, если он вышел или сервер упал во время наблюдения.
 *
 * Идея и состав сохраняемых данных взяты из AdminScope (c) 2026 Abdo9616, MIT License, см. LICENSE_AdminScope.
 */
public final class SpectateStore {
    private static final Map<UUID, SpectateService.Session> SESSIONS = new HashMap<>();
    private static boolean loaded = false;

    private SpectateStore() {}

    private static Path file() {
        return FMLPaths.GAMEDIR.get().resolve("adminpanel").resolve("spectate_sessions.json");
    }

    private static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            JsonArray array = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement element : array) {
                try {
                    JsonObject o = element.getAsJsonObject();
                    SpectateService.Session s = new SpectateService.Session(
                            UUID.fromString(o.get("admin").getAsString()), UUID.fromString(o.get("target").getAsString()),
                            o.get("targetName").getAsString(), o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble(),
                            o.get("yaw").getAsFloat(), o.get("pitch").getAsFloat(), o.get("gameMode").getAsString(),
                            o.get("dimension").getAsString(), o.get("start").getAsLong());
                    SESSIONS.put(s.admin(), s);
                } catch (RuntimeException e) {
                    AdminPanelMod.LOGGER.warn("Skipping broken spectate session entry");
                }
            }
        } catch (IOException | RuntimeException e) {
            AdminPanelMod.LOGGER.error("Could not read spectate sessions file", e);
        }
    }

    public static synchronized void put(SpectateService.Session session) {
        ensureLoaded();
        SESSIONS.put(session.admin(), session);
        save();
    }

    public static synchronized SpectateService.Session get(UUID admin) {
        ensureLoaded();
        return SESSIONS.get(admin);
    }

    public static synchronized boolean has(UUID admin) {
        ensureLoaded();
        return SESSIONS.containsKey(admin);
    }

    public static synchronized void remove(UUID admin) {
        ensureLoaded();
        if (SESSIONS.remove(admin) != null) save();
    }

    private static void save() {
        JsonArray array = new JsonArray();
        for (SpectateService.Session s : SESSIONS.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("admin", s.admin().toString());
            o.addProperty("target", s.target().toString());
            o.addProperty("targetName", s.targetName());
            o.addProperty("x", s.x());
            o.addProperty("y", s.y());
            o.addProperty("z", s.z());
            o.addProperty("yaw", s.yaw());
            o.addProperty("pitch", s.pitch());
            o.addProperty("gameMode", s.gameMode());
            o.addProperty("dimension", s.dimension());
            o.addProperty("start", s.start());
            array.add(o);
        }
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.writeString(file, array.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AdminPanelMod.LOGGER.error("Could not save spectate sessions", e);
        }
    }
}
