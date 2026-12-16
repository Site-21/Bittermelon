package com.site21.bittermelon.common.systems.cable.client;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.site21.bittermelon.client.event.ClientSetup;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableSection;
import com.site21.bittermelon.common.systems.cable.CableType;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;

import java.util.ArrayList;
import java.util.List;

import static com.site21.bittermelon.init.neoforge.BitterAttachmentTypes.CABLES;

public class CableRenderer {
    private static final int[] SHAPE_SLOTS = createShapeSlots();
    private static final int[][] EDGE_SLOTS = createEdgeSlots();

    private record RenderCable(BlockPos pos, List<QuadCollection> parts) {}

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

        List<QuadCollection> parts = new ArrayList<>();
        parts.add(models.get(type, Direction.DOWN, 12));
        parts.add(models.get(type, Direction.DOWN, 2));
        parts.add(models.get(type, Direction.DOWN, 7));
        parts.add(models.get(type, Direction.DOWN, 13));
        parts.add(models.get(type, Direction.DOWN, 14));
        parts.add(models.get(type, Direction.DOWN, 17));
        parts.add(models.get(type, Direction.DOWN, 22));
        parts.add(models.get(type, Direction.DOWN, 21));
        parts.add(models.get(type, Direction.DOWN, 20));
        parts.add(models.get(type, Direction.WEST, 4));
        parts.add(models.get(type, Direction.WEST, 9));
        parts.add(models.get(type, Direction.WEST, 14));
        parts.add(models.get(type, Direction.WEST, 13));
        parts.add(models.get(type, Direction.WEST, 12));
        parts.add(models.get(type, Direction.WEST, 17));
        parts.add(models.get(type, Direction.WEST, 22));

        snapshot.cables.add(new RenderCable(new BlockPos(4, 64, 8), parts));
        return snapshot;
    }

    public static void onSectionsSynced(ChunkPos pos, IntSet sectionYs) {
        LevelRenderer renderer = Minecraft.getInstance().levelRenderer;
        for (int sectionY : sectionYs) {
            renderer.setSectionDirty(pos.x(), sectionY, pos.z());
        }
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
        Int2IntOpenHashMap grids = new Int2IntOpenHashMap();
        for (var entry : cables.int2IntEntrySet()) {
            int key = entry.getIntKey();
            int content = entry.getIntValue();
            BlockPos pos = CableSection.extractPos(key, origin.getX(), origin.getY(), origin.getZ());
            if (level.getBlockState(pos).isSolidRender()) continue;

            int sectionPos = CableSection.extractRawSectionPos(key);
            int face = CableSection.extractRawFace(key);
            int edge = CableSection.extractEdge(key);
            int shape = CableSection.extractShape(content);
            int type = CableSection.extractType(content);
            int grid = getGrid(edge, shape);
            grids.mergeInt(sectionPos << 5 | face << 2 | type, grid, (a, b) -> a | b);
        }

        for (var entry : grids.int2IntEntrySet()) {
            int groupKey = entry.getIntKey();
            BlockPos pos = CableSection.extractPos(groupKey >>> 5 << 6, origin.getX(), origin.getY(), origin.getZ());
            Direction face = Direction.values()[(groupKey >> 2) & 0x7];
            CableType type = CableType.values()[groupKey & 0x3];

            snapshot.cables.add(new RenderCable(pos, getParts(models, type, face, entry.getIntValue())));
        }

        return snapshot;
    }

    public static int getGrid(int edge, int shape) {
        return edge < 0 ? SHAPE_SLOTS[shape] : EDGE_SLOTS[edge][shape];
    }

    public static List<QuadCollection> getParts(CableModels models, CableType type, Direction face, int grid) {
        List<QuadCollection> parts = new ArrayList<>();
        while (grid != 0) {
            parts.add(models.get(type, face, Integer.numberOfTrailingZeros(grid)));
            grid &= grid - 1;
        }
        return parts;
    }

    public static void render(Snapshot snapshot, AddSectionGeometryEvent.SectionRenderingContext context) {
        BlockAndTintGetter region = context.getRegion();
        VertexConsumer buffer = context.getOrCreateChunkBuffer(ChunkSectionLayer.SOLID);
        QuadInstance instance = new QuadInstance();

        for (RenderCable cable : snapshot.cables) {
            BlockPos pos = cable.pos();
            int light = LevelRenderer.getLightCoords(region, pos);
            instance.setLightCoords(light);

            for (QuadCollection part : cable.parts()) {
                for (BakedQuad quad : part.getAll()) {
                    float shade = region.cardinalLighting().byFace(quad.direction());
                    instance.setColor(ARGB.colorFromFloat(1, shade, shade, shade));
                    buffer.putBlockBakedQuad(pos.getX() & 0xF, pos.getY() & 0xF, pos.getZ() & 0xF, quad, instance);
                }
            }
        }
    }

    private static int[] createShapeSlots() {
        int[] slots = new int[16];
        for (int i = 0; i < 16; i++) {
            slots[i] = 1 << 12;

            if ((i & 0x1) != 0) {
                slots[i] |= 1 << 22 | 1 << 17;
            }
            if ((i & 0x2) != 0) {
                slots[i] |= 1 << 7 | 1 << 2;
            }
            if ((i & 0x4) != 0) {
                slots[i] |= 1 << 14 | 1 << 13;
            }
            if ((i & 0x8) != 0) {
                slots[i] |= 1 << 11 | 1 << 10;
            }
        }

        return slots;
    }

    private static int[][] createEdgeSlots() {
        int[][] slots = new int[4][16];
        for (int i = 0; i < 4; i++) {
            int shape = i << 2;
            slots[0][shape] = 1 << 2;
            if ((shape & 0x4) != 0) {
                slots[0][shape] |= 1 << 3 | 1 << 4;
            }
            if ((shape & 0x8) != 0) {
                slots[0][shape] |= 1 << 1 | 1;
            }
        }

        for (int edge = 1; edge < 4; edge++) {
            for (int shape = 0; shape < 16; shape++) {
                slots[edge][shape] = rotateSlots(slots[edge - 1][shape]);
            }
        }

        return slots;
    }

    private static int rotateSlots(int mask) {
        int rotated = 0;
        for (int slot = 0; slot < 25; slot++) {
            if ((mask & (1 << slot)) != 0) {
                int row = slot / 5;
                int col = slot % 5;
                rotated |= 1 << (col * 5 + 4 - row);
            }
        }
        return rotated;
    }
}
