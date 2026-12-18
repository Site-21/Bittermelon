package com.site21.bittermelon.common.systems.cable;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

public enum CableShape {
    NONE,
    LEFT,
    RIGHT,
    BOTH;

    public static final IntFunction<CableShape> BY_ID = ByIdMap.continuous(CableShape::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final StreamCodec<ByteBuf, CableShape> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, CableShape::ordinal);
}
