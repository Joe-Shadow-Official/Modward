// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ClientKeys {
    /** Клавиша открытия панели (по умолчанию K; меняется в настройках управления). */
    public static final KeyMapping OPEN = new KeyMapping("key.adminpanel.open", GLFW.GLFW_KEY_K, "key.categories.adminpanel");

    private ClientKeys() {}
}
