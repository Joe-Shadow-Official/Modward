// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.ShadowStudio.adminpanel.AdminPanelConfig;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * "Просвет" (X-Ray): пока включён, у блоков из списка рисуются ВСЕ грани, а у остальных блоков ни одной.
 * В результате обычные блоки пропадают, а руды (и всё, что вы добавили в список) остаются видны.
 * Решение о гранях принимают миксины в пакете mixin: для ванильной отрисовки чанков (Block.shouldRenderFace)
 * и для Embeddium/Sodium (BlockOcclusionCache). Чисто клиентская функция, на сервер ничего не отправляется.
 * Идея метода (подмена решения "рисовать ли грань" + перерисовка чанков) известна по мод X-Ray от ate47 (The Unlicense);
 * код написан заново.
 */
public final class XrayCulling {
    private static volatile boolean active = false;
    private static volatile Set<Block> visible = Set.of();

    private XrayCulling() {}

    public static boolean isActive() {
        return active;
    }

    /** Вызывается миксинами для каждой грани: рисовать ли её у этого блока. */
    public static boolean visible(BlockState state) {
        return visible.contains(state.getBlock());
    }

    /** Включить или выключить просвет. Возвращает false, если включить не удалось (пустой список блоков). */
    public static boolean toggle() {
        if (active) {
            active = false;
            reloadWorld();
            return true;
        }
        Set<Block> blocks = buildVisibleSet();
        if (blocks.isEmpty()) {
            AdminPanelMod.LOGGER.warn("X-Ray: visibleBlocks list resolved to nothing, not enabling");
            return false;
        }
        visible = blocks;
        active = true;
        reloadWorld();
        return true;
    }

    /** Выключить без перерисовки (при выходе с сервера мир всё равно выгружается). */
    public static void reset() {
        active = false;
    }

    private static void reloadWorld() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.levelRenderer != null && mc.level != null) {
            mc.levelRenderer.allChanged(); // перестроить все чанки (и в ванильном рендере, и в Embeddium)
        }
    }

    /** Разбирает список из конфига: "namespace:block" или "#namespace:tag". */
    private static Set<Block> buildVisibleSet() {
        Set<Block> blocks = new HashSet<>();
        List<TagKey<Block>> tags = new ArrayList<>();
        for (String raw : AdminPanelConfig.XRAY_BLOCKS.get()) {
            String entry = raw.trim();
            if (entry.isEmpty()) continue;
            boolean isTag = entry.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(isTag ? entry.substring(1) : entry);
            if (id == null) {
                AdminPanelMod.LOGGER.warn("X-Ray: bad entry in visibleBlocks: {}", raw);
                continue;
            }
            if (isTag) {
                tags.add(TagKey.create(Registries.BLOCK, id));
            } else if (BuiltInRegistries.BLOCK.containsKey(id)) {
                blocks.add(BuiltInRegistries.BLOCK.get(id));
            } else {
                AdminPanelMod.LOGGER.warn("X-Ray: unknown block in visibleBlocks: {}", raw);
            }
        }
        if (!tags.isEmpty()) {
            for (Block block : BuiltInRegistries.BLOCK) {
                BlockState state = block.defaultBlockState();
                for (TagKey<Block> tag : tags) {
                    if (state.is(tag)) {
                        blocks.add(block);
                        break;
                    }
                }
            }
        }
        return blocks;
    }
}
