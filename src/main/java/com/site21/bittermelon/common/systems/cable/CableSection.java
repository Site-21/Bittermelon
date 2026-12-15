package com.site21.bittermelon.common.systems.cable;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

public class CableSection {
    private final Int2IntOpenHashMap cables = new Int2IntOpenHashMap();

    public static CableSection unpack(int[] packed) {
        CableSection section = new CableSection();
        for (int value : packed) {
            int key = value >>> 14;
            int content = value & 0xFFF;
            section.cables.put(key, content);
        }
        return section;
    }

    public void set(int sx, int sy, int sz, int layer, Direction face, @Nullable Direction edge, int shape, DyeColor color, int type) {
        int track = edge != null ? 4 + 4 * face.ordinal() + edge.ordinal() : face.ordinal();
        int key = key(sx, sy, sz, layer, track);
        int content = content(shape, color.getId(), type);
        cables.put(key, content);
    }

    public int key(int sx, int sy, int sz, int layer, int track) {
        // sx, sy, sz are 0-15
        // layer is 0 or 1
        // Track is 0-5 for middle tracks and 4 + 4 * (face ordinal) + (edge ordinal) for edge tracks
        // For example, UP face (ordinal 1) and NORTH edge (ordinal 2) would be 4 + 4 * 1 + 2 = 10
        return ((sx & 0xF) << 14) | ((sy & 0xF) << 10) | ((sz & 0xF) << 6) | ((layer & 0x1) << 5) | (track & 0x1F);
    }

    public int content(int shape, int color, int type) {
        // shape is [-x, +x, -y, +y]
        // The y's only matter for middle track, i.e. 1011 is a T-shape, 1111 is a cross, and 0000 is a dot
        // For edges the shape can be 0000, 0100, 1000, or 1100

        // color is 0-15 for dye colors
        // type is 0-3 for wire types (small, conduit, medium, large)

        return ((type & 0x3) << 9) | ((color & 0xF) << 4) | (shape & 0xF);
    }

    public static BlockPos extractPos(int key, int sectionX, int sectionY, int sectionZ) {
        int sx = (key >> 14) & 0xF;
        int sy = (key >> 10) & 0xF;
        int sz = (key >> 6) & 0xF;
        return new BlockPos(sectionX + sx, sectionY + sy, sectionZ + sz);
    }

    public static boolean[] extractShape(int content) {
        int shape = content & 0xF;
        return new boolean[] {
            (shape & 0x1) != 0,
            (shape & 0x2) != 0,
            (shape & 0x4) != 0,
            (shape & 0x8) != 0
        };
    }

    public Int2IntOpenHashMap getCables() {
        return cables;
    }

    public boolean isEmpty() {
        return cables.isEmpty();
    }

    public int[] pack() {
        int[] packed = new int[cables.size()];
        int i = 0;
        for (var entry : cables.int2IntEntrySet()) {
            packed[i++] = (entry.getIntKey() << 14) | (entry.getIntValue() & 0xFFF);
        }
        return packed;
    }
}