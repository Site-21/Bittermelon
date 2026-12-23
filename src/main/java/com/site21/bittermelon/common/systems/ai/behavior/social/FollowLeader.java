package com.site21.bittermelon.common.systems.ai.behavior.social;

import com.site21.bittermelon.init.neoforge.BitterMemoryTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.interfaces.ToFloatBiFunction;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;
import java.util.function.ToIntBiFunction;

public class FollowLeader<BO extends PathfinderMob> extends ExtendedBehaviour<BO> {
    protected static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder()
            .hasMemory(BitterMemoryTypes.LEADER.get())
            .usesMemory(MemoryModuleType.LOOK_TARGET)
            .usesMemory(MemoryModuleType.WALK_TARGET)
            .noMemory(BitterMemoryTypes.INTERACTION_TARGET.get());

    protected ToFloatBiFunction<BO, LivingEntity> speedModifier = (_, _) -> 1;
    protected ToIntBiFunction<BO, LivingEntity> closeEnoughDist = (_, _) -> 4;
    protected ToFloatBiFunction<BO, LivingEntity> startFollowingAfter = (_, _) -> 8.0f;

    protected LivingEntity leader = null;

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    public FollowLeader<BO> speedModifier(ToFloatBiFunction<BO, LivingEntity> speedModifier) {
        this.speedModifier = speedModifier;
        return this;
    }

    public FollowLeader<BO> closeEnoughDist(ToIntBiFunction<BO, LivingEntity> closeEnoughDist) {
        this.closeEnoughDist = closeEnoughDist;
        return this;
    }

    public FollowLeader<BO> startFollowingAfter(ToFloatBiFunction<BO, LivingEntity> startFollowingAfter) {
        this.startFollowingAfter = startFollowingAfter;
        return this;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, BO entity) {
        leader = BrainUtil.getMemory(entity, BitterMemoryTypes.LEADER.get());
        if (leader == null) return false;

        return !entity.closerThan(leader, startFollowingAfter.applyAsFloat(entity, leader));
    }

    @Override
    protected void start(BO entity) {
        BehaviorUtils.setWalkAndLookTargetMemories(entity, leader, speedModifier.applyAsFloat(entity, leader),
                closeEnoughDist.applyAsInt(entity, leader));
    }
}
