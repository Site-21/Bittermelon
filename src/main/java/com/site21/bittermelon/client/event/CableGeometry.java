package com.site21.bittermelon.client.event;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableSection;
import com.site21.bittermelon.common.systems.cable.CableType;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;

import java.util.ArrayList;
import java.util.List;

import static com.site21.bittermelon.init.neoforge.BitterAttachmentTypes.CABLES;

public class CableGeometry {
    private record RenderCable(BlockPos pos, List<QuadCollection> parts) {
    }

    public static class Snapshot {
        List<RenderCable> cables;
        BlockPos origin;
    }

    public static Snapshot testSnapshot(BlockPos origin) {
        if (origin.getX() != 0 || origin.getY() != 64 || origin.getZ() != 0) return null;

        CableModels models = Minecraft.getInstance().getModelManager().getStandaloneModel(ClientSetup.CABLE_KEY);
        if (models == null) return null;

        Snapshot snapshot = new Snapshot();
        snapshot.origin = origin;
        snapshot.cables = new ArrayList<>();

        CableType type = CableType.SMALL;

        boolean[] shape = new boolean[] {true, true, true, true};
        List<QuadCollection> parts = new ArrayList<>();
        parts.add(models.get(type, CablePart.CORE, 0));
        int[] rotations = {0, 5, 4, 6};
        for (int i = 0; i < 4; i++) {
            if (shape[i]) {
                parts.add(models.get(type, CablePart.ARM, rotations[i]));
            }
        }
        snapshot.cables.add(new RenderCable(new BlockPos(4, 64, 8), parts));
        return snapshot;
    }

    public static Snapshot createSnapshot(Level level, BlockPos origin) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(origin.getX() >> 4, origin.getZ() >> 4);
        if (chunk == null) return null;

        CableChunk cableChunk = chunk.getExistingDataOrNull(CABLES.get());
        if (cableChunk == null) return null;

        CableSection section = cableChunk.getSection(origin.getY() >> 4);
        if (section == null) return null;

        CableModels models = Minecraft.getInstance().getModelManager().getStandaloneModel(ClientSetup.CABLE_KEY);
        if (models == null) return null;

        Snapshot snapshot = new Snapshot();
        snapshot.origin = origin;
        snapshot.cables = new ArrayList<>();

        Int2IntOpenHashMap cables = section.getCables();
        for (var entry : cables.int2IntEntrySet()) {
            int typeId = entry.getIntValue() >>> 9;
            CableType type = CableType.values()[typeId];
            BlockPos pos = CableSection.extractPos(entry.getIntKey(), origin.getX(), origin.getY(), origin.getZ());
            if (level.getBlockState(pos).isSolidRender()) continue;

            boolean[] shape = CableSection.extractShape(entry.getIntValue());
            List<QuadCollection> parts = new ArrayList<>();
            parts.add(models.get(type, CablePart.CORE, 0));
            for (int i = 0; i < 4; i++) {
                if (shape[i]) {
                    parts.add(models.get(type, CablePart.ARM, i * 2));
                }
            }
        }

        return snapshot;
    }

    public static void render(Snapshot snapshot, AddSectionGeometryEvent.SectionRenderingContext context) {
        BlockAndTintGetter region = context.getRegion();
        VertexConsumer buffer = context.getOrCreateChunkBuffer(ChunkSectionLayer.SOLID);
        for (RenderCable cable : snapshot.cables) {
            BlockPos pos = cable.pos();
            int light = LevelRenderer.getLightCoords(region, pos);
            QuadInstance instance = new QuadInstance();
            instance.setLightCoords(light);
            for (QuadCollection part : cable.parts()) {
                for (BakedQuad quad : part.getAll()) {
                    buffer.putBlockBakedQuad(pos.getX() & 0xF, pos.getY() & 0xF, pos.getZ() & 0xF, quad, instance);
                }
            }
        }
    }
}
