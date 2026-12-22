package com.site21.bittermelon.common.systems.ai.behavior.blockinteraction;

import com.site21.bittermelon.common.systems.ai.behavior.LeapUtil;
import com.site21.bittermelon.common.systems.blockdamage.BlockDamageUtil;
import com.site21.bittermelon.init.neoforge.BitterMemoryTypes;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.ToIntFunction;

public class LeapAndHurtBlock<E extends Mob> extends DelayedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder()
            .hasMemory(BitterMemoryTypes.BREAK_TARGET.get())
            .noMemory(MemoryModuleType.ATTACK_COOLING_DOWN);

    protected BiFunction<E, BlockPos, Float> verticalJumpStrength = (_, _) -> 0.3f;
    protected BiFunction<E, BlockPos, Float> jumpStrength = (_, _) -> 0.4f;
    protected BiFunction<E, BlockPos, Float> moveSpeedContribution = (_, _) -> 0.2f;
    protected ToIntFunction<E> breakInterval = _ -> 120;
    private BlockPos breakTarget = null;

    public LeapAndHurtBlock(int delayTicks) {
        super(delayTicks);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected void start(@NotNull E entity) {
        breakTarget = BrainUtil.getMemory(entity, BitterMemoryTypes.BREAK_TARGET.get());
        entity.lookAt(EntityAnchorArgument.Anchor.EYES, breakTarget.getCenter());
    }

    @Override
    protected void doDelayedAction(E entity) {
        BrainUtil.setForgettableMemory(entity, MemoryModuleType.ATTACK_COOLING_DOWN, true, breakInterval.applyAsInt(entity));
        LeapUtil.leap(entity, Vec3.atBottomCenterOf(breakTarget), jumpStrength.apply(entity, breakTarget),
                verticalJumpStrength.apply(entity, breakTarget), moveSpeedContribution.apply(entity, breakTarget));
    }

    @Override
    protected void stop(@NotNull E entity) {
        Level level = entity.level();
        BlockState state = level.getBlockState(breakTarget);

        int damage = (int) entity.getAttributeValue(Attributes.ATTACK_DAMAGE);
        BlockDamageUtil.addDamage(level, breakTarget, damage);

        BrainUtil.clearMemory(entity, BitterMemoryTypes.BREAK_TARGET.get());

        if (level.getBlockState(breakTarget) == state) {
            level.playSound(null, breakTarget, state.getSoundType().getBreakSound(), entity.getSoundSource(),
                    1.0f, entity.getRandom().nextFloat() * 0.4f + 0.8f);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, breakTarget, Block.getId(state));
        }
    }
}
