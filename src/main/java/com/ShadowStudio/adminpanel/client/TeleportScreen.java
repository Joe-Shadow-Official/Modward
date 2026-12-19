// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PanelAction;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.RunActionPacket;
import com.ShadowStudio.adminpanel.net.TeleportPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Телепортация: к игроку, игрока ко мне, по координатам (+ мир), назад.
 * Слева список игроков онлайн (выбирается один), справа кнопки и поля координат.
 * Поля координат при первом открытии заполняются текущей позицией игрока.
 */
public class TeleportScreen extends SubScreen {
    private String selected = "";
    private String x;
    private String y;
    private String z;
    private String world = "";
    private Component status = Component.empty();

    private EntryList list;

    public TeleportScreen(PanelContext ctx) {
        super(Component.translatable("adminpanel.section.teleport"), ctx);
        BlockPos pos = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.blockPosition() : BlockPos.ZERO;
        this.x = String.valueOf(pos.getX());
        this.y = String.valueOf(pos.getY());
        this.z = String.valueOf(pos.getZ());
    }

    @Override
    protected void buildWidgets() {
        final int listW = this.width / 2 - 24;
        final int rx = this.width / 2 + 8;
        final int rw = this.width / 2 - 24;

        // ---- слева: игроки онлайн ----
        list = new EntryList(this.minecraft, listW, this.height, 44, this.height - 40, 16,
                name -> name.equals(selected), this::select, this.font);
        list.setLeftPos(16);
        addRenderableWidget(list);
        refreshList();

        // ---- справа ----
        int y0 = 44;
        if (ctx.has(PanelAction.T_TO)) {
            addRenderableWidget(Button.builder(Component.translatable("adminpanel.tp.to"), b -> sendPlayerAction("to"))
                    .bounds(rx, y0, rw, 20).build());
            y0 += 24;
        }
        if (ctx.has(PanelAction.T_HERE)) {
            addRenderableWidget(Button.builder(Component.translatable("adminpanel.tp.here"), b -> sendPlayerAction("here"))
                    .bounds(rx, y0, rw, 20).build());
            y0 += 24;
        }

        if (ctx.has(PanelAction.T_POS)) {
            y0 += 8;
            int boxW = (rw - 8) / 3;
            addRenderableWidget(coordBox(rx, y0, boxW, "X", x, v -> x = v));
            addRenderableWidget(coordBox(rx + boxW + 4, y0, boxW, "Y", y, v -> y = v));
            addRenderableWidget(coordBox(rx + 2 * (boxW + 4), y0, boxW, "Z", z, v -> z = v));
            y0 += 24;

            EditBox worldBox = new EditBox(this.font, rx, y0, rw, 20, Component.translatable("adminpanel.tp.world"));
            worldBox.setMaxLength(40);
            worldBox.setHint(Component.translatable("adminpanel.tp.world"));
            worldBox.setValue(world);
            worldBox.setResponder(v -> world = v);
            addRenderableWidget(worldBox);
            y0 += 24;

            addRenderableWidget(Button.builder(Component.translatable("adminpanel.tp.pos"), b -> sendPos())
                    .bounds(rx, y0, rw, 20).build());
            y0 += 24;
        }

        if (ctx.has(PanelAction.T_BACK)) {
            y0 += 8;
            addRenderableWidget(Button.builder(Component.translatable("adminpanel.tp.back"),
                            b -> Net.CHANNEL.sendToServer(new RunActionPacket(PanelAction.T_BACK.id(), "")))
                    .bounds(rx, y0, rw, 20).build());
        }
    }

    private EditBox coordBox(int bx, int by, int w, String hint, String value, java.util.function.Consumer<String> onChange) {
        EditBox box = new EditBox(this.font, bx, by, w, 20, Component.literal(hint));
        box.setMaxLength(12);
        box.setFilter(s -> s.matches("-?\\d*(\\.\\d*)?"));
        box.setHint(Component.literal(hint));
        box.setValue(value);
        box.setResponder(onChange);
        return box;
    }

    private List<String> onlineNames() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (PlayerInfo info : connection.getOnlinePlayers()) {
                names.add(info.getProfile().getName());
            }
        }
        return new ArrayList<>(names);
    }

    private void refreshList() {
        List<EntryList.Item> items = new ArrayList<>();
        for (String name : onlineNames()) items.add(new EntryList.Item(name, ""));
        list.fill(items);
    }

    private void select(String name) {
        selected = name.equals(selected) ? "" : name; // повторный клик снимает выбор
        status = Component.empty();
    }

    private void sendPlayerAction(String mode) {
        if (selected.isEmpty()) {
            status = Component.translatable("adminpanel.tp.need_player");
            return;
        }
        Net.CHANNEL.sendToServer(new TeleportPacket(mode, selected, "", "", "", ""));
    }

    private void sendPos() {
        if (!isNumber(x) || !isNumber(y) || !isNumber(z)) {
            status = Component.translatable("adminpanel.tp.bad_coords");
            return;
        }
        Net.CHANNEL.sendToServer(new TeleportPacket("pos", "", x, y, z, world.trim()));
    }

    private static boolean isNumber(String s) {
        return s.matches("-?\\d{1,8}(\\.\\d{1,3})?");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Component who = selected.isEmpty() ? Component.translatable("adminpanel.tp.none") : Component.literal(selected);
        g.drawString(this.font, Component.translatable("adminpanel.tp.selected", who), 16, 32, 0xAAAAAA);
        g.drawString(this.font, status, this.width / 2 + 8, this.height - 60, 0xFFAA00);
    }
}
