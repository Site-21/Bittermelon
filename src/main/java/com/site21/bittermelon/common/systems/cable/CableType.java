package com.site21.bittermelon.common.systems.cable;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

public enum CableType {
    SMALL(new float[]{-7, -3.5f, 0, 3.5f, 7}),
    CONDUIT(new float[]{-7, -3.5f, 0, 3.5f, 7}),
    MEDIUM(new float[]{-7, -3.5f, 0, 3.5f, 7}),
    LARGE(new float[]{-7, -3.5f, 0, 3.5f, 7}),
    PIPE(new float[]{-6, -3f, 0, 3f, 6});

    public final float[] offsets;
    CableType(float[] offsets) {
        this.offsets = offsets;
    }

    public static final IntFunction<CableType> BY_ID = ByIdMap.continuous(CableType::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final Codec<CableType> CODEC = Codec.INT.xmap(BY_ID::apply, CableType::ordinal);
    public static final StreamCodec<ByteBuf, CableType> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, CableType::ordinal);
}
