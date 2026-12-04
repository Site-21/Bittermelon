package com.site21.bittermelon.common.content.entities.chocolate;

import com.site21.bittermelon.init.neoforge.BitterDataSerializers;
import com.site21.bittermelon.init.neoforge.BitterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class ChocolateMob extends Entity {
    private static final float FLOAT_HEIGHT = 0.1f;
    private static final float FLOAT_SPEED = 0.99f;
    private static final int HURT_DURATION = 10;
    private static final double INFECT_RADIUS = 512.0;
    private static final ItemStack PARTICLE_ITEM = Items.COCOA_BEANS.getDefaultInstance();
    private static final EntityDataAccessor<CompoundTag> DATA_ORIGINAL =
            SynchedEntityData.defineId(ChocolateMob.class, BitterDataSerializers.COMPOUND_TAG.get());
    private static final EntityDataAccessor<Long> DATA_LAST_HURT =
            SynchedEntityData.defineId(ChocolateMob.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_HURT_DIRECTION =
            SynchedEntityData.defineId(ChocolateMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(ChocolateMob.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_EAT_STAGE =
            SynchedEntityData.defineId(ChocolateMob.class, EntityDataSerializers.INT);

    private @Nullable LivingEntity original;
    private int eatStage;
    private float health;
    private boolean infectious = false;

    public ChocolateMob(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();

        xo = getX();
        yo = getY();
        zo = getZ();
        Vec3 oldMovement = getDeltaMovement();
        FluidType fluidType = getMaxHeightFluidType();
        if (!fluidType.isAir() && getFluidTypeHeight(fluidType) > FLOAT_HEIGHT) {
            setFluidMovement(FLOAT_SPEED);
        } else {
            applyGravity();
        }

        if (level().isClientSide()) {
            noPhysics = false;
        } else {
            noPhysics = !level().noCollision(this, getBoundingBox().deflate(1.0E-7));
            if (noPhysics) {
                moveTowardsClosestSpace(getX(), (getBoundingBox().minY + getBoundingBox().maxY) / 2.0, getZ());
            }
        }

        move(MoverType.SELF, getDeltaMovement());
        applyEffectsFromBlocks();
        float friction = 0.98f;
        if (onGround()) {
            BlockPos groundPos = getBlockPosBelowThatAffectsMyMovement();
            friction = level().getBlockState(groundPos).getFriction(level(), groundPos, this) * 0.98f;
        }

        setDeltaMovement(getDeltaMovement().multiply(friction, 0.98, friction));
        if (onGround()) {
            Vec3 movement = getDeltaMovement();
            if (movement.y < 0.0) {
                setDeltaMovement(movement.multiply(1.0, -0.5, 1.0));
            }
        }


        needsSync = needsSync | updateFluidInteraction();
        if (!level().isClientSide()) {
            double value = getDeltaMovement().subtract(oldMovement).lengthSqr();
            if (value > 0.01) {
                needsSync = true;
            }
        }

        infect();
    }

    private void infect() {
        if (!isInfectious()) return;
        if (!(level() instanceof ServerLevel level)) return;
        if (level.getGameTime() % 20 != 0) return;
        if (!isInWater()) return;

        List<LivingEntity> entities = level.getEntitiesOfClass(
                LivingEntity.class,
                getBoundingBox().inflate(INFECT_RADIUS),
                e -> e.is(EntityTypeTags.AQUATIC) && e.isInWater()
        );

        Collections.shuffle(entities);

        int spawned = 0;
        for (LivingEntity aquatic : entities) {
            if (!waterPathTo(aquatic)) continue;

            ChocolateMob chocolate = BitterEntities.CHOCOLATE_MOB.get().create(level, EntitySpawnReason.TRIGGERED);
            if (chocolate == null) continue;
            chocolate.setOriginal(aquatic);
            chocolate.setPos(aquatic.getPosition(0));
            chocolate.setYRot(aquatic.getYRot());
            level.addFreshEntity(chocolate);
            aquatic.discard();

            level.playSound(
                    null,
                    aquatic.getX(),
                    aquatic.getY(),
                    aquatic.getZ(),
                    SoundEvents.BUBBLE_POP,
                    chocolate.getSoundSource(),
                    1.0f,
                    0.8f + level.getRandom().nextFloat() * 0.4f
            );

            if (++spawned >= 10) break;
        }
    }

    private boolean waterPathTo(Entity target) {
        Vec3 from = position().add(0, 0.1, 0);
        Vec3 to = target.position().add(0, 0.1, 0);
        return BlockGetter.traverseBlocks(from, to, level(),
                (level, pos) -> {
                    if (!level.isLoaded(pos) || !level.getFluidState(pos).is(FluidTags.WATER)) return Boolean.FALSE;
                    return null;
                },
                _ -> Boolean.TRUE
        );
    }

    public void setFluidMovement(double multiplier) {
        Vec3 movement = getDeltaMovement();
        setDeltaMovement(
                movement.x * multiplier,
                movement.y + (movement.y < 0.06f ? 5.0E-4f : 0.0f),
                movement.z * multiplier
        );
    }

    public void setOriginal(LivingEntity entity) {
        health = entity.getMaxHealth();
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registryAccess());
        if (entity.saveAsPassenger(output)) {
            entityData.set(DATA_ORIGINAL, output.buildResult());
        }
    }

    public @Nullable LivingEntity getOriginal() {
        CompoundTag tag = entityData.get(DATA_ORIGINAL);
        if (original == null && !tag.isEmpty()) {
            original = (LivingEntity) EntityType.create(
                    TagValueInput.create(ProblemReporter.DISCARDING, registryAccess(), tag),
                    level(),
                    EntitySpawnReason.LOAD
            ).orElse(null);
        }
        if (original != null) {
            original.snapTo(getX(), getY(), getZ(), original.getYRot(), original.getXRot());
        }
        return original;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_ORIGINAL.equals(accessor)) {
            original = null;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ORIGINAL, new CompoundTag());
        builder.define(DATA_LAST_HURT, 0L);
        builder.define(DATA_HURT_DIRECTION, 1);
        builder.define(DATA_DAMAGE, 0.0f);
        builder.define(DATA_EAT_STAGE, 0);
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurtClient(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isRemoved()) return true;
        if (isInvulnerableToBase(source)) return false;

        makeSound(SoundEvents.PACKED_MUD_HIT, 1.0f);

        health -= damage;
        entityData.set(DATA_HURT_DIRECTION, -getHurtDirection());
        entityData.set(DATA_DAMAGE, getDamage(0.0f) + damage * 10.0f);
        entityData.set(DATA_LAST_HURT, level.getGameTime());
        markHurt();
        gameEvent(GameEvent.ENTITY_DAMAGE, source.getEntity());

        boolean instakill = source.getEntity() instanceof Player player && player.getAbilities().instabuild;
        if (instakill || health <= 0.0f) {
            discard();
            makeSound(SoundEvents.PACKED_MUD_BREAK, 1.0f);
        }

        return true;
    }

    private void makeSound(SoundEvent sound, float volume) {
        playSound(sound, volume, (random.nextFloat() - random.nextFloat()) * 0.2f + 1.0f);
    }

    private float ticksSinceHurt(float partialTick) {
        return (float) (level().getGameTime() - entityData.get(DATA_LAST_HURT)) + partialTick;
    }

    public int getHurtDirection() {
        return entityData.get(DATA_HURT_DIRECTION);
    }

    public float getHurtTime(float partialTick) {
        return Math.max(0.0f, HURT_DURATION - ticksSinceHurt(partialTick));
    }

    public float getDamage(float partialTick) {
        return Math.max(0.0f, entityData.get(DATA_DAMAGE) - ticksSinceHurt(partialTick));
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        player.spawnItemParticles(PARTICLE_ITEM, 5);
        if (level().isClientSide()) return InteractionResult.SUCCESS;

        setEatStage(eatStage + 1);
        makeSound(SoundEvents.GENERIC_EAT.value(), 1.0f);
        // TODO: Balanced food values and maybe prevent player from eating if they are full?
        player.getFoodData().eat(1, 0.1f);

        if (eatStage >= health) {
            discard();
            makeSound(SoundEvents.PLAYER_BURP, 1.0f);
        }

        return InteractionResult.SUCCESS;
    }

    public void setEatStage(int stage) {
        eatStage = stage;
        entityData.set(DATA_EAT_STAGE, stage);
    }

    public int getEatStage() {
        return entityData.get(DATA_EAT_STAGE);
    }

    public void setInfectious(boolean infectious) {
        this.infectious = infectious;
    }

    public boolean isInfectious() {
        return infectious;
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        return original == null
                ? super.makeBoundingBox(position)
                : original.getDimensions(original.getPose()).makeBoundingBox(position);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput valueInput) {
        valueInput.read("Original", CompoundTag.CODEC).ifPresent(tag -> entityData.set(DATA_ORIGINAL, tag));
        setEatStage(valueInput.getIntOr("EatStage", 0));
        health = valueInput.getFloatOr("Health", 0.0f);
        infectious = valueInput.getBooleanOr("Infectious", false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput valueOutput) {
        valueOutput.store("Original", CompoundTag.CODEC, entityData.get(DATA_ORIGINAL));
        valueOutput.putInt("EatStage", eatStage);
        valueOutput.putFloat("Health", health);
        valueOutput.putBoolean("Infectious", infectious);
    }
}
