// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Joe-Shadow-Official (ShadowStudio)
// Full license text: see LICENSE
package com.ShadowStudio.adminpanel.mixin;

import com.ShadowStudio.adminpanel.client.FullbrightState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Пока включена яркость, отключаем сглаженное освещение (иначе углы блоков остаются затемнёнными). Только клиент. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "useAmbientOcclusion()Z", at = @At("HEAD"), cancellable = true)
    private static void adminpanel$useAmbientOcclusion(CallbackInfoReturnable<Boolean> cir) {
        if (FullbrightState.active()) {
            cir.setReturnValue(false);
        }
    }
}
