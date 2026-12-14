package com.site21.bittermelon.client.event;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableSection;
import com.site21.bittermelon.common.systems.cable.CableType;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import static com.site21.bittermelon.init.neoforge.BitterAttachmentTypes.CABLES;

public class CableGeometry {
    public static class Snapshot {

    }

    public static Snapshot createSnapshot(Level level, BlockPos origin) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(origin.getX() >> 4, origin.getZ() >> 4);
        if (chunk == null) return null;

        CableChunk cableChunk = chunk.getExistingDataOrNull(CABLES.get());
        if (cableChunk == null) return null;

        CableSection section = cableChunk.getSection(origin.getY() >> 4);
        if (section == null) return null;

        Int2IntOpenHashMap cables = section.getCables();
        for (var entry : cables.int2IntEntrySet()) {
            int typeId = entry.getIntValue() >>> 9;
            CableType type = CableType.values()[typeId];
            BlockPos pos = CableSection.extractPos(entry.getIntKey(), origin.getX(), origin.getY(), origin.getZ());
            if (level.getBlockState(pos).isSolidRender()) continue;

        }

        return new Snapshot();
    }
}
