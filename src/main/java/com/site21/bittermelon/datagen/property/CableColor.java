package com.site21.bittermelon.datagen.property;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.site21.bittermelon.common.systems.cable.CableStyle;
import com.site21.bittermelon.common.systems.cable.client.CableInfo;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static com.site21.bittermelon.init.neoforge.BitterDataComponents.CABLE_INFO;

public record CableColor(CableStyle defaultStyle) implements ItemTintSource {
    public static final MapCodec<CableColor> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    CableStyle.CODEC.fieldOf("default").forGetter(CableColor::defaultStyle))
            .apply(instance, CableColor::new));

    @Override
    public int calculate(@NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
        CableInfo info = stack.get(CABLE_INFO);
        return info == null ? defaultStyle.color : info.style().color;
    }

    @Contract(pure = true)
    @Override
    public @NotNull MapCodec<? extends ItemTintSource> type() {
        return MAP_CODEC;
    }
}
