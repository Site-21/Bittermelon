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
        state.deathTime = entity.deathTime;
    }

    @Override
    public void submit(MaggotRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);

        poseStack.pushPose();
        if (state.deathTime > 0) {
            poseStack.scale(
                    Mth.lerp((float) state.deathTime / Maggot.DEATH_DURATION, 1.0f, 0.5f),
                    Mth.lerp((float) state.deathTime / Maggot.DEATH_DURATION, 1.0f, 0.0f),
                    Mth.lerp((float) state.deathTime / Maggot.DEATH_DURATION, 0.0f, 2.5f)
            );
        }
        poseStack.translate(0, 0.08f, 0);

        Quaternionf orientation = new Quaternionf().set(camera.orientation);
        if (state.roll != 0.0f) {
            orientation.rotateZ(state.roll);
        }

        int frame = state.deathTime > 0 ? 1 : (int) (state.ageInTicks + state.animationOffset) / FRAME_TIME % FRAMES.length;
        collector.submitCustomGeometry(
                poseStack, RenderTypes.entityCutout(FRAMES[frame]), (pose, buffer) ->
                        renderRotatedQuad(buffer, pose, orientation, state.lightCoords, state.size)
        );

        poseStack.popPose();
    }

    private void renderRotatedQuad(VertexConsumer buffer, PoseStack.Pose pose, Quaternionf orientation,
                                   int packedLight, float quadSize) {
        Vector3f normal = pose.transformNormal(0, 0, -1, new Vector3f());
        renderVertex(buffer, pose, orientation, 1.0f, -1.0f, quadSize, 1, 1, packedLight, normal);
        renderVertex(buffer, pose, orientation, 1.0f, 1.0f, quadSize, 1, 0, packedLight, normal);
        renderVertex(buffer, pose, orientation, -1.0f, 1.0f, quadSize, 0, 0, packedLight, normal);
        renderVertex(buffer, pose, orientation, -1.0f, -1.0f, quadSize, 0, 1, packedLight, normal);
    }

    private void renderVertex(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Quaternionf orientation,
            float xOffset,
            float yOffset,
            float quadSize,
            float u,
            float v,
            int packedLight,
            Vector3f normal
    ) {
        Vector3f scratch = new Vector3f(xOffset, yOffset, 0.0f).rotate(orientation).mul(quadSize);
        buffer.addVertex(pose, scratch.x(), scratch.y(), scratch.z())
                .setUv(u, v)
                .setColor(255, 255, 255, 255)
                .setLight(packedLight)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(pose, normal);
    }
}
