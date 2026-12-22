package com.site21.bittermelon.common.systems.ai.behavior.social;

import com.site21.bittermelon.common.systems.ai.base.Need;
import com.site21.bittermelon.common.systems.ai.base.Needs;
import com.site21.bittermelon.init.neoforge.BitterMemoryTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.interfaces.ToFloatBiFunction;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.ToIntBiFunction;

public class GenericInteraction<BO extends LivingEntity> extends ExtendedBehaviour<BO> {
    protected static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(5)
            .hasMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES)
            .usesMemory(MemoryModuleType.LOOK_TARGET)
            .usesMemory(MemoryModuleType.WALK_TARGET)
            .usesMemory(BitterMemoryTypes.INTERACTION_COUNT.get())
            .noMemory(BitterMemoryTypes.INTERACTION_TARGET.get());
    private static final int FAIL_PENALTY = -50;

    protected ToFloatBiFunction<BO, LivingEntity> speedModifier = (_, _) -> 1.0f;
    protected ToIntBiFunction<BO, LivingEntity> closeEnoughDist = (_, _) -> 2;
    protected ToIntBiFunction<BO, LivingEntity> interactionDuration = (entity, _) -> entity.getRandom().nextInt(60, 110);
    protected BiPredicate<BO, LivingEntity> validTarget = (_, target) -> !alreadyInteracting(target);
    protected Comparator<?> scorer;

    protected int interactionTime = -1;
    protected LivingEntity target;
    protected boolean hasBehavior = false;
    protected boolean finished = false;

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, BO entity) {
        if (alreadyInteracting(entity)) return false;

        target = findTarget(entity);
        return target != null;
    }

    @Override
    protected void start(BO entity) {
        hasBehavior = !target.getBrain().isBrainDead();
        interactionTime = entity.tickCount + interactionDuration.applyAsInt(entity, target);
        BrainUtil.setMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get(), target);
        if (hasBehavior) {
            BrainUtil.setMemory(target, BitterMemoryTypes.INTERACTION_TARGET.get(), entity);
        }
        BehaviorUtils.lockGazeAndWalkToEachOther(entity, target, speedModifier.applyAsFloat(entity, target),
                closeEnoughDist.applyAsInt(entity, target));
    }

    @Override
    protected boolean shouldKeepRunning(BO entity) {
        return target != null
                && target.isAlive()
                && entity.tickCount <= interactionTime
                && BrainUtil.canSee(entity, target)
                && validTarget.test(entity, target);
    }

    @Override
    protected void tick(BO entity) {
        int closeEnoughDist = this.closeEnoughDist.applyAsInt(entity, target);
        BehaviorUtils.lockGazeAndWalkToEachOther(entity, target, speedModifier.applyAsFloat(entity, target),
                this.closeEnoughDist.applyAsInt(entity, target));

        if (entity.tickCount != interactionTime) return;

        if (entity.distanceToSqr(target) <= closeEnoughDist * closeEnoughDist) {
            BrainUtil.clearMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get());
            if (hasBehavior) {
                BrainUtil.clearMemory(target, BitterMemoryTypes.INTERACTION_TARGET.get());
            }
            addSocialization(entity, target);
            addSocialization(target, entity);
            finished = true;
        }
    }

    @Override
    protected void stop(BO entity) {
        BrainUtil.clearMemories(entity, BitterMemoryTypes.INTERACTION_TARGET.get(), MemoryModuleType.LOOK_TARGET,
                MemoryModuleType.WALK_TARGET);

        if (target != null && hasBehavior) {
            BrainUtil.clearMemories(target, BitterMemoryTypes.INTERACTION_TARGET.get(), MemoryModuleType.LOOK_TARGET,
                    MemoryModuleType.WALK_TARGET);
        }

        if (!finished) {
            Needs.modifyIfPresent(entity, Need.SOCIALIZATION, FAIL_PENALTY);
            if (target != null) Needs.modifyIfPresent(target, Need.SOCIALIZATION, FAIL_PENALTY);
        }

        interactionTime = -1;
        target = null;
    }

    protected boolean alreadyInteracting(LivingEntity entity) {
        return BrainUtil.hasMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get());
    }

    protected void addSocialization(LivingEntity entity, LivingEntity target) {
        if (!Needs.hasNeed(entity, Need.SOCIALIZATION)) return;
        Map<UUID, Integer> interactionCount = BrainUtil.memoryOrDefault(entity, BitterMemoryTypes.INTERACTION_COUNT.get(), new HashMap<>());
        int score = 100 - 10 * (interactionCount.merge(target.getUUID(), 1, Integer::sum) - 1);
        if (score <= 0) return;
        Needs.modify(entity, Need.SOCIALIZATION, score);
    }

    protected @Nullable LivingEntity findTarget(BO entity) {
        Map<UUID, Integer> interactionCount = BrainUtil.memoryOrDefault(entity, BitterMemoryTypes.INTERACTION_COUNT.get(), new HashMap<>());
        return BrainUtil.memoryOrDefault(entity, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES, NearestVisibleLivingEntities.empty())
                .find(target -> validTarget.test(entity, target))
                .min(Comparator.comparingInt(target -> interactionCount.getOrDefault(target.getUUID(), 0)))
                .orElse(null);
    }
}