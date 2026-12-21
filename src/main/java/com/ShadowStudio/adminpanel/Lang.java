// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side translations. Messages are sent to players as plain text, so players without the mod see them too.
 * Language comes from config/adminpanel.toml: general.language ("en" or "ru"). Bundles: assets/adminpanel/server_lang/.
 */
public final class Lang {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String DEFAULT = "en";
    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();

    private Lang() {}

    /** Translates a key; {0}, {1}... are replaced by the arguments. Falls back to English, then to the key itself. */
    public static String tr(String key, Object... args) {
        String s = bundle(code()).get(key);
        if (s == null) s = bundle(DEFAULT).get(key);
        if (s == null) return key;
        return format(s, args);
    }

    private static String format(String s, Object[] args) {
        if (args.length == 0 || s.indexOf('{') < 0) return s;
        StringBuilder out = new StringBuilder(s.length() + 16);
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '{') {
                int j = i + 1;
                while (j < s.length() && Character.isDigit(s.charAt(j))) j++;
                if (j > i + 1 && j < s.length() && s.charAt(j) == '}') {
                    int index = Integer.parseInt(s.substring(i + 1, j));
                    out.append(index < args.length ? String.valueOf(args[index]) : s.substring(i, j + 1));
                    i = j + 1;
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static String code() {
        try {
            return AdminPanelConfig.LANGUAGE.get();
        } catch (RuntimeException e) { // config not loaded yet
            return DEFAULT;
        }
    }

    private static Map<String, String> bundle(String code) {
        return CACHE.computeIfAbsent(code, Lang::load);
    }

    private static Map<String, String> load(String code) {
        String path = "/assets/adminpanel/server_lang/" + code + ".json";
        try (InputStream in = Lang.class.getResourceAsStream(path)) {
            if (in == null) return Map.of();
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                Map<String, String> map = new Gson().fromJson(reader, new TypeToken<Map<String, String>>() {}.getType());
                return map == null ? Map.of() : map;
            }
        } catch (Exception e) {
            LOGGER.warn("Could not load language file {}", path, e);
            return Map.of();
        }
    }
}
