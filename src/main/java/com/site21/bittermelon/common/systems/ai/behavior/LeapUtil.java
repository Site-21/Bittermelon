package com.site21.bittermelon.common.systems.ai.behavior;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class LeapUtil {
    public static void leap(Entity entity, Vec3 target, float jumpStrength, float verticalJumpStrength, float moveSpeedContribution) {
        Vec3 velocity = new Vec3(target.x - entity.getX(), 0, target.z - entity.getZ());

        if (velocity.lengthSqr() > 1.0E-7)
            velocity = velocity.normalize().scale(jumpStrength).add(entity.getDeltaMovement().scale(moveSpeedContribution));

        entity.setDeltaMovement(velocity.x, verticalJumpStrength, velocity.z);
    }
}
