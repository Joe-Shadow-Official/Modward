// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Журнал действий админов: logs/adminpanel-audit.log (время | кто | тип | подробности).
 * Пишется в отдельном потоке, чтобы не тормозить сервер.
 */
public final class AuditLog {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "adminpanel-audit");
        t.setDaemon(true);
        return t;
    });
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AuditLog() {}

    public static void log(String actor, String type, String details) {
        String line = LocalDateTime.now().format(TS) + " | " + actor + " | " + type + " | "
                + details.replace('\n', ' ').replace('\r', ' ') + System.lineSeparator();
        IO.execute(() -> {
            try {
                Path dir = FMLPaths.GAMEDIR.get().resolve("logs");
                Files.createDirectories(dir);
                Files.writeString(dir.resolve("adminpanel-audit.log"), line, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                AdminPanelMod.LOGGER.error("Could not write audit log", e);
            }
        });
    }
}
