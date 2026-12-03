package com.site21.bittermelon.common.content.entities.chocolate.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.site21.bittermelon.client.event.BitterRenderTypes;
import com.site21.bittermelon.common.content.entities.chocolate.ChocolateMob;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.*;

public class ChocolateMobRenderer extends EntityRenderer<ChocolateMob, ChocolateMobState> {
    private final EmptyCollector emptyCollector = new EmptyCollector();
    private final Map<Model<?>, ChocolateModel> models = new IdentityHashMap<>();

    public ChocolateMobRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ChocolateMobState createRenderState() {
        return new ChocolateMobState();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public void extractRenderState(ChocolateMob entity, ChocolateMobState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.original = null;
        state.originalRenderer = null;

        LivingEntity original = entity.getOriginal();
        if (original == null || !(entityRenderDispatcher.getRenderer(original) instanceof LivingEntityRenderer renderer)) return;
        state.original = (LivingEntityRenderState) renderer.createRenderState(original, partialTicks);
        state.originalRenderer = renderer;
        state.flipped = original instanceof AbstractFish || original instanceof Squid;
        state.original.ageInTicks = 0;

        state.yRot = entity.getYRot(partialTicks);
        state.hurtTime = entity.getHurtTime(partialTicks);
        state.hurtDirection = entity.getHurtDirection();
        state.damageTime = entity.getDamage(partialTicks);
        state.id = entity.getId();
        state.eatStage = entity.getEatStage();
        state.maxStage = original.getMaxHealth();
    }

    @Override
    public void submit(ChocolateMobState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        LivingEntityRenderState original = state.original;
        LivingEntityRenderer<?, LivingEntityRenderState, ?> renderer = state.originalRenderer;
        if (original == null || renderer == null) return;

        poseStack.pushPose();
        poseStack.scale(original.scale, original.scale, original.scale);
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        poseStack.translate(0.0f, -1.501f, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot));

        // These are some arbitrary ass values ngl
        if (state.flipped) {
            poseStack.translate(1.2f, 1.2f, 0.0f);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0f));
        }

        float hurt = state.hurtTime;
        if (hurt > 0.0f) {
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurt) * hurt * state.damageTime / 10.0f * state.hurtDirection));
        }

        // Some entities mutate the renderer's model when submitting (e.g. fishes)
        // Kinda hacky but ensures we use the correct model for that specific entity
        renderer.submit(
                original,
                poseStack,
                emptyCollector,
                camera
        );

        ChocolateModel model = models.computeIfAbsent(renderer.getModel(), _ -> new ChocolateModel(renderer.getModel()));

        collector.submitModel(
                model,
                state,
                poseStack,
                BitterRenderTypes.chocolate(renderer.getTextureLocation(original)),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                0,
                null
        );

        poseStack.popPose();
    }

    private static class ChocolateModel extends Model<ChocolateMobState> {
        private final List<ModelPart> leaves = new ArrayList<>();
        private final List<ModelPart> parents = new ArrayList<>();

        ChocolateModel(Model<?> source) {
            super(copy(source.root()), source.renderType());
            for (ModelPart part : allParts().reversed()) {
                if (part.cubes.isEmpty()) continue;

                if (part.children.isEmpty()) {
                    leaves.add(part);
                } else {
                    parents.add(part);
                }
            }
        }

        private static ModelPart copy(ModelPart source) {
            Map<String, ModelPart> children = new LinkedHashMap<>();
            source.children.forEach((name, child) -> children.put(name, copy(child)));
            ModelPart copyPart = new ModelPart(source.cubes, children);
            copyPart.setInitialPose(source.getInitialPose());
            copyPart.resetPose();
            return copyPart;
        }

        @Override
        public void setupAnim(ChocolateMobState state) {
            for (ModelPart part : allParts()) {
                part.visible = true;
            }
            List<ModelPart> order = new ArrayList<>(leaves);
            Util.shuffle(order, RandomSource.create(state.id));
            order.addAll(parents);
            int stage = Mth.floor((order.size() / state.maxStage) * state.eatStage);
            int hidden = Math.min(stage, order.size() - 1);
            for (int i = 0; i < hidden; i++) {
                order.get(i).visible = false;
            }
        }
    }

    private static class EmptyCollector implements SubmitNodeCollector {
        @Override
        public OrderedSubmitNodeCollector order(int i) {
            return this;
        }

        @Override
        public void submitShadow(PoseStack poseStack, float v, List<EntityRenderState.ShadowPiece> list) {

        }

        @Override
        public void submitNameTag(PoseStack poseStack, @Nullable Vec3 vec3, int i, Component component, boolean b, int i1, double v, CameraRenderState cameraRenderState) {

        }

        @Override
        public void submitText(PoseStack poseStack, float v, float v1, FormattedCharSequence formattedCharSequence, boolean b, Font.DisplayMode displayMode, int i, int i1, int i2, int i3) {

        }

        @Override
        public void submitFlame(PoseStack poseStack, EntityRenderState entityRenderState, Quaternionf quaternionf) {

        }

        @Override
        public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leashState) {

        }

        @Override
        public <S> void submitModel(Model<? super S> model, S s, PoseStack poseStack, RenderType renderType, int i, int i1, int i2, @Nullable TextureAtlasSprite textureAtlasSprite, int i3, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {

        }

        @Override
        public void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int i, int i1, @Nullable TextureAtlasSprite textureAtlasSprite, boolean b, boolean b1, int i2, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay, int i3) {

        }

        @Override
        public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState movingBlockRenderState) {

        }

        @Override
        public void submitBlockModel(PoseStack poseStack, RenderType renderType, List<BlockStateModelPart> list, int[] ints, int i, int i1, int i2) {

        }

        @Override
        public void submitBreakingBlockModel(PoseStack poseStack, BlockStateModel blockStateModel, long l, int i) {

        }

        @Override
        public void submitItem(PoseStack poseStack, ItemDisplayContext itemDisplayContext, int i, int i1, int i2, int[] ints, List<BakedQuad> list, ItemStackRenderState.FoilType foilType) {

        }

        @Override
        public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, CustomGeometryRenderer customGeometryRenderer) {

        }

        @Override
        public void submitParticleGroup(ParticleGroupRenderer particleGroupRenderer) {

        }
    }
}
