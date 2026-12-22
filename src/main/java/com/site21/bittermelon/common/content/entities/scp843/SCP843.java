package com.site21.bittermelon.common.content.entities.scp843;

import com.site21.bittermelon.common.systems.ai.base.BitterMob;
import com.site21.bittermelon.common.systems.ai.base.Need;
import com.site21.bittermelon.common.systems.character.Character;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.tslat.smartbrainlib.api.SmartBrainOwner;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;

import java.util.List;
import java.util.Map;

public class SCP843 extends BitterMob<SCP843> implements SmartBrainOwner<SCP843> {
    protected SCP843(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected Character initializeCharacter() {
        return null;
    }

    @Override
    public List<? extends ExtendedSensor<?>> getSensors(SCP843 owner) {
        return List.of();
    }
}
