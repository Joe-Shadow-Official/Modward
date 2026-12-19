// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Разбор сроков вида 15m, 7d, 1mo в миллисекунды (месяц = 30 дней, год = 365 дней). */
public final class DurationUtil {
    private static final Pattern P = Pattern.compile("^(\\d{1,4})(s|m|h|d|w|mo|y)$");

    private DurationUtil() {}

    public static long toMillis(String duration) {
        Matcher m = P.matcher(duration);
        if (!m.matches()) return 0L;
        long n = Long.parseLong(m.group(1));
        return switch (m.group(2)) {
            case "s" -> n * 1000L;
            case "m" -> n * 60_000L;
            case "h" -> n * 3_600_000L;
            case "d" -> n * 86_400_000L;
            case "w" -> n * 7 * 86_400_000L;
            case "mo" -> n * 30 * 86_400_000L;
            default -> n * 365 * 86_400_000L;
        };
    }
}
