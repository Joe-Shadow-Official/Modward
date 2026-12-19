// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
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

/** Где игрок был до перемещения в админ-зону: adminpanel/az_locations.json (чтобы вернуть, даже если сервер перезапускали). */
public final class AzStore {
    public record Spot(String dimension, double x, double y, double z, float yaw, float pitch) {}

    private static final Map<UUID, Spot> SPOTS = new HashMap<>();
    private static boolean loaded = false;

    private AzStore() {}

    private static Path file() {
        return FMLPaths.GAMEDIR.get().resolve("adminpanel").resolve("az_locations.json");
    }

    private static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        Path file = file();
        if (!Files.exists(file)) return;
        try {
            JsonArray array = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement e : array) {
                try {
                    JsonObject o = e.getAsJsonObject();
                    SPOTS.put(UUID.fromString(o.get("player").getAsString()), new Spot(o.get("dimension").getAsString(),
                            o.get("x").getAsDouble(), o.get("y").getAsDouble(), o.get("z").getAsDouble(),
                            o.get("yaw").getAsFloat(), o.get("pitch").getAsFloat()));
                } catch (RuntimeException ex) {
                    AdminPanelMod.LOGGER.warn("Skipping broken az location entry");
                }
            }
        } catch (IOException | RuntimeException e) {
            AdminPanelMod.LOGGER.error("Could not read az locations", e);
        }
    }

    public static synchronized void put(UUID player, Spot spot) {
        ensureLoaded();
        SPOTS.put(player, spot);
        save();
    }

    public static synchronized Spot get(UUID player) {
        ensureLoaded();
        return SPOTS.get(player);
    }

    public static synchronized void remove(UUID player) {
        ensureLoaded();
        if (SPOTS.remove(player) != null) save();
    }

    private static void save() {
        JsonArray array = new JsonArray();
        for (Map.Entry<UUID, Spot> entry : SPOTS.entrySet()) {
            Spot s = entry.getValue();
            JsonObject o = new JsonObject();
            o.addProperty("player", entry.getKey().toString());
            o.addProperty("dimension", s.dimension());
            o.addProperty("x", s.x());
            o.addProperty("y", s.y());
            o.addProperty("z", s.z());
            o.addProperty("yaw", s.yaw());
            o.addProperty("pitch", s.pitch());
            array.add(o);
        }
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.writeString(file, array.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AdminPanelMod.LOGGER.error("Could not save az locations", e);
        }
    }
}
