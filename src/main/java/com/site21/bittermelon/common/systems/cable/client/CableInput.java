package com.site21.bittermelon.common.systems.cable.client;

import com.site21.bittermelon.common.systems.cable.networking.SetCable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class CableInput {
    public static void placeCable() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (!(mc.hitResult instanceof BlockHitResult hit) || player == null) return;
        Direction direction = hit.getDirection();
        BlockPos pos = hit.getBlockPos().relative(direction);
        Vec3 lookVec = player.getLookAngle();
        Direction placeDirection = player.getNearestViewDirection();
        Vec3 clickPos = hit.getLocation();
        Direction edgeDir = Direction.DOWN;
        double xDiff = clickPos.x() - pos.getX();
        if (xDiff < 0.25) {
            edgeDir = Direction.WEST;
        } else if (xDiff > 0.75) {
            edgeDir = Direction.EAST;
        } else {
            double zDiff = clickPos.z() - pos.getZ();
            if (zDiff < 0.25) {
                edgeDir = Direction.NORTH;
            } else if (zDiff > 0.75) {
                edgeDir = Direction.SOUTH;
            }
        }

        int edge = switch (edgeDir) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> -1;
        };
        int shape = edge >= 0 ? 0xC : placeDirection.getAxis() == Direction.Axis.X ? 0xC : 0x3;
        ClientPacketDistributor.sendToServer(new SetCable(pos, direction.getOpposite(), edge, shape));
    }
}
