package com.site21.bittermelon.common.content.entities.scp1507.behavior;

import com.site21.bittermelon.common.content.entities.scp1507.SCP1507;
import com.site21.bittermelon.common.systems.ai.base.Mood;
import com.site21.bittermelon.common.systems.ai.base.Moodlet;
import com.site21.bittermelon.common.systems.stumble.StumbleHandler;
import com.site21.bittermelon.init.neoforge.BitterMemoryTypes;
import com.site21.bittermelon.init.neoforge.BitterSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class CallForHelp extends ExtendedBehaviour<SCP1507> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder()
            .hasMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES)
            .noMemory(BitterMemoryTypes.INTERACTION_TARGET.get());

    private static final int CLOSE_ENOUGH_DISTANCE = 1;
    private static final int HELP_DURATION = 20;
    private static final int MAX_TIME = 300;
    protected int remainingTime = 0;
    protected LivingEntity helper;

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    public CallForHelp() {
        runFor(MAX_TIME);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, SCP1507 entity) {
        if (!needsHelp(entity)) return false;

        helper = findHelper(entity);
        return helper != null;
    }

    @Override
    protected void start(SCP1507 entity) {
        remainingTime = HELP_DURATION;
        BrainUtil.setForgettableMemory(helper, BitterMemoryTypes.INTERACTION_TARGET.get(), entity, MAX_TIME + 1);
        BrainUtil.setForgettableMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get(), helper, MAX_TIME + 1);
        BehaviorUtils.setWalkAndLookTargetMemories(helper, entity, 1.0f, CLOSE_ENOUGH_DISTANCE);
    }

    @Override
    protected boolean shouldKeepRunning(SCP1507 entity) {
        return remainingTime > 0
                && needsHelp(entity)
                && canHelp(entity, helper);
    }

    @Override
    protected void tick(SCP1507 entity) {
        if (entity.tickCount % 60 == 0) {
            entity.playSound(BitterSounds.FLAMINGO_HONK.value(), 0.5f, 1.0f);
        }

        BehaviorUtils.setWalkAndLookTargetMemories(helper, entity, 1.0f, CLOSE_ENOUGH_DISTANCE);

        if (helper.blockPosition().distManhattan(entity.blockPosition()) > CLOSE_ENOUGH_DISTANCE) return;
        if (--remainingTime > 0) return;

        BrainUtil.clearMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get());
        BrainUtil.clearMemory(helper, BitterMemoryTypes.INTERACTION_TARGET.get());
        Mood.addMoodlet(entity, Moodlet.HELPED, entity.level().getGameTime());
        StumbleHandler.clearStunned(entity);
    }

    @Override
    protected void stop(SCP1507 entity) {
        BrainUtil.clearMemories(helper, BitterMemoryTypes.INTERACTION_TARGET.get(), MemoryModuleType.LOOK_TARGET,
                MemoryModuleType.WALK_TARGET);
        BrainUtil.clearMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get());

        remainingTime = 0;
        helper = null;
    }

    private boolean needsHelp(SCP1507 entity) {
        return entity.legsAttached() && StumbleHandler.isStumbled(entity);
    }

    private boolean canHelp(SCP1507 entity, LivingEntity helper) {
        return helper instanceof SCP1507
                && helper.isAlive()
                && !StumbleHandler.isStumbled(helper)
                && BrainUtil.canSee(helper, entity);
    }

    private boolean helperMemoryValid(LivingEntity target) {
        return !BrainUtil.hasMemory(target, BitterMemoryTypes.INTERACTION_TARGET.get())
                && !BrainUtil.hasMemory(target, MemoryModuleType.ATTACK_TARGET);
    }

    protected @Nullable LivingEntity findHelper(SCP1507 entity) {
        return BrainUtil.memoryOrDefault(entity, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES, NearestVisibleLivingEntities.empty())
                .findClosest(target -> helperMemoryValid(target) && canHelp(entity, target))
                .orElse(null);
    }
}
