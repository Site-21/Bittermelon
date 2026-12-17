package com.site21.bittermelon.common.systems.cable.networking;

import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.cable.CableChunk;
import com.site21.bittermelon.common.systems.cable.CableType;
import com.site21.bittermelon.common.systems.cable.client.CableStyle;
import com.site21.bittermelon.init.neoforge.BitterAttachmentTypes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ModifyCable(BlockPos pos, Direction face, int edge, int shape, CableStyle style, CableType cableType) implements CustomPacketPayload {
    public static final Type<ModifyCable> TYPE = new Type<>(Bittermelon.identifier("set_cable"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final StreamCodec<ByteBuf, ModifyCable> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ModifyCable::pos,
            Direction.STREAM_CODEC, ModifyCable::face,
            ByteBufCodecs.VAR_INT, ModifyCable::edge,
            ByteBufCodecs.VAR_INT, ModifyCable::shape,
            CableStyle.STREAM_CODEC, ModifyCable::style,
            CableType.STREAM_CODEC, ModifyCable::cableType,
            ModifyCable::new
    );

    public void handle(IPayloadContext ctx) {
        // TODO: Check for preexisting cable
        Level level = ctx.player().level();
        LevelChunk chunk = level.getChunkAt(pos);
        CableChunk cableChunk = chunk.getData(BitterAttachmentTypes.CABLES.get());
        int sectionY = pos.getY() >> 4;
        var section = cableChunk.getOrCreateSection(sectionY);
        int sx = pos.getX() & 0xF;
        int sy = pos.getY() & 0xF;
        int sz = pos.getZ() & 0xF;
        if (!section.isFree(sx, sy, sz, 0, face, edge, shape, style, cableType)) return;
        section.modify(sx, sy, sz, 0, face, edge, shape, style, cableType);
        cableChunk.markDirty(sectionY);
        chunk.markUnsaved();
        chunk.syncData(BitterAttachmentTypes.CABLES.get());
        level.playSound(null, pos, SoundEvents.PACKED_MUD_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
    }
}
