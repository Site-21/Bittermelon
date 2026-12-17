package com.site21.bittermelon.common.systems.cable.client;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.OctahedralGroup;
import com.site21.bittermelon.client.event.ClientSetup;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableSection;
import com.site21.bittermelon.common.systems.cable.CableStyle;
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
import net.minecraft.core.SectionPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static com.site21.bittermelon.common.systems.cable.client.CableInput.FACE_ROTATIONS;
import static com.site21.bittermelon.init.neoforge.BitterAttachmentTypes.CABLES;

public class CableRenderer {
    private static final int[] SHAPE_SLOTS = createShapeSlots();
    private static final int[][] EDGE_SLOTS = createEdgeSlots();

    public record RenderCable(BlockPos pos, List<QuadCollection> parts) {
    }

    public static class Snapshot {
        List<RenderCable> cables;
        BlockPos origin;
    }

    public static void onSectionsSynced(ChunkPos pos, IntSet sectionYs) {
        LevelRenderer renderer = Minecraft.getInstance().levelRenderer;
        for (int sectionY : sectionYs) {
            renderer.setSectionDirty(pos.x(), sectionY, pos.z());
            CableXrayRenderer.CACHED_SECTIONS.remove(SectionPos.of(pos, sectionY).origin().asLong());
        }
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
        collectCables(section, origin, models, (pos) -> !level.getBlockState(pos).isSolidRender(), snapshot.cables);
        return snapshot;
    }

    public static void collectCables(CableSection section, BlockPos origin, CableModels models, Predicate<BlockPos> filter, List<RenderCable> out) {
        Int2IntOpenHashMap grids = new Int2IntOpenHashMap();
        for (var entry : section.getCables().int2IntEntrySet()) {
            int key = entry.getIntKey();
            int content = entry.getIntValue();
            BlockPos pos = CableSection.extractPos(key, origin.getX(), origin.getY(), origin.getZ());
            if (!filter.test(pos)) continue;
            int sectionPos = CableSection.extractRawSectionPos(key);
            int face = CableSection.extractRawFace(key);
            int edge = CableSection.extractEdge(key);
            int shape = CableSection.extractShape(content);
            int type = CableSection.extractType(content);
            int style = CableSection.extractStyle(content);

            int grid = getGrid(edge, shape);
            grids.mergeInt(sectionPos << 10 | face << 7 | style << 3 | type, grid, (a, b) -> a | b);
        }

        for (var entry : grids.int2IntEntrySet()) {
            int groupKey = entry.getIntKey();
            BlockPos pos = CableSection.extractPos(groupKey >>> 10 << 6, origin.getX(), origin.getY(), origin.getZ());
            Direction face = Direction.values()[(groupKey >> 7) & 0x7];
            CableStyle style = CableStyle.values()[(groupKey >> 3) & 0xF];
            CableType type = CableType.values()[groupKey & 0x7];
            out.add(new RenderCable(pos, buildCulledParts(models, type, style, face, entry.getIntValue())));
        }
    }

    public static List<QuadCollection> buildCulledParts(CableModels models, CableType type, CableStyle style, Direction face, int grid) {
        List<QuadCollection> parts = new ArrayList<>();
        OctahedralGroup toLocal = FACE_ROTATIONS[face.ordinal()].inverse();

        int remaining = grid;
        while (remaining != 0) {
            int slot = Integer.numberOfTrailingZeros(remaining);

            int left = slot - 1;
            int right = slot + 1;
            int up = slot - 5;
            int down = slot + 5;
            int row = slot / 5;
            int col = slot % 5;

            boolean[] directions = new boolean[6];
            directions[Direction.WEST.ordinal()] = col > 0 && isSlotOccupied(grid, left);
            directions[Direction.EAST.ordinal()] = col < 4 && isSlotOccupied(grid, right);
            directions[Direction.NORTH.ordinal()] = row > 0 && isSlotOccupied(grid, up);
            directions[Direction.SOUTH.ordinal()] = row < 4 && isSlotOccupied(grid, down);

            QuadCollection.Builder builder = new QuadCollection.Builder();
            for (BakedQuad quad : models.get(type, style, face, slot).getAll()) {
                if (directions[toLocal.rotate(quad.direction()).ordinal()]) continue;
                builder.addUnculledFace(quad);
            }

            parts.add(builder.build());
            remaining &= remaining - 1;
        }

        return parts;
    }

    public static int getGrid(int edge, int shape) {
        return edge < 0 ? SHAPE_SLOTS[shape] : EDGE_SLOTS[edge][shape];
    }

    private static boolean isSlotOccupied(int grid, int slot) {
        return (grid & 1 << slot) != 0;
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
