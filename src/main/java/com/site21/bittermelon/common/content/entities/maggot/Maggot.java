package com.site21.bittermelon.common.content.entities.maggot;

import com.site21.bittermelon.init.neoforge.BitterSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.jspecify.annotations.Nullable;

public class Maggot extends Entity {
    private static final float FLOAT_HEIGHT = 0.1f;
    private static final float FLOAT_SPEED = 0.99f;
    private static final int LIFETIME = 6000;
    public static final int DEATH_DURATION = 5;
    public static final int EXPIRE_DURATION = 60;
    private static final byte EXPIRE_EVENT = 60;
    private static final EntityDataAccessor<Integer> DATA_HEALTH = SynchedEntityData.defineId(Maggot.class, EntityDataSerializers.INT);

    private int lifespan = Maggot.LIFETIME;
    public float roll = 0.0f;
    public float oRoll = 0.0f;
    public float size = 0.1f + random.nextFloat() * 0.05f;
    public final int animationOffset = random.nextInt(0, 30);
    private final float rollSpeed = (0.2f + random.nextFloat() * 0.1f) * (random.nextBoolean() ? 1.0f : -1.0f);
    private int hopCooldown = random.nextInt(10, 40);
    public int deathTime;
    public int expireTime = -1;

    public Maggot(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        if (onGround()) {
            roll = 0;
            oRoll = 0;
        } else if (position().y - blockPosition().getY() > 0.1f) {
            roll = (roll + rollSpeed) % Mth.TWO_PI;
        }

        if (!level().isClientSide() && --hopCooldown <= 0 && !isDeadOrDying()) {
            hopCooldown = random.nextInt(10, 40);
            if (onGround()) {
                setDeltaMovement(
                        Mth.nextFloat(random, -0.1f, 0.1f),
                        random.nextFloat() * 0.1f,
                        Mth.nextFloat(random, -0.1f, 0.1f)
                );
                needsSync = true;
                if (random.nextFloat() < 0.3f) {
                    playSound(SoundEvents.COD_FLOP, 0.05f, random.nextFloat());
                }
            }
        }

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

        if (expireTime >= 0) {
            expireTime++;
        }

        needsSync = needsSync | updateFluidInteraction();
        if (!level().isClientSide()) {
            double value = getDeltaMovement().subtract(oldMovement).lengthSqr();
            if (value > 0.01) {
                needsSync = true;
            }

            if (lifespan-- == 0) {
                level().broadcastEntityEvent(this, EXPIRE_EVENT);
            }

            if (lifespan <= -EXPIRE_DURATION) {
                discard();
            }
        }

        if (getHealth() <= 0) {
            tickDeath();
        }
    }

    protected void tickDeath() {
        deathTime++;
        if (deathTime >= DEATH_DURATION && level() instanceof ServerLevel level && !isRemoved()) {
            playSound(BitterSounds.SPLATTER.value(), 0.1f, 2.0f);
            // TODO: Splatter particle
            level.sendParticles(
                    ParticleTypes.ITEM_SLIME,
                    getX(),
                    getY() + 0.05,
                    getZ(),
                    1,
                    0.15,
                    0.05,
                    0.15,
                    0.05
            );
            kill(level);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EXPIRE_EVENT) {
            expireTime = 0;
        }
        super.handleEntityEvent(id);
    }

    public void setFluidMovement(double multiplier) {
        Vec3 movement = getDeltaMovement();
        setDeltaMovement(
                movement.x * multiplier,
                movement.y + (movement.y < 0.06f ? 5.0E-4f : 0.0f),
                movement.z * multiplier
        );
    }

    @Override
    public void push(Entity entity) {
        if (!(level() instanceof ServerLevel level)) return;

        if (entity.getEyeHeight() > 0.1f && entity.getEyeY() - getY() >= entity.getEyeHeight()) {
            hurtServer(level, entity.damageSources().generic(), 2);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return super.interact(player, hand, location);
        // TODO: Pick up maggot
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(DATA_HEALTH, 2);
    }


    @Override
    public boolean hurtClient(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        markHurt();
        setHealth(Mth.ceil(getHealth() - damage * (source.isDirect() ? 2 : 1)));
        gameEvent(GameEvent.ENTITY_DAMAGE, source.getEntity());

        return true;
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    public void setHealth(int health) {
        entityData.set(DATA_HEALTH, health);
    }

    public int getHealth() {
        return entityData.get(DATA_HEALTH);
    }

    public boolean isDeadOrDying() {
        return getHealth() <= 0 || lifespan <= 0;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        lifespan = Math.max(0, input.getIntOr("Lifespan", Maggot.LIFETIME));
        setHealth(input.getIntOr("Health", 5));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Lifespan", lifespan);
        output.putInt("Health", getHealth());
    }
}
