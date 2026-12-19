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
import java.util.ArrayList;
import java.util.List;

/**
 * Пункты правил для причин наказаний: config/adminpanel-rules.json.
 * Файл читается при каждом открытии панели, поэтому правки видны без перезапуска сервера.
 */
public final class RulesFile {
    private static final int MAX_RULES = 64;
    private static final int MAX_LENGTH = 150;

    private static final String DEFAULT_CONTENT = """
            {
              "_comment": "Пункты правил для причин наказаний. Это ПРИМЕРЫ: замените их правилами своего проекта. Одна строка = один пункт, вставляется в причину как есть. Максимум 64 пункта, до 150 символов. Файл перечитывается при каждом открытии панели.",
              "rules": [
                "1.1 Пример: использование запрещённых модификаций (замените на правила вашего проекта)",
                "1.2 Пример: эксплуатация ошибок игры",
                "2.1 Пример: оскорбления игроков",
                "2.2 Пример: спам и флуд в чате",
                "2.3 Пример: реклама сторонних проектов",
                "3.1 Пример: гриферство"
              ]
            }
            """;

    private RulesFile() {}

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("adminpanel-rules.json");
    }

    public static List<String> load() {
        Path file = file();
        try {
            if (!Files.exists(file)) {
                Files.writeString(file, DEFAULT_CONTENT, StandardCharsets.UTF_8);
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
