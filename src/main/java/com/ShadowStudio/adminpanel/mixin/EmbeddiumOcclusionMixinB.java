// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.mixin;

import com.ShadowStudio.adminpanel.client.XrayCulling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Embeddium/Sodium строят чанки сами и не вызывают Block.shouldRenderFace, поэтому у них свой кэш видимости граней.
 * Вариант: Sodium 0.4 и старее (запасной вариант).
 * @Pseudo + require = 0: если такого класса или метода в вашей версии нет, миксин молча пропускается.
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.occlusion.BlockOcclusionCache", remap = false)
public abstract class EmbeddiumOcclusionMixinB {
    @Inject(method = "shouldDrawSide", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void adminpanel$shouldDrawSide(BlockState selfState, BlockGetter view, BlockPos pos, Direction facing,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (XrayCulling.isActive()) {
            cir.setReturnValue(XrayCulling.visible(selfState));
        }
    }
}
