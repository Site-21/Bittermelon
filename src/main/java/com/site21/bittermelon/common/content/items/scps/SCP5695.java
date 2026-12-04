package com.site21.bittermelon.common.content.items.scps;

import com.site21.bittermelon.common.content.entities.chocolate.ChocolateMob;
import com.site21.bittermelon.common.content.entities.goldfish.Goldfish;
import com.site21.bittermelon.init.neoforge.BitterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public class SCP5695 extends Item {

    public SCP5695(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    @Override
    public @Nullable Entity createEntity(Level level, Entity location, ItemStack stack) {
        if (level.isClientSide()) return null;

        ChocolateMob chocolate = BitterEntities.CHOCOLATE_MOB.get().create(level, EntitySpawnReason.TRIGGERED);
        Goldfish goldfish = BitterEntities.GOLDFISH.get().create(level, EntitySpawnReason.TRIGGERED);
        if (chocolate == null || goldfish == null) return null;

        chocolate.setOriginal(goldfish);
        chocolate.setInfectious(true);
        chocolate.setPos(location.position());
        chocolate.setYRot(location.getYRot());
        chocolate.setDeltaMovement(location.getDeltaMovement());

        return chocolate;
    }
}
