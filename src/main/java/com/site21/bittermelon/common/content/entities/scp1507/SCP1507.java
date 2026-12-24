package com.site21.bittermelon.common.content.entities.scp1507;

import com.site21.bittermelon.common.content.entities.scp1507.behavior.*;
import com.site21.bittermelon.common.systems.ai.base.*;
import com.site21.bittermelon.common.systems.ai.behavior.attack.CollectivePush;
import com.site21.bittermelon.common.systems.ai.behavior.blockinteraction.FindComfortBlocks;
import com.site21.bittermelon.common.systems.ai.behavior.blockinteraction.InvalidateBreakTarget;
import com.site21.bittermelon.common.systems.ai.behavior.blockinteraction.LeapAndHurtBlock;
import com.site21.bittermelon.common.systems.ai.behavior.social.FollowLeader;
import com.site21.bittermelon.common.systems.ai.behavior.social.GenericInteraction;
import com.site21.bittermelon.common.systems.ai.behavior.social.VerifyOrFindLeader;
import com.site21.bittermelon.common.systems.ai.behavior.target.BitterInvalidateAttackTarget;
import com.site21.bittermelon.common.systems.character.Character;
import com.site21.bittermelon.common.systems.stumble.StumbleHandler;
import com.site21.bittermelon.init.neoforge.*;
import com.site21.bittermelon.util.LocalMessageUtil;
import it.unimi.dsi.fastutil.objects.ObjectIntPair;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.tslat.smartbrainlib.api.SmartBrainOwner;
import net.tslat.smartbrainlib.api.core.ActivityBuilder;
import net.tslat.smartbrainlib.api.core.behaviour.base.FirstApplicableBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.base.OneRandomBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.custom.attack.AnimatableMeleeAttack;
import net.tslat.smartbrainlib.api.core.behaviour.custom.attack.LeapAtTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.look.LookAtTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.misc.Idle;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.MoveToWalkTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.path.SetRandomWalkTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.path.SetWalkTargetToAttackTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.target.TargetOrRetaliate;
import net.tslat.smartbrainlib.api.core.navigation.SmoothGroundNavigation;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.api.core.sensor.custom.NearbyBlocksSensor;
import net.tslat.smartbrainlib.api.core.sensor.vanilla.HurtBySensor;
import net.tslat.smartbrainlib.api.core.sensor.vanilla.NearbyLivingEntitySensor;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

import static net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH;

public class SCP1507 extends BitterMob<SCP1507> implements SmartBrainOwner<SCP1507> {
    public static final int AWAKEN_DURATION = 120;
    public static final int FADE_DURATION = 5;
    private static final EntityDataAccessor<Integer> ATTACK_TIME = SynchedEntityData.defineId(SCP1507.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> AWAKEN_START = SynchedEntityData.defineId(SCP1507.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> LEFT_LEG_ATTACHED = SynchedEntityData.defineId(SCP1507.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RIGHT_LEG_ATTACHED = SynchedEntityData.defineId(SCP1507.class, EntityDataSerializers.BOOLEAN);
    public final int animationOffset = random.nextInt(0, 30);
    public int awakenTime;

    public SCP1507(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        setData(BitterAttachmentTypes.NEEDS.get(), new Needs());
        setData(BitterAttachmentTypes.MOOD.get(), new Mood());
        getNeeds().set(Need.COMFORT, 50);
    }

    @Override
    protected Character initializeCharacter() {
        return new Character(uuid, "SCP-1507-" + getRandom().nextInt(1, 24));
    }

    public static AttributeSupplier.@NotNull Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(MAX_HEALTH, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.23f)
                .add(Attributes.ATTACK_DAMAGE, 4.0f);
    }

    @Override
    public List<? extends ExtendedSensor<?>> getSensors(SCP1507 owner) {
        return List.of(
                new NearbyLivingEntitySensor<>(),
                new HurtBySensor<>(),
                new NearbyBlocksSensor<SCP1507>().detectionRadius(10, 2)
        );
    }

    @Override
    protected @NotNull PathNavigation createNavigation(@NotNull Level level) {
        return new SmoothGroundNavigation(this, level);
    }

    @Override
    public Activity[] getActivityActivationPriority() {
        return new Activity[]{Activity.FIGHT, BitterActivity.AWAKEN.get(), Activity.IDLE};
    }

    @Override
    public ActivityBuilder<? extends SCP1507> getActivityGroupFor(Activity activity) {
        ActivityBuilder<SCP1507> builder = ActivityBuilder.create(activity);
        if (activity.equals(BitterActivity.AWAKEN.get())) {
            builder.behaviours(new AwakenFlamingoBlocks()).requireAndClearMemoriesOnUse(BitterMemoryTypes.AWAKEN_TARGET.get());
        }
        return builder;
    }

    @Override
    public List<? extends BehaviorControl<?>> getAlwaysRunningBehaviours(SCP1507 owner) {
        return List.of(
                new LookAtTarget<>(),
                new MoveToWalkTarget<>(),
                new InvalidateBreakTarget<>(),
                new LeapAndHurtBlock<SCP1507>(0)
                        .whenStarting(SCP1507::resetAttackTime)
                        .startCondition(SCP1507::isNearBreakTarget),
                new TargetOrRetaliate<>()
                        .canRetaliateAgainst(this::canRetaliateAgainst)
                        .alertAlliesIf((_, _) -> true),
                new CallForHelp()
        );
    }

    @Override
    public List<? extends BehaviorControl<?>> getIdleBehaviours(SCP1507 owner) {
        return List.of(
                new VerifyOrFindLeader<>(),
                new TryToBecomeActive()
                        .cooldownFor(600, 1200),
                new DeactivateNearPlayers(),
                followLeaderOrWander(),
                new FindFlamingoBlocks()
                        .cooldownFor(100, 200)
                        .startCondition(SCP1507::isActive),
                new OneRandomBehaviour<>(
                        new GenericInteraction<SCP1507>()
                                .onInteract((entity, _) -> LocalMessageUtil.sendLocalMessage(entity,
                                        10, Component.literal("Social need: " + Needs.get(entity, Need.SOCIALIZATION)))),
                        new FindComfortBlocks<>(SCP1507::scoreBlock, 10, 10)
                ).cooldownFor(600, 1200)
        );
    }

    private static FirstApplicableBehaviour<SCP1507> followLeaderOrWander() {
        return new FirstApplicableBehaviour<>(
                new FollowLeader<>()
                        .startFollowingAfter((entity, _) -> getFollowDistance(entity)),
                new OneRandomBehaviour<>(
                        new Idle<>().runFor(entity -> entity.getRandom().nextInt(30, 60)),
                        new SetRandomWalkTarget<>().startCondition(SCP1507::isActive)
                )
        );
    }

    @Override
    public List<? extends BehaviorControl<?>> getFightingBehaviours(SCP1507 owner) {
        return List.of(
                new BitterInvalidateAttackTarget<>(),
                new SetWalkTargetToAttackTarget<>(),
                new OneRandomBehaviour<>(
                        ObjectIntPair.of(meleeOrLeap(), 10),
                        ObjectIntPair.of(new CollectivePush<>(10, 5.0, 0), 1)
                )
                        .whenStopping(SCP1507::setActive)
                        .startCondition(StumbleHandler::canMove)
        );
    }

    private static FirstApplicableBehaviour<SCP1507> meleeOrLeap() {
        return new FirstApplicableBehaviour<>(
                new AnimatableMeleeAttack<SCP1507>(5)
                        .whenStarting(SCP1507::resetAttackTime),
                new LeapAtTarget<SCP1507>(10)
                        .whenStarting(SCP1507::startLeap)
                        .jumpStrength(1.2f)
                        .startCondition(SCP1507::isFarFromTarget)
        );
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && awakenTime > 0) {
            awakenTime--;
        }

        int currentAttackTime = getAttackTime();
        if (currentAttackTime > 0) {
            entityData.set(ATTACK_TIME, currentAttackTime - 1);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTACK_TIME, 0);
        builder.define(AWAKEN_START, 0L);
        builder.define(LEFT_LEG_ATTACHED, true);
        builder.define(RIGHT_LEG_ATTACHED, true);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (accessor == AWAKEN_START && level().isClientSide()) {
            long awakenStart = getAwakenStart();
            awakenTime = awakenStart > 0
                    ? Math.toIntExact(AWAKEN_DURATION - (level().getGameTime() - getAwakenStart()))
                    : Math.min(awakenTime, FADE_DURATION);
        }
    }

    private static int scoreBlock(BlockState state) {
        // Maybe do three separate comfort behaviors so it would still need water or substrate even if it has the other
        if (state.is(Blocks.SUGAR_CANE) || state.is(Blocks.LILY_PAD) || state.is(Blocks.MANGROVE_ROOTS) || state.is(Blocks.MUDDY_MANGROVE_ROOTS)) {
            return 3;
        } else if (state.is(Blocks.WATER) || state.is(BlockTags.MUD)) {
            return 2;
        } else if (state.is(BlockTags.SUBSTRATE_OVERWORLD) || state.is(BlockTags.SAND)) {
            return 1;
        }
        return 0;
    }

    private static void startLeap(SCP1507 entity) {
        resetAttackTime(entity);
        entity.getNavigation().stop();
        entity.lookAt(EntityAnchorArgument.Anchor.EYES, Objects.requireNonNull(BrainUtil.getTargetOfEntity(entity)).getEyePosition());
    }

    public int getAttackTime() {
        return entityData.get(ATTACK_TIME);
    }

    public static void resetAttackTime(@NotNull SCP1507 entity) {
        entity.entityData.set(ATTACK_TIME, 20);
    }

    public long getAwakenStart() {
        return entityData.get(AWAKEN_START);
    }

    public void resetAwakenStart() {
        entityData.set(AWAKEN_START, level().getGameTime());
    }

    public void clearAwakenStart() {
        entityData.set(AWAKEN_START, 0L);
    }

    @Override
    protected void tickDeath() {
        super.tickDeath();
        if (deathTime <= 1) {
            makeShatterParticles(100);
        }
    }

    @Override
    public void onDamageTaken(@NotNull DamageContainer damageContainer) {
        super.onDamageTaken(damageContainer);
        makeShatterParticles(Math.min(100, (int) (damageContainer.getNewDamage() * 5)));
        Opinions.getOrCreate(this).reactToDamage(damageContainer.getSource(), damageContainer.getNewDamage() / 10);
        Mood.addMoodlet(this, Moodlet.HURT, level().getGameTime());

        DamageSource source = damageContainer.getSource();
        if (source.getDirectEntity() != null && !StumbleHandler.isStumbled(this) && getRandom().nextFloat() < 0.1f) {
            StumbleHandler.stumble(this, 400, source.getDirectEntity().getLookAngle());
        }
    }

    private void makeShatterParticles(int count) {
        if (!(level() instanceof ServerLevel level)) return;
        level.sendParticles(
                ColorParticleOption.create(BitterParticles.PLASTIC.get(), 0xFFF8748D),
                getX(),
                getY() + 0.4,
                getZ(),
                count,
                0.2,
                0.1,
                0.2,
                0.2
        );
    }

    private static float getFollowDistance(LivingEntity entity) {
        return isActive(entity) ? 6.0f : (float) entity.getAttributeValue(Attributes.FOLLOW_RANGE) / 1.5f;
    }

    private boolean isNearBreakTarget() {
        return BrainUtil.getMemory(this, BitterMemoryTypes.BREAK_TARGET.get()).distSqr(getOnPos()) <= 4;
    }

    private boolean canRetaliateAgainst(LivingEntity target) {
        if (target instanceof SCP1507 || !target.isAlive() || !canAttack(target)) return false;
        return Opinions.getOrCreate(this).get(OpinionSubject.of(target.getType())).respect() < 0.5f;
    }

    private boolean isFarFromTarget() {
        return distanceToSqr(Objects.requireNonNull(BrainUtil.getTargetOfEntity(this))) > 2.0;
    }

    public static boolean isActive(LivingEntity entity) {
        return BrainUtil.memoryOrDefault(entity, BitterMemoryTypes.ACTIVE.get(), true);
    }

    public static void setActive(LivingEntity entity) {
        BrainUtil.setForgettableMemory(entity, BitterMemoryTypes.ACTIVE.get(), true, 1200);
    }

    public boolean legsAttached() {
        return isLeftLegAttached() && isRightLegAttached();
    }

    public boolean isLeftLegAttached() {
        return entityData.get(LEFT_LEG_ATTACHED);
    }

    public boolean isRightLegAttached() {
        return entityData.get(RIGHT_LEG_ATTACHED);
    }

    public void setLeftLegAttached(boolean leftLegAttached) {
        entityData.set(LEFT_LEG_ATTACHED, leftLegAttached);
    }

    public void setRightLegAttached(boolean rightLegAttached) {
        entityData.set(RIGHT_LEG_ATTACHED, rightLegAttached);
    }

    @Override
    public boolean doHurtTarget(@NotNull ServerLevel level, @NotNull Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            attemptEmbedLeg(target);
        }
        return hurt;
    }

    public void attemptEmbedLeg(Entity target) {
        if (!StumbleHandler.isStumbled(this) && random.nextFloat() < 0.025f) {
            StumbleHandler.stumble(this, MobEffectInstance.INFINITE_DURATION, getLookAngle());
            if (random.nextBoolean()) {
                entityData.set(LEFT_LEG_ATTACHED, false);
            } else {
                entityData.set(RIGHT_LEG_ATTACHED, false);
            }

            if (target instanceof Player player) {
                player.setData(BitterAttachmentTypes.EMBEDDED_LEG_COUNT, player.getData(BitterAttachmentTypes.EMBEDDED_LEG_COUNT) + 1);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean isScrap = stack.is(BitterItems.PINK_PLASTIC_SCRAP);
        if (!isScrap && !stack.is(BitterItems.METAL_ROD)) return super.mobInteract(player, hand);
        if (level().isClientSide()) return InteractionResult.CONSUME;

        if (isScrap) return attemptRepair(stack, player);

        if (!entityData.get(LEFT_LEG_ATTACHED)) {
            repairLeg(stack, player, true);
            return InteractionResult.SUCCESS_SERVER;
        } else if (!entityData.get(RIGHT_LEG_ATTACHED)) {
            repairLeg(stack, player, false);
            return InteractionResult.SUCCESS_SERVER;
        }

        return InteractionResult.PASS;
    }

    private InteractionResult attemptRepair(ItemStack stack, Player player) {
        float healthBefore = getHealth();
        heal(getMaxHealth() / 3);

        if (getHealth() != healthBefore) {
            float pitch = 1.0f + (random.nextFloat() - random.nextFloat()) * 0.2f;
            playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0f, pitch);
            stack.consume(1, player);
            Opinions.getOrCreate(this).adjust(OpinionSubject.of(player.getType()), 0.025f, 0.025f);
            Mood.addMoodlet(this, Moodlet.REPAIRED, level().getGameTime());
            return InteractionResult.SUCCESS_SERVER;
        }

        return InteractionResult.PASS;
    }

    private void repairLeg(ItemStack legItem, Player player, boolean left) {
        float pitch = 1.0f + (random.nextFloat() - random.nextFloat()) * 0.2f;
        playSound(SoundEvents.ITEM_PICKUP, 1.0f, pitch);
        legItem.consume(1, player);

        if (left) {
            entityData.set(LEFT_LEG_ATTACHED, true);
        } else {
            entityData.set(RIGHT_LEG_ATTACHED, true);
        }

        StumbleHandler.clearStunned(this);
        Opinions.getOrCreate(this).adjust(OpinionSubject.of(player.getType()), 0.05f, 0.05f);
        Mood.addMoodlet(this, Moodlet.REPAIRED, level().getGameTime());
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return Opinions.getOrCreate(this).get(OpinionSubject.of(other.getType())).respect() > 0.5f || super.considersEntityAsAlly(other);
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource damageSource) {
        return SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR;
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState state) {
        if (getRandom().nextFloat() < 0.5f) playSound(SoundEvents.CHICKEN_STEP.value(), 0.1f, 1.0f);
    }

    @Override
    protected float nextStep() {
        return moveDist + 0.4f;
    }

    @Override
    public float getVoicePitch() {
        return random.nextFloat() * 0.2f + 1.5f;
    }

    @Override
    protected float getSoundVolume() {
        return 0.2f;
    }

    @Override
    public int getHeadRotSpeed() {
        return StumbleHandler.isStunned(this) ? 0 : super.getHeadRotSpeed();
    }

    public int getMaxHeadYRot() {
        return 0;
    }

    @Override
    protected void addAdditionalSaveData(@NotNull ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("LeftLegAttached", isLeftLegAttached());
        output.putBoolean("RightLegAttached", isRightLegAttached());
    }

    @Override
    protected void readAdditionalSaveData(@NotNull ValueInput input) {
        super.readAdditionalSaveData(input);
        setLeftLegAttached(input.getBooleanOr("LeftLegAttached", true));
        setRightLegAttached(input.getBooleanOr("RightLegAttached", true));
    }
}
