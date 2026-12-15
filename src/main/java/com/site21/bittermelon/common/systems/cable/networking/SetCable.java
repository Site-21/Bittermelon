package com.site21.bittermelon.common.systems.cable.networking;

import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetCable(BlockPos pos, Direction face, int edge, int shape) implements CustomPacketPayload {
    public static final Type<SetCable> TYPE = new Type<>(Bittermelon.identifier("set_cable"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final StreamCodec<ByteBuf, SetCable> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetCable::pos,
            Direction.STREAM_CODEC, SetCable::face,
            ByteBufCodecs.VAR_INT, SetCable::edge,
            ByteBufCodecs.VAR_INT, SetCable::shape,
            SetCable::new
    );

    public void handle(IPayloadContext ctx) {
        Level level = ctx.player().level();
        LevelChunk chunk = level.getChunkAt(pos);
        CableChunk cableChunk = chunk.getData(BitterAttachmentTypes.CABLES.get());
        int sectionY = pos.getY() >> 4;
        var section = cableChunk.getOrCreateSection(sectionY);
        int sx = pos.getX() & 0xF;
        int sy = pos.getY() & 0xF;
        int sz = pos.getZ() & 0xF;
        section.set(sx, sy, sz, 0, face, edge, shape, DyeColor.ORANGE, 0);
        cableChunk.markDirty(sectionY);
        chunk.markUnsaved();
        chunk.syncData(BitterAttachmentTypes.CABLES.get());
    }
}
