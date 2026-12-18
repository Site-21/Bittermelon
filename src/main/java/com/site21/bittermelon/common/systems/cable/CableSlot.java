package com.site21.bittermelon.common.systems.cable;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

public enum CableSlot {
    TOP_BOTTOM,
    LEFT_RIGHT,
    TOP,
    RIGHT,
    BOTTOM,
    LEFT;

    public boolean isEdge() {
        return this != TOP_BOTTOM && this != LEFT_RIGHT;
    }

    public static final IntFunction<CableSlot> BY_ID = ByIdMap.continuous(CableSlot::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final StreamCodec<ByteBuf, CableSlot> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, CableSlot::ordinal);
}
