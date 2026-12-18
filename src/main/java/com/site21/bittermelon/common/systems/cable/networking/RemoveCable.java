package com.site21.bittermelon.common.systems.cable.networking;

import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableShape;
import com.site21.bittermelon.common.systems.cable.CableSlot;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RemoveCable(BlockPos pos, Direction face, CableSlot slot, CableShape shape) implements CustomPacketPayload {
    public static final Type<RemoveCable> TYPE = new Type<>(Bittermelon.identifier("remove_cable"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final StreamCodec<ByteBuf, RemoveCable> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RemoveCable::pos,
            Direction.STREAM_CODEC, RemoveCable::face,
            CableSlot.STREAM_CODEC, RemoveCable::slot,
            CableShape.STREAM_CODEC, RemoveCable::shape,
            RemoveCable::new
    );

    public void handle(IPayloadContext ctx) {
        Level level = ctx.player().level();
        LevelChunk chunk = level.getChunkAt(pos);
        CableChunk cableChunk = chunk.getExistingDataOrNull(BitterAttachmentTypes.CABLES.get());
        if (cableChunk == null) return;

        int sectionY = pos.getY() >> 4;
        var section = cableChunk.getSection(sectionY);
        if (section == null) return;

        int sx = pos.getX() & 0xF;
        int sy = pos.getY() & 0xF;
        int sz = pos.getZ() & 0xF;
        if (!section.remove(sx, sy, sz, 0, face, slot, shape)) return;
        cableChunk.markDirty(sectionY);
        chunk.markUnsaved();
        chunk.syncData(BitterAttachmentTypes.CABLES.get());
        level.playSound(null, pos, SoundEvents.SHEARS_SNIP, SoundSource.BLOCKS, 1.0f, 1.0f);
    }
}
