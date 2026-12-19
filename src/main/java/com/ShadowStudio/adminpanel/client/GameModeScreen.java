// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PanelAction;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.RunActionPacket;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class GameModeScreen extends SubScreen {
    private static final PanelAction[] MODES = {
            PanelAction.GM_SURVIVAL, PanelAction.GM_CREATIVE, PanelAction.GM_ADVENTURE, PanelAction.GM_SPECTATOR
    };

    public GameModeScreen(PanelContext ctx) {
        super(Component.translatable(PanelAction.Section.GAMEMODE.langKey()), ctx);
    }

    private static final PanelAction[] TOGGLES = {PanelAction.VANISH, PanelAction.GOD};

    @Override
    protected void buildWidgets() {
        int y = addRow(MODES, 45);
        addRow(TOGGLES, y == 45 ? 45 : y + 8); // если режимов игры нет, переключатели встают на их место
    }

    /** Ряд кнопок по центру. Возвращает следующую свободную координату Y (или y, если кнопок нет). */
    private int addRow(PanelAction[] source, int y) {
        List<PanelAction> actions = new ArrayList<>();
        for (PanelAction a : source) {
            if (ctx.has(a)) actions.add(a);
        }
        if (actions.isEmpty()) return y;
        final int buttonW = 92;
        final int gap = 4;
        int total = actions.size() * buttonW + (actions.size() - 1) * gap;
        int x = this.width / 2 - total / 2;
        for (PanelAction a : actions) {
            addRenderableWidget(Button.builder(Component.translatable(a.langKey()),
                            b -> Net.CHANNEL.sendToServer(new RunActionPacket(a.id(), "")))
                    .bounds(x, y, buttonW, 20).build());
            x += buttonW + gap;
        }
        return y + 24;
    }
}
