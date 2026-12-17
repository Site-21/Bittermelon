package com.site21.bittermelon.common.systems.cable.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.math.OctahedralGroup;
import com.mojang.math.Quadrant;
import com.site21.bittermelon.client.event.ClientSetup;
import com.site21.bittermelon.common.systems.cable.CableStyle;
import com.site21.bittermelon.common.systems.cable.CableType;
import com.site21.bittermelon.common.systems.cable.CableUtil;
import com.site21.bittermelon.common.systems.cable.networking.ModifyCable;
import com.site21.bittermelon.common.systems.cable.networking.RemoveCable;
import com.site21.bittermelon.init.neoforge.BitterDataComponents;
import com.site21.bittermelon.init.neoforge.BitterItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import static com.site21.bittermelon.common.systems.cable.client.CableRenderer.*;

public class CableInput {
    public static final OctahedralGroup[] FACE_ROTATIONS = {
            OctahedralGroup.IDENTITY,
            OctahedralGroup.BLOCK_ROT_X_180,
            OctahedralGroup.BLOCK_ROT_X_270,
            OctahedralGroup.BLOCK_ROT_X_90,
            Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R90),
            Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R270)
    };

    public record Placement(BlockPos pos, Direction face, int edge, int shape) {
    }

    public static void handleInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (!(mc.hitResult instanceof BlockHitResult hit) || player == null || mc.hitResult.getType() != HitResult.Type.BLOCK)
            return;

        ItemStack held = player.getMainHandItem();
        Placement placement = detectPlacement(hit, player.isShiftKeyDown());

        if (held.is(BitterItems.WIRE_CUTTERS)) {
            event.setCanceled(true);
            ClientPacketDistributor.sendToServer(new RemoveCable(placement.pos(), placement.face(), placement.edge(), placement.shape()));
        } else if (held.has(BitterDataComponents.CABLE_INFO)) {
            event.setCanceled(true);
            CableInfo info = held.getOrDefault(BitterDataComponents.CABLE_INFO, new CableInfo(CableType.SMALL, CableStyle.BLACK));
            ClientPacketDistributor.sendToServer(new ModifyCable(placement.pos(), placement.face(), placement.edge(),
                    placement.shape(), info.style(), info.type()));
        }
    }

    public static Placement detectPlacement(BlockHitResult hit, boolean holdingShift) {
        Direction direction = holdingShift ? hit.getDirection().getOpposite() : hit.getDirection();
        BlockPos pos = holdingShift ? hit.getBlockPos() : hit.getBlockPos().relative(direction);
        Direction edgeDir = Direction.DOWN;

        boolean right = false;

        Direction face = direction.getOpposite();
        Vec3 rel = hit.getLocation().subtract(pos.getCenter());
        Vector3f local = FACE_ROTATIONS[face.ordinal()].inverse().transformation()
                .transform(new Vector3f((float) rel.x, (float) rel.y, (float) rel.z));
        double xDiff = local.x() + 0.5;
        double zDiff = local.z() + 0.5;

        float margin = 0.25f;

        double west = xDiff;
        double east = 1 - xDiff;
        double north = zDiff;
        double south = 1 - zDiff;
        double nearest = Math.min(Math.min(west, east), Math.min(north, south));
        double along = nearest == west || nearest == east ? zDiff : xDiff;
        if (nearest < margin && Math.abs(along - 0.5) > 0.1) {
            if (nearest == west) {
                edgeDir = Direction.WEST;
                right = zDiff < 0.5;
            } else if (nearest == east) {
                edgeDir = Direction.EAST;
                right = zDiff > 0.5;
            } else if (nearest == north) {
                edgeDir = Direction.NORTH;
                right = xDiff > 0.5;
            } else {
                edgeDir = Direction.SOUTH;
                right = xDiff < 0.5;
            }
        }

        int edge = switch (edgeDir) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> -1;
        };
        int segment = right ? 0b0100 : 0b1000;
        int shape;

        if (edge >= 0) {
            shape = segment;
        } else {
            if (nearest == west) {
                shape = 0b1000;
            } else if (nearest == east) {
                shape = 0b0100;
            } else if (nearest == north) {
                shape = 0b0010;
            } else {
                shape = 0b0001;
            }
        }

        return new Placement(pos, face, edge, shape);
    }

    public static CablePlacementRenderState getPlacementState(@Nullable CablePlacementRenderState previous) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return null;
        ItemStack held = player.getMainHandItem();
        if (!held.is(BitterItems.WIRE.get()) && !held.has(BitterDataComponents.CABLE_INFO)) return null;
        if (!(mc.hitResult instanceof BlockHitResult hit) || mc.hitResult.getType() != HitResult.Type.BLOCK)
            return null;
        Placement placement = detectPlacement(hit, player.isShiftKeyDown());

        CableInfo info = held.getOrDefault(BitterDataComponents.CABLE_INFO, new CableInfo(CableType.SMALL, CableStyle.BLACK));
        CableType type = info.type();
        CableStyle style = info.style();

        if (held.is(BitterItems.WIRE_CUTTERS)) {
            if (!CableUtil.hasCable(mc.level, placement.pos(), placement.face(), placement.edge(), placement.shape())) {
                return null;
            }
        }

        if (previous != null
                && previous.pos.equals(placement.pos())
                && previous.slot == placement.shape()
                && previous.type == type
                && previous.style == style
        ) {
            return previous;
        }

        CablePlacementRenderState state = new CablePlacementRenderState();
        state.slot = placement.shape();
        state.pos = placement.pos();
        state.type = type;
        state.style = style;

        CableModels models = Minecraft.getInstance().getModelManager().getStandaloneModel(ClientSetup.CABLE_KEY);
        if (models == null) return null;
        state.parts = buildCulledParts(models, type, style, placement.face(), getGrid(placement.edge(), placement.shape()));
        return state;
    }

    public static void renderCablePlacement(LevelRenderState levelState, SubmitNodeCollector collector, PoseStack poseStack) {
        CablePlacementRenderState state = levelState.getRenderData(ClientSetup.CABLE_PLACEMENT);
        if (state == null || state.parts == null) return;
        BlockPos pos = state.pos;
        Vec3 cameraPos = levelState.cameraRenderState.pos;
        poseStack.pushPose();
        poseStack.scale(0.999f, 0.999f, 0.999f);
        poseStack.translate(pos.getX() - cameraPos.x, pos.getY() - cameraPos.y, pos.getZ() - cameraPos.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.translucentMovingBlock(), (pose, buffer) -> {
            QuadInstance instance = new QuadInstance();
            instance.setColor(0x55FFFFFF);
            for (QuadCollection part : state.parts) {
                for (BakedQuad quad : part.getAll()) {
                    buffer.putBakedQuad(pose, quad, instance);
                }
            }
        });
        poseStack.popPose();
    }
}
