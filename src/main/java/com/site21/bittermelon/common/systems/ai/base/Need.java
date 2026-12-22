package com.site21.bittermelon.common.systems.ai.base;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum Need implements StringRepresentable {
    SOCIALIZATION,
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

    @Override
    public @NotNull String getSerializedName() {
        return name();
    }
}
