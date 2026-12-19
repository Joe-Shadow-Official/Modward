// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PanelAction;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.ReconPacket;
import com.ShadowStudio.adminpanel.net.RunActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.regex.Pattern;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Наблюдение: выбор игрока слева, справа кнопки наблюдения (AdminScope), просмотра инвентаря / эндер-сундука / аксессуаров (Inv View)
 * и переключатель яркости (клиентская функция).
 */
public class ReconScreen extends SubScreen {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");

    private final Set<String> manualNames = new LinkedHashSet<>(); // игроки не в сети, добавленные вручную
    private EditBox nameBox;
    private String selected = "";
    private Component status = Component.empty();
    private EntryList list;

    public ReconScreen(PanelContext ctx) {
        super(Component.translatable("adminpanel.section.recon"), ctx);
    }

    @Override
    protected void buildWidgets() {
        final int listW = this.width / 2 - 24;
        final int rx = this.width / 2 + 8;
        final int rw = this.width / 2 - 24;

        // поле для ника игрока, которого нет в сети (для просмотра инвентарей и т.п.)
        nameBox = new EditBox(this.font, 16, 44, listW - 70, 18, Component.translatable("adminpanel.punish.name_hint"));
        nameBox.setMaxLength(16);
        nameBox.setHint(Component.translatable("adminpanel.punish.name_hint"));
        addRenderableWidget(nameBox);
        addRenderableWidget(Button.builder(Component.translatable("adminpanel.punish.add"), b -> addManualName())
                .bounds(16 + listW - 66, 44, 66, 18).build());

        list = new EntryList(this.minecraft, listW, this.height, 68, this.height - 40, 16,
                name -> name.equals(selected), this::select, this.font);
        list.setLeftPos(16);
        addRenderableWidget(list);
        refreshList();

        int y = 44;
        y = playerButton(rx, y, rw, PanelAction.RC_SPECTATE, "spectate");
        y = simpleButton(rx, y, rw, PanelAction.RC_STOP);
        y = simpleButton(rx, y, rw, PanelAction.RC_POV);
        y = playerButton(rx, y, rw, PanelAction.RC_INV, "inv");
        y = playerButton(rx, y, rw, PanelAction.RC_ECHEST, "echest");
        y = playerButton(rx, y, rw, PanelAction.RC_CURIOS, "curios");
        y = playerButton(rx, y, rw, PanelAction.RC_CURIOS_COSMETIC, "curios_cosmetic");

        if (ctx.has(PanelAction.V_BRIGHT) || ctx.has(PanelAction.V_XRAY) || ctx.has(PanelAction.V_XRAY_VIEW)) y += 8;
        if (ctx.has(PanelAction.V_BRIGHT)) {
            addRenderableWidget(Button.builder(brightnessLabel(), b -> {
                ReconClientState.toggleBrightness();
                b.setMessage(brightnessLabel());
            }).bounds(rx, y, rw, 20).build());
            y += 24;
        }
        if (ctx.has(PanelAction.V_XRAY)) {
            addRenderableWidget(Button.builder(xrayLabel(), b -> {
                OreEspClient.cycleMode();
                b.setMessage(xrayLabel());
            }).bounds(rx, y, rw, 20).build());
            y += 24;
        }
        if (ctx.has(PanelAction.V_XRAY_VIEW)) {
            addRenderableWidget(Button.builder(xrayViewLabel(), b -> {
                if (!XrayCulling.toggle()) status = Component.translatable("adminpanel.recon.xray_view_empty");
                b.setMessage(xrayViewLabel());
            }).bounds(rx, y, rw, 20).build());
        }
    }

    private Component xrayViewLabel() {
        return Component.translatable(XrayCulling.isActive() ? "adminpanel.recon.xray_view_on" : "adminpanel.recon.xray_view_off");
    }

    private Component xrayLabel() {
        return Component.translatable("adminpanel.recon.xray_" + OreEspClient.mode());
    }

    private Component brightnessLabel() {
        return Component.translatable(ReconClientState.brightness() ? "adminpanel.recon.bright_on" : "adminpanel.recon.bright_off");
    }

    /** Кнопка действия над выбранным игроком. Возвращает следующую свободную координату Y. */
    private int playerButton(int x, int y, int w, PanelAction action, String type) {
        if (!ctx.has(action)) return y;
        addRenderableWidget(Button.builder(Component.translatable(action.langKey()), b -> {
            if (selected.isEmpty()) {
                status = Component.translatable("adminpanel.recon.need_player");
                return;
            }
            Net.CHANNEL.sendToServer(new ReconPacket(type, selected));
        }).bounds(x, y, w, 20).build());
        return y + 24;
    }

    /** Кнопка простой команды без игрока (выйти из наблюдения и т.п.). */
    private int simpleButton(int x, int y, int w, PanelAction action) {
        if (!ctx.has(action)) return y;
        addRenderableWidget(Button.builder(Component.translatable(action.langKey()),
                        b -> Net.CHANNEL.sendToServer(new RunActionPacket(action.id(), "")))
                .bounds(x, y, w, 20).build());
        return y + 24;
    }

    private List<String> onlineNames() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (PlayerInfo info : connection.getOnlinePlayers()) {
                names.add(info.getProfile().getName());
            }
        }
        names.addAll(manualNames);
        return new ArrayList<>(names);
    }

    private void refreshList() {
        List<EntryList.Item> items = new ArrayList<>();
        for (String name : onlineNames()) items.add(new EntryList.Item(name, ""));
        list.fill(items);
    }

    private void addManualName() {
        String name = nameBox.getValue().trim();
        if (!NAME.matcher(name).matches()) {
            status = Component.translatable("adminpanel.punish.bad_name");
            return;
        }
        manualNames.add(name);
        selected = name;
        nameBox.setValue("");
        status = Component.empty();
        refreshList();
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
