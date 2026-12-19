// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ShadowStudio.adminpanel.AdminPanelMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Рисует рамки вокруг найденных руд сквозь стены. */
@Mod.EventBusSubscriber(modid = AdminPanelMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class OreEspRenderer {
    private OreEspRenderer() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!OreEspClient.enabled() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        List<OreEspClient.Target> targets = OreEspClient.targets();
        if (targets.isEmpty()) return;

        PoseStack pose = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(XrayRenderTypes.LINES_NO_DEPTH);

        for (OreEspClient.Target t : targets) {
            double x = t.pos().getX() - cam.x;
            double y = t.pos().getY() - cam.y;
            double z = t.pos().getZ() - cam.z;
            LevelRenderer.renderLineBox(pose, lines, x, y, z, x + 1.0D, y + 1.0D, z + 1.0D, t.r(), t.g(), t.b(), 0.9F);
        }
        buffers.endBatch(XrayRenderTypes.LINES_NO_DEPTH);
    }
}
