package com.site21.bittermelon.common.systems.ai.base;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum Need implements StringRepresentable {
    SOCIALIZATION(
            new NeedMoodlet(0, 20, -6)
    ),
    COMFORT(
            new NeedMoodlet(0, 20, -6),
            new NeedMoodlet(80, 100, 4)
    ),
    PROCREATION,
    STRESS,
    HUNGER,
    THIRST,
    MOVEMENT,
    HYGIENE,
    RECREATION,
    ANGER,
    BLOODLUST;

    public static final Codec<Need> CODEC = StringRepresentable.fromEnum(Need::values);
    private final NeedMoodlet[] moodlets;

    Need(NeedMoodlet... moodlets) {
        this.moodlets = moodlets;
    }

    public @Nullable int getMoodlet(float value) {
        for (NeedMoodlet entry : moodlets) {
            if (entry.matches(value)) return entry.modifier();
        }
        return 0;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name();
    }

    public record NeedMoodlet(float min, float max, int modifier) {
        public boolean matches(float value) {
            return value >= min && value <= max;
        }
    }
}
