package com.site21.bittermelon.common.systems.cable.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.site21.bittermelon.common.systems.cable.CableStyle;
import com.site21.bittermelon.common.systems.cable.CableType;

public record CableInfo(CableType type, CableStyle style) {
    public static final Codec<CableInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CableType.CODEC.fieldOf("part").forGetter(CableInfo::type),
            CableStyle.CODEC.fieldOf("style").forGetter(CableInfo::style)
    ).apply(instance, CableInfo::new));
}
