package com.site21.bittermelon.common.content.entities.maggot.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.content.entities.maggot.Maggot;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class MaggotRenderer extends EntityRenderer<Maggot, MaggotRenderState> {
    private static final Identifier[] FRAMES = {
            Bittermelon.identifier("textures/entity/maggot/maggot_0.png"),
            Bittermelon.identifier("textures/entity/maggot/maggot_1.png"),
            Bittermelon.identifier("textures/entity/maggot/maggot_2.png"),
    };
    private static final int FRAME_TIME = 10;

    public MaggotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public MaggotRenderState createRenderState() {
        return new MaggotRenderState();
    }


    @Override
    public void extractRenderState(Maggot entity, MaggotRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.roll = Mth.lerp(partialTicks, entity.oRoll, entity.roll);
        state.size = entity.size;
        state.animationOffset = entity.animationOffset;

        if (entity.deathTime > 0) {
            float deathTime = entity.deathTime + partialTicks;
            float t = deathTime > 0 ? deathTime / Maggot.DEATH_DURATION : 0.0f;
            state.stretchX = Mth.lerp(t, 1.0f, 2.0f);
            state.stretchY = Mth.lerp(t, 1.0f, 0.1f);
            state.frame = 1;
            return;
        }

        if (entity.expireTime > 0) {
            float expireTime = entity.expireTime + partialTicks;
            float expireProgress = expireTime / Maggot.EXPIRE_DURATION;
            state.scale = Mth.lerp(expireProgress, 1.0f, 0.8f);
            state.color = ARGB.linearLerp(expireProgress, 0xFFFFFFFF, 0xFF2C0909);

            float decayTime = (float) Maggot.EXPIRE_DURATION / 3;
            float decayThreshold = Maggot.EXPIRE_DURATION - decayTime;
            if (expireTime > decayThreshold) {
                float alpha = Mth.lerp((expireTime - decayThreshold) / decayTime, 1.0f, 0.0f);
                state.color = ARGB.multiplyAlpha(state.color, alpha);
            }

            int expireAge = entity.tickCount - entity.expireTime;
            int lastFrame = (expireAge + state.animationOffset) / FRAME_TIME % FRAMES.length;
            int target = lastFrame == 1 ? 0 : FRAMES.length - 1 - lastFrame;
            float t = Math.min(1.0f, expireProgress * 2);
            state.frame = Mth.lerpDiscrete(t, lastFrame, target);
            return;
        }

        state.frame = (int) ((state.ageInTicks + state.animationOffset) / FRAME_TIME % FRAMES.length);
    }

    @Override
    public void submit(MaggotRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);

        poseStack.pushPose();
        poseStack.translate(0, 0.08f, 0);
        poseStack.scale(state.scale, state.scale, state.scale);

        Quaternionf orientation = new Quaternionf().set(camera.orientation);
        if (state.roll != 0.0f) {
            orientation.rotateZ(state.roll);
        }

        collector.submitCustomGeometry(
                poseStack, RenderTypes.entityTranslucent(FRAMES[state.frame]), (pose, buffer) ->
                        renderRotatedQuad(buffer, pose, orientation, state.lightCoords, state.size, state.stretchX,
                                state.stretchY, state.color)
        );

        poseStack.popPose();
    }

    private void renderRotatedQuad(VertexConsumer buffer, PoseStack.Pose pose, Quaternionf orientation,
                                   int packedLight, float quadSize, float stretchX, float stretchY, int color) {
        Vector3f normal = pose.transformNormal(0, 0, -1, new Vector3f());
        renderVertex(buffer, pose, orientation, 1.0f, -1.0f, stretchX, stretchY, quadSize, 1, 1, packedLight, color, normal);
        renderVertex(buffer, pose, orientation, 1.0f, 1.0f, stretchX, stretchY, quadSize, 1, 0, packedLight, color, normal);
        renderVertex(buffer, pose, orientation, -1.0f, 1.0f, stretchX, stretchY, quadSize, 0, 0, packedLight, color, normal);
        renderVertex(buffer, pose, orientation, -1.0f, -1.0f, stretchX, stretchY, quadSize, 0, 1, packedLight, color, normal);
    }

    private void renderVertex(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Quaternionf orientation,
            float xOffset,
            float yOffset,
            float stretchX,
            float stretchY,
            float quadSize,
            float u,
            float v,
            int packedLight,
            int color,
            Vector3f normal
    ) {
        Vector3f scratch = new Vector3f(xOffset * stretchX, yOffset * stretchY, 0.0f).rotate(orientation).mul(quadSize);
        buffer.addVertex(pose, scratch.x(), scratch.y(), scratch.z())
                .setUv(u, v)
                .setColor(color)
                .setLight(packedLight)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(pose, normal);
    }
}
