package com.site21.bittermelon.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;

public class BeamRenderer {
    public static void renderBeam(PoseStack poseStack, SubmitNodeCollector collector, double x, double y, double z,
                                  float xRot, float yRot, float length, float startRadius, float endRadius,
                                  int minAlpha, int maxAlpha) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(xRot));

        int segments = 48;
        float slope = (endRadius - startRadius) / length;
        float s = 1f / Mth.sqrt(1f + slope * slope);
        float nz = -slope * s;

        collector.submitCustomGeometry(
                poseStack,
                BitterRenderTypes.CONE,
                (pose, consumer) -> {
                    for (int i = 0; i < segments; i++) {
                        float angle = i * 2.0f * Mth.PI / segments;
                        float nextAngle = (i + 1) * 2.0f * Mth.PI / segments;

                        float cos0 = Mth.cos(angle);
                        float sin0 = Mth.sin(angle);
                        float cos1 = Mth.cos(nextAngle);
                        float sin1 = Mth.sin(nextAngle);

                        addVertex(
                                consumer, pose,
                                cos0 * startRadius, sin0 * startRadius, 0f,
                                cos0 * s, sin0 * s, nz,
                                maxAlpha
                        );
                        addVertex(
                                consumer, pose,
                                cos0 * endRadius, sin0 * endRadius, length,
                                cos0 * s, sin0 * s, nz,
                                minAlpha
                        );
                        addVertex(
                                consumer, pose,
                                cos1 * endRadius, sin1 * endRadius, length,
                                cos1 * s, sin1 * s, nz,
                                minAlpha
                        );
                        addVertex(
                                consumer, pose,
                                cos1 * startRadius, sin1 * startRadius, 0f,
                                cos1 * s, sin1 * s, nz,
                                maxAlpha
                        );
                    }
                }
        );

        poseStack.popPose();
    }

    private static void addVertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float nx,
                                  float ny, float nz, int a) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 245, 210, a)
                .setNormal(pose, nx, ny, nz);
    }
}
