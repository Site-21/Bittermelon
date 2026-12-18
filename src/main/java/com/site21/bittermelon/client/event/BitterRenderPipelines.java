package com.site21.bittermelon.client.event;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.site21.bittermelon.Bittermelon;
import net.minecraft.client.renderer.RenderPipelines;

import static com.mojang.blaze3d.platform.CompareOp.ALWAYS_PASS;
import static com.mojang.blaze3d.platform.CompareOp.GREATER_THAN;

public class BitterRenderPipelines {
    public static final RenderPipeline CHOCOLATE_PIPELINE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Bittermelon.identifier("pipeline/chocolate_entity"))
            .withFragmentShader(Bittermelon.identifier("core/chocolate_entity"))
            .withShaderDefine("ALPHA_CUTOUT", 0.1f)
            .withSampler("Sampler1")
            .withCull(false)
            .build();

    public static final RenderPipeline CONE_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Bittermelon.identifier("pipeline/cone"))
            .withVertexShader(Bittermelon.identifier("core/flashlight_cone"))
            .withFragmentShader(Bittermelon.identifier("core/flashlight_cone"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withSampler("DepthSampler")
            .build();

    public static final RenderPipeline.Snippet CABLE_SNIPPET = RenderPipeline.builder(RenderPipelines.BLOCK_SNIPPET)
            .withShaderDefine("ALPHA_CUTOUT", 0.01f)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withSampler("Sampler0")
            .withSampler("Sampler2")
            .buildSnippet();

    public static final RenderPipeline CABLE_XRAY = RenderPipeline.builder(CABLE_SNIPPET)
            .withLocation(Bittermelon.identifier("pipeline/cable_xray"))
            .withDepthStencilState(new DepthStencilState(GREATER_THAN, false, 1.0f, -10.0f))
            .build();

    public static final RenderPipeline CABLE_PLACEMENT = RenderPipeline.builder(CABLE_SNIPPET)
            .withLocation(Bittermelon.identifier("pipeline/cable_placement"))
            .withDepthStencilState(new DepthStencilState(ALWAYS_PASS, false, 1.0f, -10.0f))
            .build();
}
