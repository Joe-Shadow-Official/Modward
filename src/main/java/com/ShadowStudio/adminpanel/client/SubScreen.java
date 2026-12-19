// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Основа окна раздела: заголовок и кнопка "Назад" в главное меню. */
public abstract class SubScreen extends Screen {
    protected final PanelContext ctx;

    protected SubScreen(Component title, PanelContext ctx) {
        super(title);
        this.ctx = ctx;
    }

    /** Создаёт виджеты раздела. Кнопку "Назад" добавлять не нужно. */
    protected abstract void buildWidgets();

    @Override
    protected final void init() {
        buildWidgets();
        addRenderableWidget(Button.builder(Component.translatable("adminpanel.back"), b -> this.minecraft.setScreen(new MainScreen(ctx)))
                .bounds(this.width / 2 - 50, this.height - 30, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
