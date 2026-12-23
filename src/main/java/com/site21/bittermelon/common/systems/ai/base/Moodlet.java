package com.site21.bittermelon.common.systems.ai.base;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum Moodlet implements StringRepresentable {
    HURT(-6, 1200, 3),
    HELPED(4, 1200, 3),
    REPAIRED(6, 1200, 3);

    public static final Codec<Moodlet> CODEC = StringRepresentable.fromEnum(Moodlet::values);
    public static final int INFINITE_DURATION = -1;
    public final int modifier;
    public final int duration;
    public final int maxStack;

    Moodlet(int modifier, int duration, int maxStack) {
        this.modifier = modifier;
        this.duration = duration;
        this.maxStack = maxStack;
    }

    Moodlet(int modifier) {
        this(modifier, INFINITE_DURATION, 1);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase();
    }
}
