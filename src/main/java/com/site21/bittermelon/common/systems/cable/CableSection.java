package com.site21.bittermelon.common.systems.cable;

import com.site21.bittermelon.common.systems.cable.client.CableStyle;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;

public class CableSection {
    private final Int2IntOpenHashMap cables = new Int2IntOpenHashMap();

    public static CableSection unpack(int[] packed) {
        CableSection section = new CableSection();
        for (int value : packed) {
            int key = value >>> 12;
            int content = value & 0xFFF;
            section.cables.put(key, content);
        }
        return section;
    }

    public void set(int sx, int sy, int sz, int layer, Direction face, int edge, int shape, DyeColor color, int type) {
        int key = key(sx, sy, sz, layer, lane(face, edge));
        int content = content(shape, color.getId(), type);
        cables.put(key, content);
    }

    public void modify(int sx, int sy, int sz, int layer, Direction face, int edge, int shape, CableStyle style, CableType type) {
        int key = key(sx, sy, sz, layer, lane(face, edge));
        int existing = cables.getOrDefault(key, 0);
        int content = content(shape | extractShape(existing), style.ordinal(), type.ordinal());
        cables.put(key, content);
    }

    public boolean remove(int sx, int sy, int sz, int layer, Direction face, int edge, int shape) {
        int key = key(sx, sy, sz, layer, lane(face, edge));
        if (!cables.containsKey(key)) return false;
        int existing = cables.get(key);
        int newShape = (~shape) & extractShape(existing);
        if (newShape == 0) {
            cables.remove(key);
        } else {
            int content = content(newShape, extractStyle(existing), extractType(existing));
            cables.put(key, content);
        }

        return true;
    }

    public boolean isFree(int sx, int sy, int sz, int layer, Direction face, int edge, int shape, CableStyle style, CableType type) {
        int key = key(sx, sy, sz, layer, lane(face, edge));
        if (!cables.containsKey(key)) return true;
        int existing = cables.get(key);
        int existingStyle = extractStyle(existing);
        int existingType = extractType(existing);
        int existingShape = extractShape(existing);
        return existingStyle == style.ordinal() && existingType == type.ordinal() && (~existingShape & shape) != 0;
    }

    public boolean hasCable(int sx, int sy, int sz, int layer, Direction face, int edge, int shape) {
        int key = key(sx, sy, sz, layer, lane(face, edge));
        if (!cables.containsKey(key)) return false;
        int existing = cables.get(key);
        int existingShape = extractShape(existing);
        return (existingShape & shape) != 0;
    }

    private int lane(Direction face, int edge) {
        return edge >= 0 ? 6 + 4 * face.ordinal() + edge : face.ordinal();
    }

    public int key(int sx, int sy, int sz, int layer, int lane) {
        // sx, sy, sz are 0-15
        // layer is 0 or 1
        // lane is 0-5 for middle lanes and 6 + 4 * (face ordinal) + edge for edge lanes
        // edge is 0-3 in the face's grid: 0 top, 1 right, 2 bottom, 3 left
        // For example, UP face (ordinal 1) and bottom edge (2) would be 6 + 4 * 1 + 2 = 12
        return ((sx & 0xF) << 14) | ((sy & 0xF) << 10) | ((sz & 0xF) << 6) | ((layer & 0x1) << 5) | (lane & 0x1F);
    }

    public int content(int shape, int color, int type) {
        // shape is [-x, +x, -y, +y]
        // The y's only matter for the middle lane, i.e. 1011 is a T-shape, 1111 is a cross, and 0000 is a dot
        // For edges the shape can be 0000, 0100, 1000, or 1100

        // color is 0-15 for dye colors
        // type is 0-4 for wire types (small, conduit, medium, large, pipe)

        return ((type & 0x7) << 8) | ((color & 0xF) << 4) | (shape & 0xF);
    }

    public static BlockPos extractPos(int key, int sectionX, int sectionY, int sectionZ) {
        int sx = (key >> 14) & 0xF;
        int sy = (key >> 10) & 0xF;
        int sz = (key >> 6) & 0xF;
        return new BlockPos(sectionX + sx, sectionY + sy, sectionZ + sz);
    }

    public static int extractShape(int content) {
        return content & 0xF;
    }

    public static int extractType(int content) {
        return (content >>> 8) & 0x7;
    }

    public static int extractStyle(int content) {
        return (content >>> 4) & 0xF;
    }

    public static int extractRawSectionPos(int key) {
        return key >>> 6;
    }

    public static int extractRawFace(int key) {
        int lane = key & 0x1F;
        return lane < 6 ? lane : (lane - 6) / 4;
    }

    public static int extractEdge(int key) {
        int lane = key & 0x1F;
        return lane < 6 ? -1 : (lane - 6) % 4;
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
            packed[i++] = (entry.getIntKey() << 12) | (entry.getIntValue() & 0xFFF);
        }
        return packed;
    }
}