package com.site21.bittermelon.common.content.entities.goldfish.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.content.entities.goldfish.Goldfish;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import static com.site21.bittermelon.client.event.LayerDefinitions.GOLDFISH_LAYER;

public class GoldfishRenderer extends MobRenderer<Goldfish, LivingEntityRenderState, GoldfishModel> {
    private static final Identifier TEXTURE = Bittermelon.identifier("textures/entity/goldfish.png");

    public GoldfishRenderer(EntityRendererProvider.Context context) {
        super(context, new GoldfishModel(context.bakeLayer(GOLDFISH_LAYER)), 0.15f);
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    protected void setupRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        super.setupRotations(state, poseStack, bodyRot, entityScale);
        float bodyZRot = 4.3F * Mth.sin(0.6F * state.ageInTicks);
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyZRot));
        if (!state.isInWater) {
            poseStack.translate(0.2F, 0.1F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
    }
}
