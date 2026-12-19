// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PanelAction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Главное меню: по одной кнопке на раздел. Раздел показывается, если в нём есть хотя бы одно разрешённое действие.
 * Кнопка открывает окно раздела.
 */
public class MainScreen extends Screen {
    private final PanelContext ctx;

    public MainScreen(PanelContext ctx) {
        super(Component.translatable("adminpanel.title"));
        this.ctx = ctx;
    }

    @Override
    protected void init() {
        int y = 40;
        for (PanelAction.Section section : PanelAction.Section.values()) {
            if (!ctx.hasSection(section)) continue;
            addRenderableWidget(Button.builder(Component.translatable(section.langKey()), b -> open(section))
                    .bounds(this.width / 2 - 100, y, 200, 20).build());
            y += 24;
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(this.width / 2 - 50, this.height - 30, 100, 20).build());
    }

    private void open(PanelAction.Section section) {
        switch (section) {
            case GAMEMODE -> this.minecraft.setScreen(new GameModeScreen(ctx));
            case MOVEMENT -> this.minecraft.setScreen(new MovementScreen(ctx));
            case TELEPORT -> this.minecraft.setScreen(new TeleportScreen(ctx));
            case AZ -> this.minecraft.setScreen(new AzScreen(ctx));
            case RECON -> this.minecraft.setScreen(new ReconScreen(ctx));
            case PUNISH -> this.minecraft.setScreen(new PunishScreen(ctx));
            case REVOKE -> this.minecraft.setScreen(new RevokeScreen(ctx));
        }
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
