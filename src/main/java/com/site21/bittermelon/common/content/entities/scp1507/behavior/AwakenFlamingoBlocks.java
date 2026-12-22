package com.site21.bittermelon.common.content.entities.scp1507.behavior;

import com.site21.bittermelon.common.content.entities.scp1507.SCP1507;
import com.site21.bittermelon.init.neoforge.BitterBlocks;
import com.site21.bittermelon.init.neoforge.BitterEntities;
import com.site21.bittermelon.init.neoforge.BitterMemoryTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.DelayedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.Set;

import static com.site21.bittermelon.init.neoforge.BitterSounds.FLAMINGO_HONK;

public class AwakenFlamingoBlocks extends DelayedBehaviour<SCP1507> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder()
            .hasMemory(BitterMemoryTypes.AWAKEN_TARGET.get())
            .usesMemories(MemoryModuleType.WALK_TARGET, MemoryModuleType.LOOK_TARGET);
    private BlockPos pos;

    public AwakenFlamingoBlocks() {
        super(120);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, SCP1507 entity) {
        pos = BrainUtil.getMemory(entity, BitterMemoryTypes.AWAKEN_TARGET.get());
        if (pos == null || !level.getBlockState(pos).is(BitterBlocks.PLASTIC_FLAMINGO)) {
            BrainUtil.clearMemory(entity, BitterMemoryTypes.AWAKEN_TARGET.get());
            entity.clearAwakenStart();
            return false;
        }

        if (entity.distanceToSqr(Vec3.atCenterOf(pos)) > 10) {
            if (BrainUtil.hasMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)) {
                BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
                BrainUtil.clearMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
                BrainUtil.clearMemory(entity, BitterMemoryTypes.AWAKEN_TARGET.get());
            } else if (!BrainUtil.hasMemory(entity, MemoryModuleType.WALK_TARGET)) {
                BrainUtil.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(pos, 1, 1));
            }
            entity.clearAwakenStart();
            return false;
        }

        return true;
    }

    @Override
    protected void start(SCP1507 entity) {
        entity.resetAwakenStart();
    }

    @Override
    protected void stop(SCP1507 entity) {
        entity.clearAwakenStart();
    }

    @Override
    protected void tick(SCP1507 entity) {
        if (entity.getRandom().nextFloat() < 0.05f) {
            entity.playSound(FLAMINGO_HONK.value(), 0.2f, entity.getRandom().nextFloat() * 0.2f + 0.8f);
        }
    }

    @Override
    protected void doDelayedAction(SCP1507 entity) {
        if (!entity.level().getBlockState(pos).is(BitterBlocks.PLASTIC_FLAMINGO)) return;

        if (entity.level() instanceof ServerLevel level) {
            float rotation = level.getBlockState(pos).getValue(BlockStateProperties.ROTATION_16) * 22.5f + 180.0f;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            BitterEntities.SCP_1507.get().spawn(level, e -> {
                e.setYRot(rotation);
                e.setYBodyRot(rotation);
                e.setYHeadRot(rotation);
            }, pos, EntitySpawnReason.MOB_SUMMONED, false, false);
        }
    }
}
