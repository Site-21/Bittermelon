package com.site21.bittermelon.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.site21.bittermelon.client.event.BitterRenderTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

public class FlashlightRenderer{
    private static final int UBO_SIZE;
    private static final int MAX_LIGHTS = 8;
    public static final FlashlightRenderer INSTANCE;
    private final MappableRingBuffer ubo = new MappableRingBuffer(() -> "Flashlight UBO", 130, UBO_SIZE);
    private @Nullable GpuBufferSlice slice;

    public void updateUBO(List<LivingEntityRenderState> states, Camera camera) {
        ubo.rotate();
        Vec3 cam = camera.position();
        Matrix4f view = camera.getViewRotationMatrix(new Matrix4f());
        int count = Math.min(states.size(), MAX_LIGHTS);
        try (GpuBuffer.MappedView mapped = RenderSystem.getDevice().createCommandEncoder().mapBuffer(ubo.currentBuffer(), false, true)) {
            Std140Builder builder = Std140Builder.intoBuffer(mapped.data());
            for (int i = 0; i < MAX_LIGHTS; i++) {
                if (i < count) {
                    LivingEntityRenderState state = states.get(i);
                    Vector3f pos = view.transformPosition(
                            new Vector3f((float) (state.x - cam.x), (float) (state.y + state.eyeHeight - cam.y), (float) (state.z - cam.z)));
                    builder.putVec4(pos.x(), pos.y(), pos.z(), 1.5f);
                } else {
                    builder.putVec4(0, 0, 0, 0);
                }
            }
            for (int i = 0; i < MAX_LIGHTS; i++) {
                if (i < count) {
                    LivingEntityRenderState state = states.get(i);
                    Vec3 dir = Vec3.directionFromRotation(state.xRot, state.bodyRot + state.yRot);
                    Vector3f viewDir = view.transformDirection(new Vector3f((float) dir.x, (float) dir.y, (float) dir.z)).mul(-1f);
                    builder.putVec4(viewDir.x(), viewDir.y(), viewDir.z(), 0);
                } else {
                    builder.putVec4(0, 0, 0, 0);
                }
            }
            builder.putInt(count);
        }
        slice = ubo.currentBuffer().slice(0, UBO_SIZE);
    }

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

    public @Nullable GpuBufferSlice slice() {
        return slice;
    }

    static {
        Std140SizeCalculator calculator = new Std140SizeCalculator();
        for (int i = 0; i < 16; i++) {
            calculator.putVec4();
        }
        calculator.putInt();
        UBO_SIZE = calculator.get();
        INSTANCE = new FlashlightRenderer();
    }
}
