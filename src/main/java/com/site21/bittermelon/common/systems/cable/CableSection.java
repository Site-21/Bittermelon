package com.site21.bittermelon.common.systems.cable;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;

public class CableSection {
    private final Int2IntOpenHashMap cables = new Int2IntOpenHashMap();

    public static CableSection unpack(int[] packed) {
        CableSection section = new CableSection();
        for (int value : packed) {
            int key = value >>> 9;
            int content = value & 0x1FF;
            section.cables.put(key, content);
        }
        return section;
    }

    public void set(int sx, int sy, int sz, int layer, Direction face, CableSlot slot, CableShape shape, DyeColor color, CableType type) {
        int key = key(sx, sy, sz, layer, lane(face, slot));
        int content = content(shape.ordinal(), color.getId(), type.ordinal());
        cables.put(key, content);
    }

    public void modify(int sx, int sy, int sz, int layer, Direction face, CableSlot slot, CableShape shape, CableStyle style, CableType type) {
        int key = key(sx, sy, sz, layer, lane(face, slot));
        int existing = cables.getOrDefault(key, 0);
        int content = content(shape.ordinal() | extractShape(existing), style.ordinal(), type.ordinal());
        cables.put(key, content);
    }

    public boolean remove(int sx, int sy, int sz, int layer, Direction face, CableSlot slot, CableShape shape) {
        int key = key(sx, sy, sz, layer, lane(face, slot));
        if (!cables.containsKey(key)) return false;
        int existing = cables.get(key);
        int newShape = (~shape.ordinal()) & extractShape(existing);
        if (newShape == 0) {
            cables.remove(key);
        } else {
            int content = content(newShape, extractStyle(existing), extractType(existing));
            cables.put(key, content);
        }

        return true;
    }

    public boolean isFree(int sx, int sy, int sz, int layer, Direction face, CableSlot slot, CableShape shape, CableStyle style, CableType type) {
        int key = key(sx, sy, sz, layer, lane(face, slot));
        if (!cables.containsKey(key)) return true;
        int existing = cables.get(key);
        int existingStyle = extractStyle(existing);
        int existingType = extractType(existing);
        int existingShape = extractShape(existing);
        return existingStyle == style.ordinal() && existingType == type.ordinal() && (~existingShape & shape.ordinal()) != 0;
    }

    public boolean hasCable(int sx, int sy, int sz, int layer, Direction face, CableSlot slot, CableShape shape) {
        int key = key(sx, sy, sz, layer, lane(face, slot));
        if (!cables.containsKey(key)) return false;
        int existing = cables.get(key);
        int existingShape = extractShape(existing);
        return (existingShape & shape.ordinal()) != 0;
    }

    private int lane(Direction face, CableSlot slot) {
        return 6 * face.ordinal() + slot.ordinal();
    }

    public int key(int sx, int sy, int sz, int layer, int lane) {
        // sx, sy, sz are 0-15
        // layer is 0 or 1
        // lane is 6 * face + slot
        return ((sx & 0xF) << 15) | ((sy & 0xF) << 11) | ((sz & 0xF) << 7) | ((layer & 0x1) << 6) | (lane & 0x3F);
    }

    public int content(int shape, int style, int type) {
        // style is 0-15 for dye colors
        // type is 0-4 for wire types (small, conduit, medium, large, pipe)
        return ((type & 0x7) << 6) | ((style & 0xF) << 2) | (shape & 0x3);
    }

    public static BlockPos extractPos(int key, int sectionX, int sectionY, int sectionZ) {
        int sx = (key >> 15) & 0xF;
        int sy = (key >> 11) & 0xF;
        int sz = (key >> 7) & 0xF;
        return new BlockPos(sectionX + sx, sectionY + sy, sectionZ + sz);
    }

    public static int extractShape(int content) {
        return content & 0x3;
    }

    public static int extractType(int content) {
        return (content >>> 6) & 0x7;
    }

    public static int extractStyle(int content) {
        return (content >>> 2) & 0xF;
    }

    public static int extractRawSectionPos(int key) {
        return key >>> 7;
    }

    public static int extractFace(int key) {
        int lane = key & 0x3F;
        return lane / 6;
    }

    public static int extractSlot(int key) {
        int lane = key & 0x3F;
        return lane % 6;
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
            packed[i++] = (entry.getIntKey() << 9) | (entry.getIntValue() & 0x1FF);
        }
        return packed;
    }
}