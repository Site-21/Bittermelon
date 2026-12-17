package com.site21.bittermelon.common.systems.cable;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

public enum CableStyle {
    COPPER(0xFFC15A36),
    IRON(0xFFD8D8D8),
    GOLD(0xFFFAD64A),
    BLACK(0xFF2B2B2B),
    GRAY(0xFF6B6B6B),
    RED(0xFFB02E26),
    BLUE(0xFF3C44AA),
    GREEN(0xFF5E7C16),
    YELLOW(0xFFFED83D),
    ORANGE(0xFFF9801D);

    public final int color;
    CableStyle(int color) {
        this.color = color;
    }

    public static final IntFunction<CableStyle> BY_ID = ByIdMap.continuous(CableStyle::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
    public static final Codec<CableStyle> CODEC = Codec.INT.xmap(BY_ID::apply, CableStyle::ordinal);
    public static final StreamCodec<ByteBuf, CableStyle> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, CableStyle::ordinal);
}
