// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PanelAction;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.RunActionPacket;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

/** Передвижение: полёт, скорость полёта и скорость бега (ползунки 1-10 + кнопки "Применить"). */
public class MovementScreen extends SubScreen {
    private static final int MIN_SPEED = 1;
    private static final int MAX_SPEED = 10;

    // Последние выбранные значения на время работы клиента (сервер скорости не присылает).
    private static int selectedFlySpeed = 1;
    private static int selectedWalkSpeed = 1;

    public MovementScreen(PanelContext ctx) {
        super(Component.translatable(PanelAction.Section.MOVEMENT.langKey()), ctx);
    }

    @Override
    protected void buildWidgets() {
        final int x = this.width / 2 - 100;
        int y = 45;

        if (ctx.has(PanelAction.FLY)) {
            addRenderableWidget(Button.builder(Component.translatable(PanelAction.FLY.langKey()),
                            b -> Net.CHANNEL.sendToServer(new RunActionPacket(PanelAction.FLY.id(), "")))
                    .bounds(x, y, 200, 20).build());
            y += 28;
        }
        if (ctx.has(PanelAction.FLY_SPEED)) {
            y = addSpeedControl(x, y, PanelAction.FLY_SPEED, "adminpanel.fly_speed_label", "adminpanel.fly_speed_apply",
                    selectedFlySpeed, v -> selectedFlySpeed = v);
        }
        if (ctx.has(PanelAction.WALK_SPEED)) {
            addSpeedControl(x, y, PanelAction.WALK_SPEED, "adminpanel.walk_speed_label", "adminpanel.walk_speed_apply",
                    selectedWalkSpeed, v -> selectedWalkSpeed = v);
        }
    }

    /** Ползунок + кнопка "Применить". Возвращает следующую свободную координату Y. */
    private int addSpeedControl(int x, int y, PanelAction action, String labelKey, String applyKey, int initial, IntConsumer onSelect) {
        SpeedSlider slider = new SpeedSlider(x, y, 200, 20, initial, labelKey, onSelect);
        addRenderableWidget(slider);
        addRenderableWidget(Button.builder(Component.translatable(applyKey),
                        b -> Net.CHANNEL.sendToServer(new RunActionPacket(action.id(), String.valueOf(slider.speed()))))
                .bounds(x, y + 24, 200, 20).build());
        return y + 24 + 20 + 12;
    }

    /** Ползунок только выбирает значение 1-10. Применяется оно кнопкой "Применить". */
    private static final class SpeedSlider extends AbstractSliderButton {
        private final String labelKey;
        private final IntConsumer onSelect;

        SpeedSlider(int x, int y, int width, int height, int initial, String labelKey, IntConsumer onSelect) {
            super(x, y, width, height, Component.empty(), toValue(initial));
            this.labelKey = labelKey;
            this.onSelect = onSelect;
            updateMessage();
        }

        private static double toValue(int speed) {
            return (speed - MIN_SPEED) / (double) (MAX_SPEED - MIN_SPEED);
        }

        int speed() {
            return MIN_SPEED + (int) Math.round(this.value * (MAX_SPEED - MIN_SPEED));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(labelKey, speed()));
        }

        @Override
        protected void applyValue() {
            int speed = speed();
            this.value = toValue(speed); // шаг 1
            onSelect.accept(speed);
        }
    }
}
