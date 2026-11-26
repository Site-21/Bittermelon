package com.site21.bittermelon.common.systems.atmosphere.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.site21.bittermelon.Bittermelon;
import com.site21.bittermelon.common.systems.atmosphere.AtmosHandler;
import com.site21.bittermelon.common.systems.atmosphere.AtmosZone;
import com.site21.bittermelon.common.systems.substance.SubstanceStack;
import com.site21.bittermelon.util.SubstanceUtil;
import it.unimi.dsi.fastutil.ints.*;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

public class AtmosZones extends SavedData {
    public static final SavedDataType<AtmosZones> TYPE;
    private final Int2ObjectMap<AtmosZone> zones = new Int2ObjectOpenHashMap<>();
    private int nextId;
    private final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
    // TODO: Maybe store zone pairs as key and store block count rather than having an edge for every block
    private final Long2ObjectMap<IntList> edges = new Long2ObjectOpenHashMap<>();
    private final Int2IntMap aliases = new Int2IntOpenHashMap();

    public AtmosZones(Int2ObjectMap<AtmosZone> zones, int nextId) {
        this.zones.putAll(zones);
        this.nextId = nextId;
    }

    public AtmosZones() {
        this(new Int2ObjectOpenHashMap<>(), 1);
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
        while (!pending.isEmpty() && processed < 64) {
            BlockPos pos = BlockPos.of(pending.removeFirstLong());
            AtmosHandler.updateAtmosphere(level, pos);
            processed++;
            dirty = true;
        }

        if (level.getGameTime() % 20 == 0) {
            dirty = processEdges();
        }

        if (dirty) {
            setDirty();
        }
    }

    public boolean processEdges() {
        var it = edges.values().iterator();
        while (it.hasNext()) {
            IntList edge = it.next();
            List<AtmosZone> zones = new ArrayList<>(edge.size());
            for (int i = 0; i < edge.size(); i++) {
                AtmosZone zone = getZone(edge.getInt(i));
                // Cleans up merged zones that are still in the edge list
                if (zone != null && !zones.contains(zone)) zones.add(zone);
            }

            if (zones.size() < 2) {
                it.remove();
                continue;
            }

            AtmosZone mostPressureZone = zones.getFirst();
            float highestPressure = Float.NEGATIVE_INFINITY;
            float[] pressures = new float[zones.size()];

            for (int i = 0; i < zones.size(); i++) {
                AtmosZone zone = zones.get(i);
                pressures[i] = zone.getPressure();
                if (pressures[i] > highestPressure) {
                    mostPressureZone = zone;
                    highestPressure = pressures[i];
                }
            }

            for (int i = 0; i < zones.size(); i++) {
                AtmosZone zone = zones.get(i);
                if (zone != mostPressureZone) {
                    float pressureDifference = highestPressure - pressures[i];
                    if (pressureDifference > 0) {
                        int moveVolume = Math.round(pressureDifference * 0.01f);
                        if (moveVolume <= 0) {
                            shallowMerge(zone, mostPressureZone);
                            continue;
                        }

                        List<SubstanceStack> gases = SubstanceUtil.spreadSubstancesByVolume(
                                mostPressureZone.getGases(),
                                mostPressureZone.getBlocks(),
                                moveVolume
                        );
                        if (gases.isEmpty()) continue; // TODO: Maybe dissolve zone?

                        zone.addGases(gases);
                        mostPressureZone.removeGases(gases);
                    }
                }
            }

        }

        return true;
    }

    public void addPending(BlockPos pos) {
        pending.add(pos.asLong());
    }

    public Map<Integer, AtmosZone> getZones() {
        return zones;
    }

    public AtmosZone getZone(int id) {
        return zones.get(aliases.getOrDefault(id, id));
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
        edges.put(pos.asLong(), IntList.of(zoneIds));
    }

    public void addEdge(BlockPos pos, IntList zoneIds) {
        edges.put(pos.asLong(), zoneIds);
    }

    public void shallowMerge(AtmosZone from, AtmosZone to) {
        aliases.put(from.getId(), to.getId());
        to.addGases(from.getGases());
        to.addBlocks(from.getBlocks());
        zones.remove(from.getId());
        // TODO: Flood fill the blocks of the from zone to the to zone
    }

    private static AtmosZones fromList(List<AtmosZone> list, int nextId) {
        Int2ObjectMap<AtmosZone> map = new Int2ObjectOpenHashMap<>();
        for (AtmosZone zone : list) {
            map.put(zone.getId(), zone);
        }
        return new AtmosZones(map, nextId);
    }

    static {
        TYPE = new SavedDataType<>(
                Bittermelon.identifier("atmos_zones"),
                AtmosZones::new,
                RecordCodecBuilder.create(instance -> instance.group(
                        AtmosZone.CODEC.listOf()
                                .fieldOf("zones")
                                .forGetter(data -> List.copyOf(data.zones.values())),
                        Codec.INT
                                .fieldOf("next_id")
                                .forGetter(data -> data.nextId)
                ).apply(instance, AtmosZones::fromList)));
    }
}
