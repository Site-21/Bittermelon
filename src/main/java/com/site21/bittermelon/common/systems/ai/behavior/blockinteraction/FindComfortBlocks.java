package com.site21.bittermelon.common.systems.ai.behavior.blockinteraction;

import com.site21.bittermelon.common.systems.ai.base.Need;
import com.site21.bittermelon.common.systems.ai.base.Needs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.registry.SBLMemoryTypes;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

public class FindComfortBlocks<BO extends LivingEntity> extends ExtendedBehaviour<BO> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder()
            .hasMemory(SBLMemoryTypes.NEARBY_BLOCKS.get());

    private final Function<BlockState, Integer> comfortScorer;
    private final int minimum;
    private final int maxEffect;

    public FindComfortBlocks(Function<BlockState, Integer> comfortScorer, int minimum, int maxEffect) {
        this.comfortScorer = comfortScorer;
        this.minimum = minimum;
        this.maxEffect = maxEffect;
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected void start(BO entity) {
        List<BlockInWorld> nearbyBlocks = BrainUtil.getMemory(entity, SBLMemoryTypes.NEARBY_BLOCKS.get());
        int score = 0;
        for (BlockInWorld block : nearbyBlocks) {
            score += comfortScorer.apply(block.getState());
        }

        Needs.modifyIfPresent(entity, Need.COMFORT, Math.clamp(score - minimum, -maxEffect, maxEffect));
    }
}
