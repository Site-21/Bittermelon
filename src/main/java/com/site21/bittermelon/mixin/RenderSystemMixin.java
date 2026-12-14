package com.site21.bittermelon.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.site21.bittermelon.client.render.FlashlightRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
public class RenderSystemMixin {

    @Inject(method = "bindDefaultUniforms", at = @At("TAIL"))
    private static void bittermelon$bindFlashlightUniform(RenderPass renderPass, CallbackInfo ci) {
        GpuBufferSlice flashlightSlice = FlashlightRenderer.INSTANCE.slice();
        if (flashlightSlice != null) {
            renderPass.setUniform("Flashlights", flashlightSlice);
        }
    }
}
