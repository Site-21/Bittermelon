package com.site21.bittermelon.init.neoforge;

import com.mojang.serialization.Codec;
import com.site21.bittermelon.Bittermelon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class BitterMemoryTypes {
    public static final DeferredRegister<MemoryModuleType<?>> MEMORY_MODULE_TYPES = DeferredRegister.create(BuiltInRegistries.MEMORY_MODULE_TYPE, Bittermelon.MOD_ID);

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<LivingEntity>> INTERACTION_TARGET = MEMORY_MODULE_TYPES.register("interaction_target",
            () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Map<UUID, Integer>>> INTERACTION_COUNT = MEMORY_MODULE_TYPES.register("interaction_count",
            () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Unit>> MENTAL_BREAK = MEMORY_MODULE_TYPES.register("mental_break",
            () -> new MemoryModuleType<>(Optional.of(Unit.CODEC)));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Player>> SCARE_TARGET = MEMORY_MODULE_TYPES.register("scare_target",
            () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<List<LivingEntity>>> OBSERVERS = MEMORY_MODULE_TYPES.register("observers",
            () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Map<UUID, Integer>>> TIMES_TARGET_SCARED = MEMORY_MODULE_TYPES.register("times_target_scared",
            () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Unit>> COLLECTIVE_PUSH_COOLDOWN = MEMORY_MODULE_TYPES.register("collective_push_cooldown",
            () -> new MemoryModuleType<>(Optional.of(Unit.CODEC)));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Boolean>> ACTIVE = MEMORY_MODULE_TYPES.register("active",
            () -> new MemoryModuleType<>(Optional.of(Codec.BOOL)));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<LivingEntity>> LEADER = MEMORY_MODULE_TYPES.register("leader",
            () -> new MemoryModuleType<>(Optional.empty()));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<BlockPos>> BREAK_TARGET = MEMORY_MODULE_TYPES.register("break_target",
            () -> new MemoryModuleType<>(Optional.of(BlockPos.CODEC)));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<BlockPos>> AWAKEN_TARGET = MEMORY_MODULE_TYPES.register("awaken_target",
            () -> new MemoryModuleType<>(Optional.of(BlockPos.CODEC)));

    public static final DeferredHolder<MemoryModuleType<?>, MemoryModuleType<Boolean>> HUNTING = MEMORY_MODULE_TYPES.register("hunting",
            () -> new MemoryModuleType<>(Optional.of(Codec.BOOL)));
}
