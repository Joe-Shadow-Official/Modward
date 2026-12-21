// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
// Contains logic ported from Inv View, (c) RazorPlay01, MIT License: see LICENSE_InvView
package com.ShadowStudio.adminpanel.server;

import com.ShadowStudio.adminpanel.Lang;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Окно просмотра и правки инвентаря игрока (обычный, эндер-сундук, аксессуары Curios, их косметика).
 * Сервер открывает клиенту обычное окно сундука, но слоты в нём привязаны к инвентарю цели.
 * Если у зрителя нет права на правку, окно только для просмотра (все клики игнорируются).
 * Устройство окна повторяет мод Inv View (c) RazorPlay01, MIT License, см. LICENSE_InvView.
 */
public final class ViewMenu extends AbstractContainerMenu {
    public enum Kind {
        INV("inv", "inv.kind.inv"),
        ECHEST("echest", "inv.kind.echest"),
        CURIOS("curios", "inv.kind.curios"),
        CURIOS_COSMETIC("curios_cosmetic", "inv.kind.curios_cosmetic");

        private final String id;
        private final String title;

        Kind(String id, String title) {
            this.id = id;
            this.title = title;
        }

        public String id() { return id; }

        public String title() { return Lang.tr(title); }

        public static Optional<Kind> byId(String id) {
            for (Kind k : values()) if (k.id.equals(id)) return Optional.of(k);
            return Optional.empty();
        }
    }

    private final ServerPlayer viewer;
    private final ServerPlayer target;
    private final boolean offlineCopy;
    private final Kind kind;
    private final boolean canEdit;
    private final int viewSlots;

    public ViewMenu(int containerId, ServerPlayer viewer, ServerPlayer target, boolean offlineCopy, Kind kind, boolean canEdit) {
        super(menuType(rows(kind, target)), containerId);
        this.viewer = viewer;
        this.target = target;
        this.offlineCopy = offlineCopy;
        this.kind = kind;
        this.canEdit = canEdit;
        int rows = rows(kind, target);
        this.viewSlots = rows * 9;
        addTargetSlots();
        addViewerSlots(rows);
    }

    public UUID targetId() { return target.getUUID(); }

    public Kind kind() { return kind; }

    public ServerPlayer target() { return target; }

    public boolean offlineCopy() { return offlineCopy; }

    private static int rows(Kind kind, ServerPlayer target) {
        int count = switch (kind) {
            case INV -> 45; // 5 рядов: 36 слотов + броня (4) + вторая рука (1) + 4 пустых
            case ECHEST -> target.getEnderChestInventory().getContainerSize();
            case CURIOS -> CuriosBridge.slots(target, false).size();
            case CURIOS_COSMETIC -> CuriosBridge.slots(target, true).size();
        };
        return Math.max(1, Math.min(6, (count + 8) / 9));
    }

    private static MenuType<?> menuType(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
    }

    private static Slot blocked(int x, int y) {
        return new Slot(new SimpleContainer(1), 0, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        };
    }

    private void addTargetSlots() {
        List<CuriosBridge.HandlerSlot> curios = kind == Kind.CURIOS ? CuriosBridge.slots(target, false)
                : kind == Kind.CURIOS_COSMETIC ? CuriosBridge.slots(target, true) : List.of();
        Container ender = kind == Kind.ECHEST ? target.getEnderChestInventory() : null;

        for (int i = 0; i < viewSlots; i++) {
            int x = 8 + (i % 9) * 18;
            int y = 18 + (i / 9) * 18;
            Slot slot;
            switch (kind) {
                case INV -> slot = i < 41 ? new Slot(target.getInventory(), i, x, y) : blocked(x, y);
                case ECHEST -> slot = i < ender.getContainerSize() ? new Slot(ender, i, x, y) : blocked(x, y);
                default -> slot = i < curios.size()
                        ? new SlotItemHandler(curios.get(i).handler(), curios.get(i).index(), x, y) : blocked(x, y);
            }
            addSlot(slot);
        }
    }

    private void addViewerSlots(int rows) {
        int yOffset = (rows - 4) * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(viewer.getInventory(), col + row * 9 + 9, 8 + col * 18, 103 + row * 18 + yOffset));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(viewer.getInventory(), col, 8 + col * 18, 161 + yOffset));
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (!canEdit) {
            broadcastFullState(); // клиент мог показать "перенос" предмета: возвращаем ему настоящее состояние
            return;
        }
        super.clicked(slotId, button, clickType, player);
        target.getInventory().setChanged();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!canEdit) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < viewSlots) {
            if (!moveItemStackTo(stack, viewSlots, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, viewSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        InventoryViewService.release(this);
    }
}
