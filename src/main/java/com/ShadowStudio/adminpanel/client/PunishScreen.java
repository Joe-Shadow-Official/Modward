// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.PunishType;
import com.ShadowStudio.adminpanel.net.Net;
import com.ShadowStudio.adminpanel.net.PunishPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * Окно наказаний: список игроков онлайн с мультивыбором (+ ввод ника вручную для тех, кого нет в сети),
 * вид наказания, срок, пункт правил, комментарий. Перед выполнением - окно подтверждения.
 * Состояние хранится в полях, поэтому сохраняется при перерисовке окна и после подтверждения.
 */
public class PunishScreen extends SubScreen {
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");
    private static final String PERMANENT = "perm";

    private final List<PunishType> types = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();
    private final Set<String> manualNames = new LinkedHashSet<>();

    private int typeIdx = 0;
    private int durationIdx = 0;
    private int ruleIdx = 0; // 0 = без пункта правил
    private String comment = "";
    private Component status = Component.empty();

    private PlayerList list;
    private EditBox nameBox;

    public PunishScreen(PanelContext ctx) {
        super(Component.translatable("adminpanel.section.punish"), ctx);
        for (PunishType t : PunishType.values()) {
            if (ctx.has(t.action())) types.add(t);
        }
    }

    private PunishType currentType() {
        return types.get(typeIdx);
    }

    private List<String> durationOptions() {
        List<String> options = new ArrayList<>(ctx.durations());
        if (currentType() == PunishType.MUTE) options.add(PERMANENT); // мут можно выдать навсегда
        return options;
    }

    @Override
    protected void buildWidgets() {
        if (types.isEmpty()) return;

        final int listW = this.width / 2 - 24;
        final int rx = this.width / 2 + 8;
        final int rw = this.width / 2 - 24;

        // ---- левая часть: список игроков ----
        list = new PlayerList(this.minecraft, listW, this.height, 44, this.height - 40, 16, selected, this::toggle, this.font);
        list.setLeftPos(16);
        addRenderableWidget(list);
        refreshList();

        // ---- правая часть: параметры ----
        int y = 44;
        addRenderableWidget(CycleButton.<PunishType>builder(t -> Component.translatable(t.langKey()))
                .withValues(types).withInitialValue(currentType())
                .create(rx, y, rw, 20, Component.translatable("adminpanel.punish.type"), (btn, value) -> {
                    typeIdx = types.indexOf(value);
                    durationIdx = 0;
                    rebuildWidgets(); // срок зависит от вида наказания
                }));
        y += 24;

        if (currentType().usesDuration()) {
            List<String> options = durationOptions();
            if (!options.isEmpty()) {
                if (durationIdx >= options.size()) durationIdx = 0;
                addRenderableWidget(CycleButton.<String>builder(s -> PERMANENT.equals(s)
                                ? Component.translatable("adminpanel.punish.perm") : Component.literal(s))
                        .withValues(options).withInitialValue(options.get(durationIdx))
                        .create(rx, y, rw, 20, Component.translatable("adminpanel.punish.duration"),
                                (btn, value) -> durationIdx = options.indexOf(value)));
                y += 24;
            }
        }

        List<Integer> ruleIndexes = IntStream.rangeClosed(0, ctx.rules().size()).boxed().toList();
        if (ruleIdx >= ruleIndexes.size()) ruleIdx = 0;
        addRenderableWidget(CycleButton.<Integer>builder(i -> i == 0
                        ? Component.translatable("adminpanel.punish.no_rule") : Component.literal(ctx.rules().get(i - 1)))
                .withValues(ruleIndexes).withInitialValue(ruleIdx)
                .create(rx, y, rw, 20, Component.translatable("adminpanel.punish.rule"), (btn, value) -> ruleIdx = value));
        y += 24;

        EditBox commentBox = new EditBox(this.font, rx, y, rw, 20, Component.translatable("adminpanel.punish.comment"));
        commentBox.setMaxLength(120);
        commentBox.setHint(Component.translatable("adminpanel.punish.comment"));
        commentBox.setValue(comment);
        commentBox.setResponder(value -> comment = value);
        addRenderableWidget(commentBox);
        y += 30;

        nameBox = new EditBox(this.font, rx, y, rw - 70, 20, Component.translatable("adminpanel.punish.name_hint"));
        nameBox.setMaxLength(16);
        nameBox.setHint(Component.translatable("adminpanel.punish.name_hint"));
        addRenderableWidget(nameBox);
        addRenderableWidget(Button.builder(Component.translatable("adminpanel.punish.add"), b -> addManualName())
                .bounds(rx + rw - 66, y, 66, 20).build());
        y += 24;

        addRenderableWidget(Button.builder(Component.translatable("adminpanel.punish.clear"), b -> {
            selected.clear();
            status = Component.empty();
        }).bounds(rx, y, rw, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("adminpanel.punish.execute"), b -> execute())
                .bounds(rx, this.height - 64, rw, 20).build());
    }

    // ------------------------------------------------------------------ players

    private Collection<String> allNames() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (PlayerInfo info : connection.getOnlinePlayers()) {
                names.add(info.getProfile().getName());
            }
        }
        names.addAll(manualNames);
        names.addAll(selected);
        return names;
    }

    private void refreshList() {
        list.fill(allNames());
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
        manualNames.add(name);
        selected.add(name);
        nameBox.setValue("");
        status = Component.empty();
        refreshList();
    }

    // ------------------------------------------------------------------ execute

    private String buildReason() {
        String rule = ruleIdx == 0 ? "" : ctx.rules().get(ruleIdx - 1);
        String extra = comment.trim();
        if (rule.isEmpty()) return extra;
        return extra.isEmpty() ? rule : rule + " - " + extra;
    }

    private void execute() {
        if (selected.isEmpty()) {
            status = Component.translatable("adminpanel.punish.need_players");
            return;
        }
        String reason = buildReason();
        if (reason.isEmpty()) {
            status = Component.translatable("adminpanel.punish.need_reason");
            return;
        }
        PunishType type = currentType();
        String duration = "";
        if (type.usesDuration()) {
            List<String> options = durationOptions();
            if (options.isEmpty()) {
                status = Component.translatable("adminpanel.punish.need_duration");
                return;
            }
            duration = options.get(Math.min(durationIdx, options.size() - 1));
        }

        final String finalDuration = duration;
        final List<String> targets = new ArrayList<>(selected);
        Component message = Component.translatable("adminpanel.punish.confirm_text",
                Component.translatable(type.langKey()), targets.size(), String.join(", ", targets));
        this.minecraft.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                Net.CHANNEL.sendToServer(new PunishPacket(type.id(), targets, finalDuration, reason));
                selected.clear();
                status = Component.translatable("adminpanel.punish.sent");
            }
            this.minecraft.setScreen(this);
        }, Component.translatable("adminpanel.punish.confirm_title"), message));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (types.isEmpty()) return;
        final int rx = this.width / 2 + 8;
        g.drawString(this.font, Component.translatable("adminpanel.punish.selected", selected.size()), 16, 32, 0xAAAAAA);
        g.drawString(this.font, status, rx, this.height - 84, 0xFFAA00);
    }

    // ------------------------------------------------------------------ player list

    /** Список с мультивыбором: клик по строке ставит/снимает отметку. */
    private static final class PlayerList extends ObjectSelectionList<PlayerList.Row> {
        private final Set<String> selected;
        private final Consumer<String> toggle;
        private final Font font;

        PlayerList(Minecraft mc, int width, int height, int top, int bottom, int itemHeight,
                   Set<String> selected, Consumer<String> toggle, Font font) {
            super(mc, width, height, top, bottom, itemHeight);
            this.selected = selected;
            this.toggle = toggle;
            this.font = font;
        }

        void fill(Collection<String> names) {
            this.clearEntries();
            for (String name : names) {
                this.addEntry(new Row(name, selected::contains, toggle, font));
            }
        }

        @Override
        public int getRowWidth() {
            return this.width - 16;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.x1 - 6;
        }

        static final class Row extends ObjectSelectionList.Entry<Row> {
            private final String name;
            private final Predicate<String> isSelected;
            private final Consumer<String> toggle;
            private final Font font;

            Row(String name, Predicate<String> isSelected, Consumer<String> toggle, Font font) {
                this.name = name;
                this.isSelected = isSelected;
                this.toggle = toggle;
                this.font = font;
            }

            @Override
            public void render(GuiGraphics g, int index, int top, int left, int width, int height,
                               int mouseX, int mouseY, boolean hovered, float partialTick) {
                boolean on = isSelected.test(name);
                g.drawString(font, (on ? "[x] " : "[  ] ") + name, left + 4, top + 3, on ? 0x55FF55 : 0xFFFFFF);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (button == 0) {
                    toggle.accept(name);
                    return true;
                }
                return false;
            }

            @Override
            public Component getNarration() {
                return Component.literal(name);
            }
        }
    }
}
