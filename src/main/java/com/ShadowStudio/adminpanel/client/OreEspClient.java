// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

/**
 * Подсветка руд сквозь стены (чисто клиентская функция для администрации).
 * Режимы: 0 - выкл, 1 - все руды, 2 - только ценные (алмаз, изумруд, золото, древние обломки).
 * Читает только те блоки, которые сервер и так прислал клиенту в загруженных чанках, и ничего не отправляет на сервер.
 * Поиск идёт раз в секунду по секциям чанков в радиусе RADIUS блоков вокруг игрока.
 */
public final class OreEspClient {
    public record Target(BlockPos pos, float r, float g, float b) {}

    static final int RADIUS = 24;
    private static final int MAX_TARGETS = 3000;

    private static final float[] DIAMOND = {0.2F, 1.0F, 1.0F};
    private static final float[] EMERALD = {0.1F, 1.0F, 0.3F};
    private static final float[] GOLD = {1.0F, 0.85F, 0.1F};
    private static final float[] DEBRIS = {0.75F, 0.4F, 0.15F};
    private static final float[] REDSTONE = {1.0F, 0.1F, 0.1F};
    private static final float[] LAPIS = {0.25F, 0.35F, 1.0F};
    private static final float[] IRON = {0.9F, 0.75F, 0.65F};
    private static final float[] COPPER = {0.95F, 0.5F, 0.2F};
    private static final float[] COAL = {0.45F, 0.45F, 0.45F};
    private static final float[] QUARTZ = {1.0F, 1.0F, 1.0F};
    private static final float[] OTHER = {0.85F, 0.3F, 1.0F};

    private static int mode = 0;
    private static List<Target> targets = List.of();
    private static int ticks = 0;

    private OreEspClient() {}

    public static int mode() {
        return mode;
    }

    public static boolean enabled() {
        return mode != 0;
    }

    public static List<Target> targets() {
        return targets;
    }

    /** Выкл -> все руды -> только ценные -> выкл. */
    public static void cycleMode() {
        mode = (mode + 1) % 3;
        ticks = 20; // пересканировать на ближайшем тике
        if (mode == 0) targets = List.of();
    }

    public static void reset() {
        mode = 0;
        targets = List.of();
    }

    /** Вызывается каждый клиентский тик. */
    public static void tick(Minecraft mc) {
        if (mode == 0) return;
        if (mc.level == null || mc.player == null) {
            targets = List.of();
            return;
        }
        if (++ticks < 20) return;
        ticks = 0;
        targets = scan(mc);

    }

    private static float[] color(BlockState state) {
        if (!state.is(Tags.Blocks.ORES)) return null;
        if (state.is(Tags.Blocks.ORES_DIAMOND)) return DIAMOND;
        if (state.is(Tags.Blocks.ORES_EMERALD)) return EMERALD;
        if (state.is(Tags.Blocks.ORES_GOLD)) return GOLD;
        if (state.is(Tags.Blocks.ORES_NETHERITE_SCRAP)) return DEBRIS;
        if (mode == 2) return null; // в режиме "ценные" остальное не показываем
        if (state.is(Tags.Blocks.ORES_REDSTONE)) return REDSTONE;
        if (state.is(Tags.Blocks.ORES_LAPIS)) return LAPIS;
        if (state.is(Tags.Blocks.ORES_IRON)) return IRON;
        if (state.is(Tags.Blocks.ORES_COPPER)) return COPPER;
        if (state.is(Tags.Blocks.ORES_COAL)) return COAL;
        if (state.is(Tags.Blocks.ORES_QUARTZ)) return QUARTZ;
        return OTHER; // руды из модов
    }

    private static boolean wanted(BlockState state) {
        return color(state) != null;
    }

    private static List<Target> scan(Minecraft mc) {
        ClientLevel level = mc.level;
        BlockPos center = mc.player.blockPosition();
        List<Target> out = new ArrayList<>();

        int minChunkX = (center.getX() - RADIUS) >> 4;
        int maxChunkX = (center.getX() + RADIUS) >> 4;
        int minChunkZ = (center.getZ() - RADIUS) >> 4;
        int maxChunkZ = (center.getZ() + RADIUS) >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    // maybeHas быстро проверяет палитру секции: без руд секцию целиком пропускаем
                    if (section.hasOnlyAir() || !section.maybeHas(OreEspClient::wanted)) continue;
                    int baseY = (level.getMinSection() + i) << 4;
                    if (baseY + 15 < center.getY() - RADIUS || baseY > center.getY() + RADIUS) continue;
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                float[] rgb = color(section.getBlockState(x, y, z));
                                if (rgb == null) continue;
                                int wx = (cx << 4) + x;
                                int wy = baseY + y;
                                int wz = (cz << 4) + z;
                                if (Math.abs(wx - center.getX()) > RADIUS || Math.abs(wy - center.getY()) > RADIUS
                                        || Math.abs(wz - center.getZ()) > RADIUS) continue;
                                out.add(new Target(new BlockPos(wx, wy, wz), rgb[0], rgb[1], rgb[2]));
                                if (out.size() >= MAX_TARGETS) return out;
                            }
                        }
                    }
                }
            }
        }
        return out;
    }
}
