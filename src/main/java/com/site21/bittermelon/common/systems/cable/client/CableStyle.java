package com.site21.bittermelon.common.systems.cable.client;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

public enum CableStyle {
    COPPER,
    IRON,
    GOLD,
    BLACK,
    GRAY,
    RED,
    BLUE,
    GREEN,
    YELLOW,
    ORANGE;

    public static final IntFunction<CableStyle> BY_ID = ByIdMap.continuous(CableStyle::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final StreamCodec<ByteBuf, CableStyle> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, CableStyle::ordinal);
}
