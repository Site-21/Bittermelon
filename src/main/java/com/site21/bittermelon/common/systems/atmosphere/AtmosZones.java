package com.site21.bittermelon.common.systems.atmosphere;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.substance.SubstanceStack;
import com.site21.bittermelon.util.SubstanceUtil;
import it.unimi.dsi.fastutil.ints.*;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

public class AtmosZones extends SavedData {
    public static final SavedDataType<AtmosZones> TYPE;
    private static final float CONTACT_WEIGHT = 60f;
    private static final float FLOW_RATE = 0.01f;
    private static final float MERGE_TOLERANCE = 0.02f;

    private final Int2ObjectMap<AtmosZone> zones = new Int2ObjectOpenHashMap<>();
    private int nextId;
    private final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
    private final Long2ObjectMap<int[]> edges = new Long2ObjectOpenHashMap<>();
    private final Long2IntOpenHashMap contacts = new Long2IntOpenHashMap();
    private final Int2IntMap aliases = new Int2IntOpenHashMap();

    public AtmosZones(Int2ObjectMap<AtmosZone> zones, int nextId, LongStream pending, Map<Long, int[]> edges,
                      Map<Integer, Integer> aliases) {
        this.zones.putAll(zones);
        this.nextId = nextId;
        pending.forEach(this.pending::add);
        this.edges.putAll(edges);
        this.aliases.putAll(aliases);
    }

    public AtmosZones() {
        this(new Int2ObjectOpenHashMap<>(), 1, LongStream.empty(), new HashMap<>(), new HashMap<>());
    }

    public static AtmosZones get(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.getDataStorage().computeIfAbsent(TYPE);
        }
        throw new IllegalStateException("AtmosZones can only be accessed on the server side.");
    }

    public void tick(ServerLevel level) {
        int processed = 0;
        boolean dirty = false;
        // 64 is arbitrary, maybe replace it with a time limit or something
        while (!pending.isEmpty() && processed < 64) {
            BlockPos pos = BlockPos.of(pending.removeFirstLong());
            AtmosHandler.updateAtmosphere(level, pos);
            processed++;
            dirty = true;
        }

        if (level.getGameTime() % 20 == 0) {
            dirty |= processEdges();
        }

        if (dirty) {
            setDirty();
        }
    }

    public boolean processEdges() {
        // Gas flows from the higher pressure zone to the lower pressure zone, proportional to the difference in
        // pressure and the number of blocks in contact between the two zones. If the difference in pressure is
        // small enough, the two zones will merge into one zone.

        boolean changed = false;
        List<int[]> merges = new ArrayList<>();

        var it = contacts.long2IntEntrySet().fastIterator();
        while (it.hasNext()) {
            var entry = it.next();
            long key = entry.getLongKey();
            float contactBlocks = entry.getIntValue() / CONTACT_WEIGHT;

            AtmosZone zoneA = zones.get(lo(key));
            AtmosZone zoneB = zones.get(hi(key));
            if (zoneA == null || zoneB == null) {
                it.remove();
                continue;
            }

            float pressureA = zoneA.getPressure();
            float pressureB = zoneB.getPressure();
            boolean aIsHigher = pressureA >= pressureB;

            AtmosZone high = aIsHigher ? zoneA : zoneB;
            AtmosZone low = aIsHigher ? zoneB : zoneA;
            float highPressure = Math.max(pressureA, pressureB);
            float difference = Math.abs(pressureA - pressureB);

            if (difference <= highPressure * MERGE_TOLERANCE) {
                merges.add(new int[]{low.getId(), high.getId()});
                continue;
            }

            int moveVolume = Math.max(1, Math.round(difference * contactBlocks * FLOW_RATE));
            List<SubstanceStack> gases = SubstanceUtil.spreadSubstancesByVolume(
                    high.getGases(),
                    high.getBlocks(),
                    moveVolume
            );
            if (gases.isEmpty()) continue; // TODO: Maybe dissolve zone?

            low.addGases(gases);
            high.removeGases(gases);
            changed = true;
        }

        for (int[] merge : merges) {
            AtmosZone from = getZone(merge[0]);
            AtmosZone to = getZone(merge[1]);
            // It's possible that one of the zones already merged into another zone
            if (from == null || to == null || from == to) continue;
            shallowMerge(from, to);
            changed = true;
        }

        return changed;
    }

    public void addPending(BlockPos pos) {
        pending.add(pos.asLong());
        setDirty();
    }

    public Map<Integer, AtmosZone> getZones() {
        return zones;
    }

    private int resolve(int id) {
        int root = id;

        while (aliases.containsKey(root)) {
            root = aliases.get(root);
        }

        // Compresses the alias chain
        while (id != root) {
            int next = aliases.get(id);
            aliases.put(id, root);
            id = next;
        }

        return root;
    }

    public AtmosZone getZone(int id) {
        return zones.get(resolve(id));
    }

    public void addAtmosInstance(AtmosZone instance) {
        zones.put(instance.getId(), instance);
    }

    public int getNextId() {
        return nextId++;
    }

    public void removeZone(int id) {
        zones.remove(id);
    }

    public void addEdge(BlockPos pos, int... zoneIds) {
        long posLong = pos.asLong();
        int[] old = edges.remove(posLong);
        if (old != null) {
            removeContacts(old);
        }

        int[] distinct = Arrays.stream(zoneIds).distinct().toArray();
        if (distinct.length >= 2) {
            edges.put(pos.asLong(), distinct);
            addContacts(distinct);
        }
    }

    public void removeEdge(BlockPos pos) {
        int[] old = edges.remove(pos.asLong());
        if (old != null) {
            removeContacts(old);
        }
    }

    private void addContacts(int[] ids) {
        updateContacts(ids, 1);
    }

    private void removeContacts(int[] ids) {
        updateContacts(ids, -1);
    }

    private void updateContacts(int[] ids, int sign) {
        // Without this split, an edge with more than 2 zones would count as multiple blocks of contact
        // This would let gas flow through it faster than a normal edge
        int delta = sign * (60 / (ids.length - 1));
        for (int i = 0; i < ids.length; i++) {
            for (int j = i + 1; j < ids.length; j++) {
                int a = resolve(ids[i]);
                int b = resolve(ids[j]);
                if (a == b) continue;
                long key = pairKey(a, b);
                if (contacts.addTo(key, delta) + delta <= 0) {
                    contacts.remove(key);
                }
            }
        }
    }

    public void shallowMerge(AtmosZone from, AtmosZone to) {
        // When zones merge, the id of the merged zone points to the id of the zone it merged into
        // This lets us do the more expensive flood fill later instead of on every merge

        int fromId = from.getId();
        int toId = to.getId();
        aliases.put(fromId, toId);
        to.addGases(from.getGases());
        to.addBlocks(from.getBlocks());
        zones.remove(fromId);

        // Update contacts of the zone being merged to point to the zone being merged into
        Long2IntOpenHashMap moved = new Long2IntOpenHashMap();
        var it = contacts.long2IntEntrySet().fastIterator();
        while (it.hasNext()) {
            var entry = it.next();
            long key = entry.getLongKey();
            int count = entry.getIntValue();

            int lo = lo(key);
            int hi = hi(key);
            if (lo != fromId && hi != fromId) continue; // Not the merged zone

            it.remove();

            int other = (lo == fromId) ? hi : lo;
            if (other == toId) continue; // Skip if the other zone is the one we merged into

            moved.addTo(pairKey(toId, other), count);
        }

        for (var entry : moved.long2IntEntrySet()) {
            contacts.addTo(entry.getLongKey(), entry.getIntValue());
        }

        // TODO: Flood fill the blocks of the from zone to the to zone
    }

    private static AtmosZones fromList(List<AtmosZone> list, int nextId, LongStream pending, Map<Long, int[]> edges,
                                       Map<Integer, Integer> aliases) {
        Int2ObjectMap<AtmosZone> map = new Int2ObjectOpenHashMap<>();
        for (AtmosZone zone : list) {
            map.put(zone.getId(), zone);
        }
        return new AtmosZones(map, nextId, pending, edges, aliases);
    }

    private static long pairKey(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return ((long) lo << 32) | (hi & 0xFFFFFFFFL);
    }

    private static int lo(long key) {
        return (int) (key >>> 32);
    }

    private static int hi(long key) {
        return (int) key;
    }

    // TODO: Serialize aliases and edges
    static {
        Codec<Long> LONG_STRING = Codec.stringResolver(i -> Long.toString(i, 10), Long::parseLong);
        Codec<Integer> INT_STRING = Codec.stringResolver(i -> Integer.toString(i, 10), Integer::parseInt);
        Codec<int[]> INT_ARRAY = Codec.INT_STREAM.xmap(IntStream::toArray, Arrays::stream);

        TYPE = new SavedDataType<>(
                Bittermelon.identifier("atmos_zones"),
                AtmosZones::new,
                RecordCodecBuilder.create(instance -> instance.group(
                        AtmosZone.CODEC.listOf()
                                .fieldOf("zones")
                                .forGetter(data -> List.copyOf(data.zones.values())),
                        Codec.INT
                                .fieldOf("next_id")
                                .forGetter(data -> data.nextId),
                        Codec.LONG_STREAM
                                .fieldOf("pending")
                                .forGetter(data-> data.pending.longStream()),
                        Codec.unboundedMap(LONG_STRING, INT_ARRAY)
                                .fieldOf("edges")
                                .forGetter(data -> new HashMap<>(data.edges)),
                        Codec.unboundedMap(INT_STRING, Codec.INT)
                                .fieldOf("aliases")
                                .forGetter(data -> new HashMap<>(data.aliases))
                ).apply(instance, AtmosZones::fromList)));
    }
}
