package com.site21.bittermelon.common.content.entities.chocolate;

import com.site21.bittermelon.init.neoforge.BitterDataSerializers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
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

public class ChocolateMob extends Entity {
    private static final float FLOAT_HEIGHT = 0.1f;
    private static final float FLOAT_SPEED = 0.99f;
    private static final int HURT_DURATION = 10;
    private static final float BREAK_DAMAGE = 40.0f;
    private static final EntityDataAccessor<CompoundTag> DATA_ORIGINAL =
            SynchedEntityData.defineId(ChocolateMob.class, BitterDataSerializers.COMPOUND_TAG.get());
    private static final EntityDataAccessor<Long> DATA_LAST_HURT =
            SynchedEntityData.defineId(ChocolateMob.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_HURT_DIRECTION =
            SynchedEntityData.defineId(ChocolateMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(ChocolateMob.class, EntityDataSerializers.FLOAT);

    private @Nullable LivingEntity original;

    public ChocolateMob(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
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

        float newDamage = getDamage(0.0f) + damage * 10.0f;
        entityData.set(DATA_HURT_DIRECTION, -getHurtDirection());
        entityData.set(DATA_DAMAGE, newDamage);
        entityData.set(DATA_LAST_HURT, level.getGameTime());
        markHurt();
        gameEvent(GameEvent.ENTITY_DAMAGE, source.getEntity());

        boolean instakill = source.getEntity() instanceof Player player && player.getAbilities().instabuild;
        if (instakill || newDamage > BREAK_DAMAGE) {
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
    protected AABB makeBoundingBox(Vec3 position) {
        return original == null
                ? super.makeBoundingBox(position)
                : original.getDimensions(original.getPose()).makeBoundingBox(position);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput valueInput) {
        valueInput.read("Original", CompoundTag.CODEC).ifPresent(tag -> entityData.set(DATA_ORIGINAL, tag));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput valueOutput) {
        valueOutput.store("Original", CompoundTag.CODEC, entityData.get(DATA_ORIGINAL));
    }
}
