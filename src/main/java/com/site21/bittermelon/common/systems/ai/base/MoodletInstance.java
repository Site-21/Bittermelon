package com.site21.bittermelon.common.systems.ai.base;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record MoodletInstance(Moodlet moodlet, long added, int stack) {
    public static final Codec<MoodletInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Moodlet.CODEC.fieldOf("moodlet").forGetter(MoodletInstance::moodlet),
        Codec.LONG.fieldOf("added").forGetter(MoodletInstance::added),
        Codec.INT.fieldOf("stack").forGetter(MoodletInstance::stack)
    ).apply(instance, MoodletInstance::new));

    public boolean isExpired(long gameTime) {
        return moodlet.duration >= 0 && gameTime - added >= moodlet.duration;
    }

    public MoodletInstance merge(MoodletInstance other) {
        if (moodlet != other.moodlet) {
            throw new IllegalArgumentException("Cannot merge MoodletInstances of different types");
        }
        return new MoodletInstance(moodlet, Math.max(added, other.added), Math.min(stack + other.stack, moodlet.maxStack));
    }
}
