package com.site21.bittermelon.common.systems.cable.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.site21.bittermelon.client.event.BitterRenderTypes;
import com.site21.bittermelon.client.event.ClientSetup;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableSection;
import com.site21.bittermelon.common.systems.cable.CableType;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import com.site21.bittermelon.init.neoforge.BitterItems;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.IRenderableSection;

import java.util.ArrayList;
import java.util.List;

import static com.site21.bittermelon.common.systems.cable.client.CableRenderer.build;
import static com.site21.bittermelon.common.systems.cable.client.CableRenderer.getGrid;

public class CableXray {

    public static void extractCableRenderState(LevelRenderState renderState, LevelRenderer levelRenderer,
                                               Frustum frustum, Level level) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || !player.getMainHandItem().is(BitterItems.WIRE.get())) return;

        CableModels models = Minecraft.getInstance().getModelManager().getStandaloneModel(ClientSetup.CABLE_KEY);
        if (models == null) return;

        List<CableRenderer.RenderCable> cables = new ArrayList<>();
        XrayRenderState xrayState = new XrayRenderState();

        for (IRenderableSection section : levelRenderer.getRenderableSections()) {
            ChunkAccess chunk = level.getChunk(section.getRenderOrigin());
            CableChunk cableChunk = chunk.getExistingDataOrNull(BitterAttachmentTypes.CABLES.get());
            if (cableChunk == null) continue;
            CableSection cableSection = cableChunk.getSection(section.getRenderOrigin().getY() >> 4);
            if (cableSection == null) continue;
            BlockPos origin = section.getRenderOrigin();

            Int2IntOpenHashMap grids = new Int2IntOpenHashMap();
            for (var entry : cableSection.getCables().int2IntEntrySet()) {
                int key = entry.getIntKey();
                int content = entry.getIntValue();
                BlockPos cablePos = CableSection.extractPos(key, origin.getX(), origin.getY(), origin.getZ());
                if (!section.getBoundingBox().contains(cablePos.getX(), cablePos.getY(), cablePos.getZ())) continue;
                if (!frustum.isVisible(new AABB(cablePos))) continue;

                int sectionPos = CableSection.extractRawSectionPos(key);
                int face = CableSection.extractRawFace(key);
                int edge = CableSection.extractEdge(key);
                int shape = CableSection.extractShape(content);
                int type = CableSection.extractType(content);
                int style = CableSection.extractStyle(content);
                int grid = getGrid(edge, shape);
                grids.mergeInt(sectionPos << 9 | face << 6 | style << 2 | type, grid, (a, b) -> a | b);
            }

            for (var entry : grids.int2IntEntrySet()) {
                int groupKey = entry.getIntKey();
                BlockPos pos = CableSection.extractPos(groupKey >>> 9 << 6, origin.getX(), origin.getY(), origin.getZ());
                Direction face = Direction.values()[(groupKey >> 6) & 0x7];
                CableStyle style = CableStyle.values()[(groupKey >> 2) & 0xF];
                CableType type = CableType.values()[groupKey & 0x3];

                cables.add(new CableRenderer.RenderCable(pos, build(models, type, style, face, entry.getIntValue())));
            }
        }

        xrayState.cables = cables;
        renderState.setRenderData(ClientSetup.CABLE_XRAY, xrayState);
    }

    public static void renderCableXray(LevelRenderState levelState, SubmitNodeCollector collector, PoseStack poseStack) {
        XrayRenderState state = levelState.getRenderData(ClientSetup.CABLE_XRAY);
        if (state == null) return;
        Vec3 cameraPos = levelState.cameraRenderState.pos;
        QuadInstance instance = new QuadInstance();

        poseStack.pushPose();
        collector.submitCustomGeometry(poseStack, BitterRenderTypes.CABLE_XRAY, (pose, buffer) -> {
            for (CableRenderer.RenderCable cable : state.cables) {
                BlockPos pos = cable.pos();
                pose.translate((float) (pos.getX() - cameraPos.x), (float) (pos.getY() - cameraPos.y), (float) (pos.getZ() - cameraPos.z));
                instance.setColor(0x77FFFFFF);
                for (QuadCollection part : cable.parts()) {
                    for (BakedQuad quad : part.getAll()) {
                        buffer.putBakedQuad(pose, quad, instance);
                    }
                }
                pose.set(poseStack.last());
            }
        });
        poseStack.popPose();
    }
}
