// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel;

import com.mojang.logging.LogUtils;
import com.ShadowStudio.adminpanel.net.Net;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(AdminPanelMod.MODID)
public class AdminPanelMod {
    public static final String MODID = "adminpanel";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AdminPanelMod() {
        Net.init();
        // Файл настроек: <папка сервера>/config/adminpanel.toml
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AdminPanelConfig.SPEC, "adminpanel.toml");
        // Все остальные обработчики событий подключаются аннотациями @Mod.EventBusSubscriber.
    }
}
