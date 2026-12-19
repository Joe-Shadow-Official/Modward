// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;

/**
 * Настоящая яркость (Fullbright): вместо ночного зрения, которое светит только на поверхности, игре подсовывается "гамма" 1-20,
 * из-за чего карта освещения даёт максимум света для КАЖДОГО блока, в том числе скрытого или в закрытых пещерах.
 * Включение и выключение плавные (20 тиков). Подмену выполняют миксины LightTextureMixin и MinecraftMixin.
 * Идея метода (подмена параметра гаммы в карте освещения) известна по мод X-Ray от ate47 (The Unlicense); код написан заново.
 */
public final class FullbrightState {
    private static final int MAX_LEVEL = 20;

    private static boolean enabled = false;
    private static volatile int level = 0;
    private static OptionInstance<Double> bypass;

    private FullbrightState() {}

    public static boolean enabled() {
        return enabled;
    }

    /** Подмена нужна, пока яркость включена или ещё плавно гаснет. */
    public static boolean active() {
        return level > 0;
    }

    public static void toggle() {
        enabled = !enabled;
    }

    public static void reset() {
        enabled = false;
        level = 0;
    }

    /** Каждый клиентский тик: плавно меняем уровень от 0 до 20. */
    public static void tick() {
        if (enabled && level < MAX_LEVEL) {
            level++;
        } else if (!enabled && level > 0) {
            level--;
        }
    }

    /**
     * Фальшивая настройка "гамма", значение которой равно текущему уровню (0-20) вместо обычных 0-1.
     * Трюк: у настройки хранится значение 1.0, а при чтении оно преобразуется в уровень; set(1.0) заставляет пересчитать его.
     */
    public static OptionInstance<Double> gammaBypass() {
        if (bypass == null) {
            bypass = new OptionInstance<Double>("options.gamma", OptionInstance.noTooltip(),
                    (caption, value) -> Component.empty(),
                    OptionInstance.UnitDouble.INSTANCE.<Double>xmap(d -> (double) level, d -> 1.0D),
                    1.0D, v -> {});
        }
        bypass.set(1.0D);
        return bypass;
    }
}
