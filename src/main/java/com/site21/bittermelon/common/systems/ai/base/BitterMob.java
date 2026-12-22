package com.site21.bittermelon.common.systems.ai.base;

import com.site21.bittermelon.common.systems.character.Character;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.tslat.smartbrainlib.api.SmartBrainOwner;

import java.util.Map;

public abstract class BitterMob<T extends BitterMob<T>> extends PathfinderMob implements SmartBrainOwner<T> {

    protected BitterMob(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
//
//        if (!level.isClientSide) {
//            Character character = initializeCharacter();
//            CharacterManager.get(level).addCharacter(character);
//            CharacterManager.get(level).setActiveCharacter(this, character.getUUID());
//        }
    }

    protected abstract Character initializeCharacter();

    protected Map<Need, Float> getNeedGrowthPerSecond() {
        return Map.of();
    }

    public Needs getNeeds() {
        return getData(BitterAttachmentTypes.NEEDS.get());
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
}
