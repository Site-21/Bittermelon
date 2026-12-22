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
import java.util.function.BiConsumer;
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
    protected BiConsumer<BO, LivingEntity> onInteract = (_, _) -> {};

    protected int interactionTime = -1;
    protected LivingEntity target;
    protected boolean hasBehavior = false;
    protected boolean finished = false;

    public GenericInteraction() {
        noTimeout();
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    public GenericInteraction<BO> speedModifier(ToFloatBiFunction<BO, LivingEntity> speedModifier) {
        this.speedModifier = speedModifier;
        return this;
    }

    public GenericInteraction<BO> closeEnoughDist(ToIntBiFunction<BO, LivingEntity> closeEnoughDist) {
        this.closeEnoughDist = closeEnoughDist;
        return this;
    }

    public GenericInteraction<BO> interactionDuration(ToIntBiFunction<BO, LivingEntity> interactionDuration) {
        this.interactionDuration = interactionDuration;
        return this;
    }

    public GenericInteraction<BO> onInteract(BiConsumer<BO, LivingEntity> onInteract) {
        this.onInteract = onInteract;
        return this;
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
        int duration = interactionDuration.applyAsInt(entity, target);
        finished = false;
        interactionTime = entity.tickCount + duration;
        BrainUtil.setForgettableMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get(), target, duration + 1);
        if (hasBehavior) {
            BrainUtil.setForgettableMemory(target, BitterMemoryTypes.INTERACTION_TARGET.get(), entity, duration + 1);
        }
        BehaviorUtils.lockGazeAndWalkToEachOther(entity, target, speedModifier.applyAsFloat(entity, target),
                closeEnoughDist.applyAsInt(entity, target));
    }

    @Override
    protected boolean shouldKeepRunning(BO entity) {
        return target != null
                && target.isAlive()
                && entity.tickCount <= interactionTime
                && BrainUtil.canSee(entity, target);
    }

    @Override
    protected void tick(BO entity) {
        int closeEnoughDist = this.closeEnoughDist.applyAsInt(entity, target);
        BehaviorUtils.lockGazeAndWalkToEachOther(entity, target, speedModifier.applyAsFloat(entity, target),
                closeEnoughDist);

        if (entity.tickCount != interactionTime) return;

        if (entity.blockPosition().distManhattan(target.blockPosition()) <= closeEnoughDist) {
            BrainUtil.clearMemory(entity, BitterMemoryTypes.INTERACTION_TARGET.get());
            if (hasBehavior) {
                BrainUtil.clearMemory(target, BitterMemoryTypes.INTERACTION_TARGET.get());
            }
            addSocialization(entity, target);
            addSocialization(target, entity);
            onInteract.accept(entity, target);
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
        Map<UUID, Integer> interactionCount = BrainUtil.computeMemoryIfAbsent(entity, BitterMemoryTypes.INTERACTION_COUNT.get(), new HashMap<>());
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