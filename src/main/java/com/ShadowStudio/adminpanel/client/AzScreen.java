// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PanelAction;
import com.ShadowStudio.adminpanel.net.AzPacket;
import com.ShadowStudio.adminpanel.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Админ-зона: свои кнопки (уйти / вернуться) и кнопки с выбранным игроком (привести на допрос / вернуть).
 * Слева список игроков онлайн, выбирается один.
 */
public class AzScreen extends SubScreen {
    private String selected = "";
    private Component status = Component.empty();
    private EntryList list;

    public AzScreen(PanelContext ctx) {
        super(Component.translatable("adminpanel.section.az"), ctx);
    }

    @Override
    protected void buildWidgets() {
        final int listW = this.width / 2 - 24;
        final int rx = this.width / 2 + 8;
        final int rw = this.width / 2 - 24;

        list = new EntryList(this.minecraft, listW, this.height, 44, this.height - 40, 16,
                name -> name.equals(selected), this::select, this.font);
        list.setLeftPos(16);
        addRenderableWidget(list);
        refreshList();

        int y = 44;
        y = ownButton(rx, y, rw, PanelAction.AZ_GO, "go", "adminpanel.az.go");
        y = ownButton(rx, y, rw, PanelAction.AZ_BACK, "back", "adminpanel.az.back");
        if (ctx.has(PanelAction.AZ_BRING) || ctx.has(PanelAction.AZ_RETURN)) y += 8;
        y = playerButton(rx, y, rw, PanelAction.AZ_BRING, "bring", "adminpanel.az.bring");
        playerButton(rx, y, rw, PanelAction.AZ_RETURN, "return", "adminpanel.az.return");
    }

    private int ownButton(int x, int y, int w, PanelAction action, String type, String langKey) {
        if (!ctx.has(action)) return y;
        addRenderableWidget(Button.builder(Component.translatable(langKey),
                b -> Net.CHANNEL.sendToServer(new AzPacket(type, ""))).bounds(x, y, w, 20).build());
        return y + 24;
    }

    private int playerButton(int x, int y, int w, PanelAction action, String type, String langKey) {
        if (!ctx.has(action)) return y;
        addRenderableWidget(Button.builder(Component.translatable(langKey), b -> {
            if (selected.isEmpty()) {
                status = Component.translatable("adminpanel.tp.need_player");
                return;
            }
            Net.CHANNEL.sendToServer(new AzPacket(type, selected));
        }).bounds(x, y, w, 20).build());
        return y + 24;
    }

    private List<String> onlineNames() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (PlayerInfo info : connection.getOnlinePlayers()) names.add(info.getProfile().getName());
        }
        return new ArrayList<>(names);
    }

    private void refreshList() {
        List<EntryList.Item> items = new ArrayList<>();
        for (String name : onlineNames()) items.add(new EntryList.Item(name, ""));
        list.fill(items);
    }

    private void select(String name) {
        selected = name.equals(selected) ? "" : name;
        status = Component.empty();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Component who = selected.isEmpty() ? Component.translatable("adminpanel.tp.none") : Component.literal(selected);
        g.drawString(this.font, Component.translatable("adminpanel.tp.selected", who), 16, 32, 0xAAAAAA);
        g.drawString(this.font, status, this.width / 2 + 8, this.height - 60, 0xFFAA00);
    }
}
