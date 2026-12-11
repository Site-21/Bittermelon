package com.site21.bittermelon.client.event;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;

public class MainDepthTexture extends AbstractTexture {
    // TODO: This should probably copy instead
    @Override
    public GpuTextureView getTextureView() {
        return Minecraft.getInstance().getMainRenderTarget().getDepthTextureView();
    }
}
