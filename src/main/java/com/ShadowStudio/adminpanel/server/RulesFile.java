// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.Lang;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Пункты правил для причин наказаний: config/adminpanel-rules.json.
 * Файл читается при каждом открытии панели, поэтому правки видны без перезапуска сервера.
 */
public final class RulesFile {
    private static final int MAX_RULES = 64;
    private static final int MAX_LENGTH = 150;

    /** Example rules file, created on first run in the language chosen in the config. */
    private static String defaultContent() {
        JsonObject root = new JsonObject();
        root.addProperty("_comment", Lang.tr("rules.comment"));
        JsonArray rules = new JsonArray();
        for (int i = 1; i <= 6; i++) rules.add(Lang.tr("rules.example." + i));
        root.add("rules", rules);
        return new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root) + "\n";
    }

    private RulesFile() {}

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("adminpanel-rules.json");
    }

    public static List<String> load() {
        Path file = file();
        try {
            if (!Files.exists(file)) {
                Files.writeString(file, defaultContent(), StandardCharsets.UTF_8);
            }
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray array = root.getAsJsonArray("rules");
            List<String> rules = new ArrayList<>();
            for (JsonElement element : array) {
                String rule = element.getAsString().trim();
                if (rule.isEmpty()) continue;
                rules.add(rule.length() > MAX_LENGTH ? rule.substring(0, MAX_LENGTH) : rule);
                if (rules.size() >= MAX_RULES) break;
            }
            return rules;
        } catch (IOException | RuntimeException e) {
            AdminPanelMod.LOGGER.error("Could not read {}", file, e);
            return List.of();
        }
    }
}
