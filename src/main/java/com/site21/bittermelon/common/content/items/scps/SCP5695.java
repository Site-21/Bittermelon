package com.site21.bittermelon.common.content.items.scps;

import com.site21.bittermelon.common.content.entities.chocolate.ChocolateMob;
import com.site21.bittermelon.init.neoforge.BitterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

public class SCP5695 extends Item {
    private static final double RADIUS = 512.0;

    public SCP5695(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        if (level.getGameTime() % 20 != 0) return false;
        if (!entity.isInWater()) return false;

        List<LivingEntity> entities = level.getEntitiesOfClass(
                LivingEntity.class,
                entity.getBoundingBox().inflate(RADIUS),
                 e -> e.is(EntityTypeTags.AQUATIC) && e.isInWater()
        );

        Collections.shuffle(entities);

        int spawned = 0;
        for (LivingEntity aquatic : entities) {
            ChocolateMob chocolate = BitterEntities.CHOCOLATE_MOB.get().create(level, EntitySpawnReason.TRIGGERED);
            if (chocolate == null) continue;
            chocolate.setOriginal(aquatic);
            chocolate.setPos(aquatic.getPosition(0));
            chocolate.setYRot(aquatic.getYRot());
            level.addFreshEntity(chocolate);
            aquatic.discard();

            level.playSound(
                    null,
                    aquatic.getX(),
                    aquatic.getY(),
                    aquatic.getZ(),
                    SoundEvents.BUBBLE_POP,
                    chocolate.getSoundSource(),
                    1.0f,
                    0.8f + level.getRandom().nextFloat() * 0.4f
            );

            if (++spawned >= 10) break;
        }

        return false;
    }
}
