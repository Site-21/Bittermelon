package com.site21.bittermelon.common.systems.cable.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.site21.bittermelon.client.event.BitterRenderTypes;
import com.site21.bittermelon.client.event.ClientSetup;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableSection;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import com.site21.bittermelon.init.neoforge.BitterDataComponents;
import com.site21.bittermelon.init.neoforge.BitterItems;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.IRenderableSection;

import java.util.ArrayList;
import java.util.List;

import static com.site21.bittermelon.common.systems.cable.client.CableRenderer.*;

public class CableXrayRenderer {
    public static final Long2ObjectOpenHashMap<List<CableRenderer.RenderCable>> CACHED_SECTIONS = new Long2ObjectOpenHashMap<>();

    public static void extractCableRenderState(LevelRenderState renderState, LevelRenderer levelRenderer,
                                               Frustum frustum, Level level) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        ItemStack held = player.getMainHandItem();
        if (!held.has(BitterDataComponents.CABLE_INFO) && !held.is(BitterItems.WIRE_CUTTERS.get())) return;

        CableModels models = Minecraft.getInstance().getModelManager().getStandaloneModel(ClientSetup.CABLE_KEY);
        if (models == null) return;

        XrayRenderState xrayState = new XrayRenderState();
        for (IRenderableSection section : levelRenderer.getRenderableSections()) {
            BlockPos origin = section.getRenderOrigin();
            long originKey = origin.asLong();

            if (CACHED_SECTIONS.containsKey(originKey)) {
                xrayState.cables.addAll(CACHED_SECTIONS.get(originKey));
                continue;
            }

            ChunkAccess chunk = level.getChunk(origin);

            CableChunk cableChunk = chunk.getExistingDataOrNull(BitterAttachmentTypes.CABLES.get());
            if (cableChunk == null) {
                CACHED_SECTIONS.put(originKey, List.of());
                continue;
            }

            CableSection cableSection = cableChunk.getSection(origin.getY() >> 4);
            if (cableSection == null) {
                CACHED_SECTIONS.put(originKey, List.of());
                continue;
            }

            List<RenderCable> cables = new ArrayList<>();
            collectCables(cableSection, origin, models, (_) -> true, cables);
            xrayState.cables.addAll(cables);
            CACHED_SECTIONS.put(originKey, cables);
        }

        xrayState.cables.removeIf(cable -> !frustum.isVisible(new AABB(cable.pos())));
        renderState.setRenderData(ClientSetup.CABLE_XRAY, xrayState);
    }

    public static void renderCableXray(LevelRenderState levelState, SubmitNodeCollector collector, PoseStack poseStack) {
        XrayRenderState state = levelState.getRenderData(ClientSetup.CABLE_XRAY);
        if (state == null) return;
        Vec3 cameraPos = levelState.cameraRenderState.pos;
        QuadInstance instance = new QuadInstance();
        instance.setColor(0x77FFFFFF);

        collector.submitCustomGeometry(poseStack, BitterRenderTypes.CABLE_XRAY, (pose, buffer) -> {
            for (RenderCable cable : state.cables) {
                BlockPos pos = cable.pos();
                pose.translate((float) (pos.getX() - cameraPos.x), (float) (pos.getY() - cameraPos.y), (float) (pos.getZ() - cameraPos.z));
                for (QuadCollection part : cable.parts()) {
                    for (BakedQuad quad : part.getAll()) {
                        buffer.putBakedQuad(pose, quad, instance);
                    }
                }

                pose.set(poseStack.last());
            }
        });
    }
}
