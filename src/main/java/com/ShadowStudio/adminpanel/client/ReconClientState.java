// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import net.minecraft.client.Minecraft;

/**
 * Клиентские инструменты наблюдения. Сейчас: яркость (Fullbright, см. FullbrightState).
 * Ничего не отправляется на сервер, другим игрокам не видно.
 */
public final class ReconClientState {
    private ReconClientState() {}

    public static boolean brightness() {
        return FullbrightState.enabled();
    }

    public static void toggleBrightness() {
        FullbrightState.toggle();
    }

    public static void reset() {
        FullbrightState.reset();
    }

    /** Вызывается каждый клиентский тик. */
    public static void tick(Minecraft mc) {
        FullbrightState.tick();
    }
}
