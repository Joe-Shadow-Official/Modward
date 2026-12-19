// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Список строк "ник + пояснение" с мультивыбором: клик ставит или снимает отметку. */
final class EntryList extends ObjectSelectionList<EntryList.Row> {
    record Item(String name, String info) {}

    private final Predicate<String> isSelected;
    private final Consumer<String> toggle;
    private final Font font;

    EntryList(Minecraft mc, int width, int height, int top, int bottom, int itemHeight,
              Predicate<String> isSelected, Consumer<String> toggle, Font font) {
        super(mc, width, height, top, bottom, itemHeight);
        this.isSelected = isSelected;
        this.toggle = toggle;
        this.font = font;
    }

    void fill(List<Item> items) {
        this.clearEntries();
        for (Item item : items) {
            this.addEntry(new Row(item, isSelected, toggle, font));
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
        private final Item item;
        private final Predicate<String> isSelected;
        private final Consumer<String> toggle;
        private final Font font;

        Row(Item item, Predicate<String> isSelected, Consumer<String> toggle, Font font) {
            this.item = item;
            this.isSelected = isSelected;
            this.toggle = toggle;
            this.font = font;
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            boolean on = isSelected.test(item.name());
            String label = (on ? "[x] " : "[  ] ") + item.name();
            g.drawString(font, label, left + 4, top + 3, on ? 0x55FF55 : 0xFFFFFF);
            if (!item.info().isEmpty()) {
                int x = left + 4 + font.width(label) + 8;
                String clipped = font.plainSubstrByWidth(item.info(), Math.max(0, width - (x - left) - 8));
                g.drawString(font, clipped, x, top + 3, 0x909090);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0) {
                toggle.accept(item.name());
                return true;
            }
            return false;
        }

        @Override
        public Component getNarration() {
            return Component.literal(item.name());
        }
    }
}
