package com.site21.bittermelon.common.content.entities.scp1507.client;

import com.site21.bittermelon.common.content.entities.scp1507.SCP1507;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import org.jetbrains.annotations.NotNull;

import static com.site21.bittermelon.common.content.entities.scp1507.SCP1507.FADE_DURATION;

public class SCP1507Model extends EntityModel<SCP1507RenderState> {
    ModelPart leftLeg;
    ModelPart rightLeg;

    public SCP1507Model(@NotNull ModelPart root) {
        super(root);
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition root = meshdefinition.getRoot();

        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 25).addBox(1.5F, -7.0F, -1.0F, 0.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-0.5F, 24.0F, 1.75F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(2, 25).addBox(2.5F, -7.0F, -1.0F, 0.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.5F, 24.0F, 1.75F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -11.0F, -2.25F, 5.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(0, 10).addBox(-1.5F, -17.5F, -6.5F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 17).addBox(2.5F, -10.0F, -1.25F, 1.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(12, 17).addBox(-3.5F, -10.0F, -1.25F, 1.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(22, 8).addBox(0.5F, -7.5F, 0.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(14, 10).addBox(-1.5F, -10.0F, 3.75F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(4, 25).addBox(-1.5F, -7.5F, 0.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));
        body.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(24, 22).addBox(-1.5F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -13.5F, -7.75F, -0.6545F, 0.0F, 0.0F));
        body.addOrReplaceChild("upper_neck", CubeListBuilder.create().texOffs(22, 0).addBox(-0.5F, -8.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -6.85F, -5.35F, -0.1745F, 0.0F, 0.0F));body.addOrReplaceChild("Base Neck_r1", CubeListBuilder.create().texOffs(24, 17).addBox(-0.5F, -1.9725F, 1.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -8.85F, -5.0F, -0.1745F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(@NotNull SCP1507RenderState renderState) {
        super.setupAnim(renderState);
        root.visible = renderState.deathTime == 0;
        leftLeg.visible = renderState.leftLegAttached;
        rightLeg.visible = renderState.rightLegAttached;

        if (renderState.pose == Pose.SLEEPING) {
            if (renderState.onGround) {
                float time = renderState.ageInTicks + renderState.animationOffset;
                float maxYRot = 0.2f;
                float wiggleSpeed = 0.6f;
                float halfWidth = 4.5f;
                float scaleSpeed = 0.13f;

                float scale = 0.5f + 0.5f * Mth.sin(time * scaleSpeed);
                root().yRot = maxYRot * scale * Mth.cos(time * wiggleSpeed);
                root().x -= halfWidth * Mth.abs(Mth.sin(root().yRot));
            }
            return;
        }

        if (renderState.onGround) {
            float hopHeight = 8f;
            float hopSpeed = 1.5f;
            float animationPos = renderState.walkAnimationPos;
            float animationSpeed = renderState.walkAnimationSpeed;
            float hopOffset = Math.abs(Mth.sin(animationPos * hopSpeed)) * animationSpeed * hopHeight;

            root().y -= hopOffset;
        }

        float attackTime = renderState.attackTime;
        float totalAttackDuration = 20f;
        float attackPhase = 0.5f;

        if (attackTime > 0) {
            float progress = 1 - (attackTime / totalAttackDuration);

            if (progress < attackPhase) {
                float attackProgress = progress / attackPhase;
                float easedAngle = 1 - (float)Math.pow(1 - attackProgress, 3);
                root().xRot = -easedAngle;
            } else {
                float recoveryProgress = (progress - attackPhase) / (1 - attackPhase);
                float easedAngle = (float)Math.pow(1 - recoveryProgress, 3);
                root().xRot = -easedAngle;
            }
        } else {
            root().xRot = 0;
        }

        if (renderState.awakenTime > 0) {
            float maxYRot = 0.9f;
            float length = 40.0f;
            float turnDuration = 6.0f;

            float t = (renderState.animationOffset + renderState.ageInTicks) % length;
            float half = length / 2.0f;

            float progress = Mth.clamp(t % half / turnDuration, 0.0f, 1.0f);
            float eased = progress < 0.5f
                    ?  2 * progress * progress
                    : (float) (1 - Math.pow(-2 * progress + 2, 2) / 2);

            float dir = t < half ? 1.0f : -1.0f;
            float targetYRot = dir * maxYRot;
            float prevYRot = -dir * maxYRot;
            float turnRot = Mth.lerp(eased, prevYRot, targetYRot);

            float fadeIn = Mth.clamp((SCP1507.AWAKEN_DURATION - renderState.awakenTime) / FADE_DURATION, 0.0f, 1.0f);
            float fadeOut = Mth.clamp(renderState.awakenTime / FADE_DURATION, 0.0f, 1.0f);
            float blend = fadeIn * fadeOut;
            root().yRot = Mth.lerp(blend, 0, turnRot);
        }
    }
}
