package com.site21.bittermelon.common.systems.cable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.site21.bittermelon.client.event.CableGeometry;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;

public class CableChunk {
    public static final Codec<CableChunk> CODEC = SectionEntry.CODEC.listOf().xmap(CableChunk::fromEntries, CableChunk::toEntries);
    public static final AttachmentSyncHandler<CableChunk> SYNC_HANDLER;

    private final Int2ObjectOpenHashMap<CableSection> sections = new Int2ObjectOpenHashMap<>();
    private final IntOpenHashSet dirty = new IntOpenHashSet();

    public CableSection getSection(int sectionY) {
        return sections.get(sectionY);
    }

    public CableSection getOrCreateSection(int sectionY) {
        CableSection section = sections.get(sectionY);
        if (section == null) {
            section = new CableSection();
            sections.put(sectionY, section);
        }
        return section;
    }

    public void markDirty(int sectionY) {
        dirty.add(sectionY);
        CableSection section = sections.get(sectionY);
        if (section != null && section.isEmpty()) {
            sections.remove(sectionY);
        }
    }

    private static CableChunk fromEntries(List<SectionEntry> entries) {
        CableChunk data = new CableChunk();
        for (SectionEntry entry : entries) {
            data.sections.put(entry.y(), CableSection.unpack(entry.blocks()));
        }
        return data;
    }

    private java.util.List<SectionEntry> toEntries() {
        List<SectionEntry> entries = new ArrayList<>();
        for (var entry : sections.int2ObjectEntrySet()) {
            entries.add(new SectionEntry(entry.getIntKey(), entry.getValue().pack()));
        }
        return entries;
    }

    private record SectionEntry(int y, int[] blocks) {
        static final Codec<SectionEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("y").forGetter(SectionEntry::y),
                Codec.INT_STREAM.xmap(IntStream::toArray, IntStream::of).fieldOf("blocks").forGetter(SectionEntry::blocks)
        ).apply(instance, SectionEntry::new));
    }

    static {
        SYNC_HANDLER = new AttachmentSyncHandler<>() {
            @Override
            public void write(RegistryFriendlyByteBuf buf, CableChunk attachment, boolean initialSync) {
                IntSet syncSections = initialSync ? attachment.sections.keySet() : attachment.dirty;
                buf.writeVarInt(syncSections.size());
                for (int sectionY : syncSections) {
                    CableSection section = attachment.sections.get(sectionY);
                    buf.writeVarInt(sectionY);
                    buf.writeVarIntArray(section == null ? new int[0] : section.pack());
                }
                if (!initialSync) {
                    attachment.dirty.clear();
                }
            }

            @Override
            public CableChunk read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable CableChunk previousValue) {
                CableChunk data = previousValue != null ? previousValue : new CableChunk();
                IntSet changed = new IntOpenHashSet();
                int count = buf.readVarInt();
                for (int i = 0; i < count; i++) {
                    int sectionY = buf.readVarInt();
                    int[] blocks = buf.readVarIntArray();
                    if (blocks.length == 0) {
                        data.sections.remove(sectionY);
                    } else {
                        data.sections.put(sectionY, CableSection.unpack(blocks));
                    }
                    changed.add(sectionY);
                }
                if (holder instanceof LevelChunk chunk && chunk.getLevel().isClientSide()) {
                    CableGeometry.onSectionsSynced(chunk.getPos(), changed);
                }
                return data;
            }
        };
    }
}
