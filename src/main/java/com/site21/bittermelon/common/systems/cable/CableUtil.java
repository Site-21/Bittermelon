package com.site21.bittermelon.common.systems.cable;

import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jetbrains.annotations.Nullable;

public class CableUtil {
    public static @Nullable CableSection getSection(Level level, BlockPos pos) {
        ChunkAccess chunk = level.getChunkAt(pos);
        CableChunk cableChunk = chunk.getExistingDataOrNull(BitterAttachmentTypes.CABLES.get());
        if (cableChunk == null) return null;
        return cableChunk.getSection(pos.getY() >> 4);
    }

    public static boolean hasCable(Level level, BlockPos pos, Direction face, CableSlot slot, CableShape shape) {
        CableSection section = getSection(level, pos);
        if (section == null) return false;
        int sx = pos.getX() & 0xF;
        int sy = pos.getY() & 0xF;
        int sz = pos.getZ() & 0xF;
        return section.hasCable(sx, sy, sz, 0, face, slot, shape);
    }
}
