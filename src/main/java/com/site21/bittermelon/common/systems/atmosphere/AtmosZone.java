package com.site21.bittermelon.common.systems.atmosphere;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.site21.bittermelon.common.systems.substance.Substance;
import com.site21.bittermelon.common.systems.substance.SubstanceStack;
import com.site21.bittermelon.util.SubstanceUtil;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.*;

import static com.site21.bittermelon.util.SubstanceUtil.GAS_CONSTANT;

public class AtmosZone {
    public static final Codec<AtmosZone> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("id").forGetter(AtmosZone::getId),
            Codec.FLOAT.fieldOf("temperature").forGetter(AtmosZone::getTemperature),
            SubstanceStack.CODEC.listOf().fieldOf("gases").forGetter(AtmosZone::getGases),
            Codec.INT.fieldOf("blocks").forGetter(AtmosZone::getBlocks)
    ).apply(instance, AtmosZone::new));

    private final int id;
    private final List<SubstanceStack> gases;
    private float temperature; // Kelvin
    private int blocks;
    private final Long2ObjectMap<Cell> cells = new Long2ObjectOpenHashMap<>();
    static final int[][] FACES = {{1,0,0},{0,1,0},{0,0,1}};

    public AtmosZone(int id, float initialTemp, List<SubstanceStack> initialGasses, int blocks) {
        this.id = id;
        this.gases = new ArrayList<>(initialGasses);
        this.temperature = initialTemp;
        this.blocks = blocks;
    }

    public AtmosZone(int id, float initialTemp, List<SubstanceStack> initialGasses) {
        this(id, initialTemp, initialGasses, 0);
    }

    public AtmosZone(int id, int blocks) {
        this(id, 293.15f, new ArrayList<>(), blocks);
    }

    public float getTemperature() {
        return temperature;
    }

    public List<SubstanceStack> getGases() {
        return gases;
    }

    /**
     * Calculates the pressure of the atmosphere instance using the ideal gas law.
     *
     * @return The pressure in kPa.
     */
    public float getPressure() {
        if (blocks == 0) return 0;
        return SubstanceUtil.getTotalAmount(gases) * GAS_CONSTANT * temperature / (blocks * 1000);
    }

    public int getId() {
        return id;
    }

    public void addBlock() {
        blocks++;
    }

    public void addBlocks(int count) {
        blocks += count;
    }

    public void removeBlock() {
        blocks--;
    }

    public void removeBlocks(int count) {
        blocks -= count;
    }

    /**
     * Gets the set of blocks associated with this atmosphere instance.
     *
     * @return A LongSet of packed block positions.
     */
    public int getBlocks() {
        return blocks;
    }

    /**
     * Sets the temperature of this atmosphere instance and notifies all clients of the change.
     *
     * @param temperature The new temperature in Kelvin.
     * @param level       The level in which the temperature is being set.
     */
    public void setTemperature(float temperature, @NotNull Level level) {
        this.temperature = temperature;
    }

    public void setGases(List<SubstanceStack> gases) {
        this.gases.clear();
        this.gases.addAll(gases);
    }

    public void multiplyGases(float factor) {
        Iterator<SubstanceStack> it = gases.iterator();
        while (it.hasNext()) {
            SubstanceStack stack = it.next();
            int newAmount = Math.round(stack.getAmount() * factor);
            if (newAmount <= 0) {
                it.remove();
            } else {
                stack.setAmount(newAmount);
            }
        }
    }

    public void addGasAt(SubstanceStack gas, BlockPos pos) {
        addGas(gas);
        Cell cell = cells.get(cellKey(pos));
        if (cell != null) {
            cell.moles.addTo(gas.getSubstance(), gas.getAmount());
        }
    }

    public void buildCells(LongOpenHashSet blocks) {
        var it = blocks.iterator();
        while (it.hasNext()) {
            long p = it.nextLong();
            BlockPos pos = BlockPos.of(p);
            long key = cellKey(pos);
            Cell cell = cells.computeIfAbsent(key, _ -> new Cell());
            cell.addBlock();
            cell.addPosition(pos);
        }
    }

    /**
     * Updates the amount of a specific gas in this atmosphere instance, adding it if not present.
     * Notifies all clients of the change.
     *
     * @param gas   The SubstanceStack representing the gas to update.
     */
    public void addGas(SubstanceStack gas) {
        for (SubstanceStack stack : gases) {
            if (stack.canMergeWith(gas)) {
                stack.modifyAmount(gas.getAmount());
                return;
            }
        }

        gases.add(gas.copy());
    }

    public void addGases(List<SubstanceStack> newGases) {
        for (SubstanceStack newGas : newGases) {
            addGas(newGas);
        }
    }

    public void removeGas(SubstanceStack gas) {
        Iterator<SubstanceStack> it = gases.iterator();
        while (it.hasNext()) {
            SubstanceStack stack = it.next();
            if (stack.canMergeWith(gas)) {
                stack.modifyAmount(-gas.getAmount());
                if (stack.getAmount() <= 0) {
                    it.remove();
                }
                return;
            }
        }
    }

    public void removeGases(List<SubstanceStack> gasesToRemove) {
        for (SubstanceStack gas : gasesToRemove) {
            removeGas(gas);
        }
    }

    /**
     * Checks if this atmosphere instance contains a specific gas.
     * @param gas The Substance to check for.
     * @return True if the gas is present, false otherwise.
     */
    public boolean containsGas(Substance gas) {
        return gases.stream().anyMatch(stack -> stack.getSubstance().equals(gas));
    }

    public void diffuse(ServerLevel level) {
        if (cells.isEmpty()) return;

        for (var entry : cells.long2ObjectEntrySet()) {
            long key = entry.getLongKey();
            Cell from = entry.getValue();
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            for (int[] face : FACES) {
                long facingKey = BlockPos.asLong(x + face[0], y + face[1], z + face[2]);
                Cell to = cells.get(facingKey);
                if (to == null) continue;
                for (Substance gas : from.moles.keySet()) {
                    diffuse(from, to, gas);
                }

                for (Substance gas : to.moles.keySet()) {
                    if (!from.moles.containsKey(gas)) {
                        diffuse(to, from, gas);
                    }
                }
            }

            if (!from.moles.isEmpty()) {
                for (BlockPos pos : from.positions) {
                    level.sendParticles(
                            ParticleTypes.CAMPFIRE_SIGNAL_SMOKE,
                            pos.getX() + 0.5,
                            pos.getY() + 0.5,
                            pos.getZ() + 0.5,
                            2,
                            0,
                            0,
                            0,
                            0
                    );
                }

            }
        }

        for (Cell cell : cells.values()) {
            cell.applyDelta();
        }
    }

    private void diffuse(Cell from, Cell to, Substance gas) {
        float rate = 0.5f / Mth.sqrt(gas.getMolarMass());
        float maxRate = (1f / 7f) * Math.min(from.blocks, to.blocks);
        float molesMoved = Math.min(rate, maxRate) * (from.concentration(gas) - to.concentration(gas));
        from.delta(gas, -molesMoved);
        to.delta(gas, molesMoved);
    }

    private long cellKey(BlockPos pos) {
        return BlockPos.asLong(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
    }

    public static class Cell {
        int blocks = 0;
        Set<BlockPos> positions = new HashSet<>();
        final Object2FloatOpenHashMap<Substance> moles = new Object2FloatOpenHashMap<>();
        final Object2FloatOpenHashMap<Substance> delta = new Object2FloatOpenHashMap<>();

        float moles(Substance substance) {
            return moles.getFloat(substance);
        }

        float concentration(Substance substance) {
            return moles(substance) / blocks;
        }

        void delta(Substance substance, float d) {
            delta.addTo(substance, d);
        }

        void applyDelta() {
            for (var change : delta.object2FloatEntrySet()) {
                moles.addTo(change.getKey(), change.getFloatValue());
            }
            delta.clear();
        }

        void addBlock() {
            blocks++;
        }

        void addPosition(BlockPos pos) {
            positions.add(pos);
        }
    }
}
