// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.RevokeCategory;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.RevokeListPacket;
import com.ShadowStudio.adminpanel.net.RevokeListRequestPacket;
import com.ShadowStudio.adminpanel.net.RevokePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Снятие наказаний: выбор категории (баны / муты / варны), список с поиском и мультивыбором, кнопка "Снять выбранные".
 * Списки присылает сервер. Игрока, которого нет в списке, можно добавить по нику (для банов и мутов).
 */
public class RevokeScreen extends SubScreen {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");

    private final List<RevokeCategory> categories = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();
    private final Set<String> manual = new LinkedHashSet<>();

    private int categoryIdx = 0;
    private int warnModeIdx = 0; // 0 = последний варн, 1 = все варны
    private String search = "";
    private List<String> names = List.of();
    private List<String> infos = List.of();
    private boolean loading = true;
    private boolean scanning = false;
    private Component status = Component.empty();

    private EntryList list;
    private EditBox nameBox;

    public RevokeScreen(PanelContext ctx) {
        super(Component.translatable("adminpanel.section.revoke"), ctx);
        for (RevokeCategory c : RevokeCategory.values()) {
            if (ctx.has(c.action())) categories.add(c);
        }
        if (!categories.isEmpty()) requestList();
    }

    private RevokeCategory category() {
        return categories.get(categoryIdx);
    }

    private void requestList() {
        loading = true;
        Net.CHANNEL.sendToServer(new RevokeListRequestPacket(category().id()));
    }

    /** Вызывается, когда сервер прислал список. */
    public void setList(RevokeListPacket packet) {
        if (categories.isEmpty() || !packet.category().equals(category().id())) return;
        names = packet.names();
        infos = packet.infos();
        loading = false;
        scanning = packet.scanning();
        if (list != null) refreshList();
    }

    @Override
    protected void buildWidgets() {
        if (categories.isEmpty()) return;

        final int listW = this.width / 2 - 24;
        final int rx = this.width / 2 + 8;
        final int rw = this.width / 2 - 24;

        // ---- слева: поиск и список ----
        EditBox searchBox = new EditBox(this.font, 16, 44, listW, 18, Component.translatable("adminpanel.revoke.search"));
        searchBox.setMaxLength(32);
        searchBox.setHint(Component.translatable("adminpanel.revoke.search"));
        searchBox.setValue(search);
        searchBox.setResponder(value -> {
            search = value;
            if (list != null) refreshList();
        });
        addRenderableWidget(searchBox);

        list = new EntryList(this.minecraft, listW, this.height, 68, this.height - 40, 16, selected::contains, this::toggle, this.font);
        list.setLeftPos(16);
        addRenderableWidget(list);
        refreshList();

        // ---- справа: категория и параметры ----
        int y = 44;
        addRenderableWidget(CycleButton.<RevokeCategory>builder(c -> Component.translatable(c.langKey()))
                .withValues(categories).withInitialValue(category())
                .create(rx, y, rw, 20, Component.translatable("adminpanel.revoke.category"), (btn, value) -> {
                    categoryIdx = categories.indexOf(value);
                    selected.clear();
                    manual.clear();
                    names = List.of();
                    infos = List.of();
                    search = "";
                    status = Component.empty();
                    requestList();
                    rebuildWidgets();
                }));
        y += 24;

        if (category() == RevokeCategory.WARN) {
            addRenderableWidget(CycleButton.<Integer>builder(i -> Component.translatable(
                            i == 0 ? "adminpanel.revoke.warn_last" : "adminpanel.revoke.warn_all"))
                    .withValues(List.of(0, 1)).withInitialValue(warnModeIdx).displayOnlyValue()
                    .create(rx, y, rw, 20, Component.empty(), (btn, value) -> warnModeIdx = value));
            y += 24;
        } else {
            nameBox = new EditBox(this.font, rx, y, rw - 70, 20, Component.translatable("adminpanel.punish.name_hint"));
            nameBox.setMaxLength(16);
            nameBox.setHint(Component.translatable("adminpanel.punish.name_hint"));
            addRenderableWidget(nameBox);
            addRenderableWidget(Button.builder(Component.translatable("adminpanel.punish.add"), b -> addManualName())
                    .bounds(rx + rw - 66, y, 66, 20).build());
            y += 24;
        }

        addRenderableWidget(Button.builder(Component.translatable("adminpanel.punish.clear"), b -> {
            selected.clear();
            status = Component.empty();
        }).bounds(rx, y, rw, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("adminpanel.revoke.execute"), b -> execute())
                .bounds(rx, this.height - 64, rw, 20).build());
    }

    // ------------------------------------------------------------------ list

    private List<EntryList.Item> visibleItems() {
        String needle = search.trim().toLowerCase(Locale.ROOT);
        List<EntryList.Item> items = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            seen.add(name.toLowerCase(Locale.ROOT));
            if (needle.isEmpty() || name.toLowerCase(Locale.ROOT).contains(needle)) {
                items.add(new EntryList.Item(name, infos.get(i)));
            }
        }
        for (String name : manual) {
            if (seen.contains(name.toLowerCase(Locale.ROOT))) continue;
            if (needle.isEmpty() || name.toLowerCase(Locale.ROOT).contains(needle)) {
                items.add(new EntryList.Item(name, ""));
            }
        }
        return items;
    }

    private void refreshList() {
        list.fill(visibleItems());
    }

    private void toggle(String name) {
        if (!selected.remove(name)) selected.add(name);
        status = Component.empty();
    }

    private void addManualName() {
        String name = nameBox.getValue().trim();
        if (!NAME.matcher(name).matches()) {
            status = Component.translatable("adminpanel.punish.bad_name");
            return;
        }
        manual.add(name);
        selected.add(name);
        nameBox.setValue("");
        status = Component.empty();
        refreshList();
    }

    // ------------------------------------------------------------------ execute

    private void execute() {
        if (selected.isEmpty()) {
            status = Component.translatable("adminpanel.punish.need_players");
            return;
        }
        final RevokeCategory cat = category();
        final String mode = cat == RevokeCategory.WARN ? (warnModeIdx == 0 ? "last" : "all") : "";
        final List<String> targets = new ArrayList<>(selected);

        String doKey = switch (cat) {
            case BAN -> "adminpanel.revoke.do.ban";
            case MUTE -> "adminpanel.revoke.do.mute";
            case WARN -> "all".equals(mode) ? "adminpanel.revoke.do.warn_all" : "adminpanel.revoke.do.warn_last";
        };
        String shown = targets.size() > 10 ? String.join(", ", targets.subList(0, 10)) + "..." : String.join(", ", targets);
        Component message = Component.translatable("adminpanel.revoke.confirm_text", Component.translatable(doKey), targets.size(), shown);

        this.minecraft.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                Net.CHANNEL.sendToServer(new RevokePacket(cat.id(), targets, mode));
                selected.clear();
                manual.clear();
                status = Component.translatable("adminpanel.punish.sent");
                requestList(); // сервер обработает пакеты по порядку и пришлёт уже обновлённый список
            }
            this.minecraft.setScreen(this);
        }, Component.translatable("adminpanel.punish.confirm_title"), message));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (categories.isEmpty() || list == null) return;
        final int rx = this.width / 2 + 8;
        g.drawString(this.font, Component.translatable("adminpanel.punish.selected", selected.size()), 16, 32, 0xAAAAAA);
        g.drawString(this.font, status, rx, this.height - 84, 0xFFAA00);
        if (scanning) {
            g.drawString(this.font, Component.translatable("adminpanel.revoke.scanning"), 16, this.height - 28, 0xFFAA00);
        }
        if (loading) {
            g.drawString(this.font, Component.translatable("adminpanel.revoke.loading"), 22, 76, 0xAAAAAA);
        } else if (visibleItems().isEmpty()) {
            g.drawString(this.font, Component.translatable("adminpanel.revoke.empty"), 22, 76, 0xAAAAAA);
        }
    }
}
