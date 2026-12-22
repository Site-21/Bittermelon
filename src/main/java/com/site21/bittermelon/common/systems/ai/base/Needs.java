package com.site21.bittermelon.common.systems.ai.base;

import com.mojang.serialization.Codec;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;

public class Needs {
    public static final Codec<Needs> CODEC = Codec.unboundedMap(Need.CODEC, Codec.FLOAT).xmap(Needs::new, needs -> needs.values);
    private static final float MAX_VALUE = 100.0f;
    private final Map<Need, Float> values = new EnumMap<>(Need.class);

    public Needs(@NotNull Map<Need, Float> values) {
        values.forEach(this::set);
    }

    public Needs() {
        this(Map.of());
    }

    public static boolean hasNeed(Entity entity) {
        return entity.hasData(BitterAttachmentTypes.NEEDS.get());
    }

    public static boolean hasNeed(Entity entity, Need need) {
        return hasNeed(entity) && entity.getData(BitterAttachmentTypes.NEEDS.get()).get(need) > 0;
    }

    public static void modifyIfPresent(Entity entity, Need need, float amount) {
        if (hasNeed(entity)) {
            entity.getData(BitterAttachmentTypes.NEEDS.get()).modify(need, amount);
        }
    }

    public static void modify(Entity entity, Need need, float amount) {
        entity.getData(BitterAttachmentTypes.NEEDS.get()).modify(need, amount);
    }

    public float get(Need need) {
        return values.getOrDefault(need, 0.0f);
    }

    public void set(Need need, float value) {
        values.put(need, Mth.clamp(value, 0, MAX_VALUE));
    }

    public void modify(Need need, float amount) {
        set(need, get(need) + amount);
    }

    public void modifyAll(@NotNull Map<Need, Float> amounts) {
        amounts.forEach(this::modify);
    }

    public float getMood() {
        float highestNeed = 0;

        for (float value : values.values()) {
            highestNeed = Math.max(highestNeed, value);
        }

        return MAX_VALUE - highestNeed;
    }
}
