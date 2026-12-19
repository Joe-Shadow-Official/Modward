// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Реестр мутов, выданных через панель: adminpanel/mutes.jsonl.
 * EssentialsX хранит муты у себя, и из мода списка не получить, поэтому панель ведёт свой реестр.
 * Муты, выданные командой в обход панели, в этом списке не появятся (но снять их можно по нику).
 */
public final class MuteStore {
    public record Mute(String name, String uuid, String reason, String admin, long time, long expires) {}

    private static final List<Mute> MUTES = new ArrayList<>();
    private static boolean loaded = false;

    private MuteStore() {}

    private static Path file() {
        return FMLPaths.GAMEDIR.get().resolve("adminpanel").resolve("mutes.jsonl");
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
                    MUTES.add(new Mute(o.get("name").getAsString(), o.get("uuid").getAsString(), o.get("reason").getAsString(),
                            o.get("admin").getAsString(), o.get("time").getAsLong(), o.get("expires").getAsLong()));
                } catch (RuntimeException e) {
                    AdminPanelMod.LOGGER.warn("Skipping broken mute line: {}", line);
                }
            }
        } catch (IOException e) {
            AdminPanelMod.LOGGER.error("Could not read mutes file", e);
        }
    }

    /** expires - момент окончания в миллисекундах, 0 = навсегда. */
    public static synchronized void add(String name, String uuid, String reason, String admin, long expires) {
        ensureLoaded();
        MUTES.removeIf(m -> m.name().equalsIgnoreCase(name));
        MUTES.add(new Mute(name, uuid == null ? "" : uuid, reason, admin, System.currentTimeMillis(), expires));
        save();
    }

    public static synchronized boolean remove(String name) {
        ensureLoaded();
        boolean removed = MUTES.removeIf(m -> m.name().equalsIgnoreCase(name));
        if (removed) save();
        return removed;
    }

    public static synchronized Optional<Mute> get(String name) {
        ensureLoaded();
        return MUTES.stream().filter(m -> m.name().equalsIgnoreCase(name)).findFirst();
    }

    public static synchronized List<Mute> all() {
        ensureLoaded();
        return new ArrayList<>(MUTES);
    }

    private static void save() {
        StringBuilder sb = new StringBuilder();
        for (Mute m : MUTES) {
            JsonObject o = new JsonObject();
            o.addProperty("name", m.name());
            o.addProperty("uuid", m.uuid());
            o.addProperty("reason", m.reason());
            o.addProperty("admin", m.admin());
            o.addProperty("time", m.time());
            o.addProperty("expires", m.expires());
            sb.append(o).append(System.lineSeparator());
        }
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AdminPanelMod.LOGGER.error("Could not save mutes", e);
        }
    }
}
