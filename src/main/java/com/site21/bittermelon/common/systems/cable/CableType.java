package com.site21.bittermelon.common.systems.cable;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

public enum CableType {
    SMALL,
    CONDUIT,
    MEDIUM,
    LARGE;

    public static final IntFunction<CableType> BY_ID = ByIdMap.continuous(CableType::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final StreamCodec<ByteBuf, CableType> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, CableType::ordinal);
}
