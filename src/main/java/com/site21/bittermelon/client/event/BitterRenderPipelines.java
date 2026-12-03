package com.site21.bittermelon.client.event;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.site21.bittermelon.Bittermelon;
import net.minecraft.client.renderer.RenderPipelines;

public class BitterRenderPipelines {
    public static final RenderPipeline CHOCOLATE_PIPELINE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Bittermelon.identifier("pipeline/chocolate_entity"))
            .withFragmentShader(Bittermelon.identifier("core/chocolate_entity"))
            .withShaderDefine("ALPHA_CUTOUT", 0.1f)
            .withSampler("Sampler1")
            .withCull(false)
            .build();
}
