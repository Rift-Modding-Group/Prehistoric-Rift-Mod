package anightdazingzoroark.prift.api.creature;

import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureConfig;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.swirler.RiftSwirlerBuilder;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.core.builder.Animation;
import anightdazingzoroark.riftlib.core.processor.IBone;
import anightdazingzoroark.riftlib.core.snapshot.BoneSnapshot;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
import org.apache.commons.lang3.tuple.Pair;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.AbstractPropertyValue;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Random;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * api version of RiftCreature
 */
public interface ICreature {
    World getEntityWorld();

    void playSound(@Nullable SoundEvent sound, @NotNull SoundCategory category, float volume, float pitch);

    Random getRNG();

    @NotNull
    List<String> getMoves();

    void setMoves(@NotNull List<String> moves);

    /**
     * Total equipped capacity, including locked moves outside the normal slot allowance.
     * */
    int getMaximumMoveSlots();

    AxisAlignedBB getEntityBoundingBox();

    @NotNull
    default AxisAlignedBB getCombatBounds() {
        return this.getEntityBoundingBox();
    }

    @NotNull
    AxisAlignedBB getAreaAroundCreature(double radius);

    @NotNull
    List<ICreature> getCreaturesInAABB(@NotNull AxisAlignedBB aabb, Predicate<ICreature> creaturePredicate);

    EntityLivingBase getAttackTarget();

    boolean isInAnyEntityLineOfSight();

    boolean attackEntityAsMob(Entity entity);

    boolean attackEntityWithMove(@NotNull Entity entity);

    void setRecoilDamage(@Nullable Function<Double, Double> recoilDamage);

    void knockbackEntity(@NotNull Entity entity, double horizontalStrength, double verticalStrength);

    Entity getControllingPassenger();

    boolean isEntityAlive();

    boolean isOnGround();

    boolean isFlying();

    BlockPos getPosition();

    Vec3d getPositionVector();

    double[] getSize();

    double horizontalDistanceFromEntity(@NotNull Entity entity);

    double verticalDistanceFromEntity(@NotNull Entity entity, boolean useCenter);

    boolean bodyTouchingLiquid();

    boolean isInWater();

    boolean aabbIntersectsBoundingBox(@NotNull AxisAlignedBB otherAABB, @NotNull String boundingBoxName);

    boolean aabbIntersectsBoundingBoxTag(@NotNull AxisAlignedBB otherAABB, @NotNull String tagName);

    /**
     * Checks for matching tagged hitboxes or all required attachment locators.
     * */
    boolean hasAttackGeometry(@NotNull AttackGeometry geometry);

    @NotNull
    Vec3d getLocatorWorldPos(@NotNull String name);

    @NotNull
    EntityLivingBase asEntityLivingBase();

    @NotNull
    IAnimatable<?> getAnimationAnimatable();

    @NotNull
    ICreatureLookHelper getCreatureLookHelper();

    float getLookBasedAttackYaw(@NotNull EntityLivingBase target);

    float getAnimationScale();

    float getModelYaw();

    float getAnimationHeadPitch(float partialTicks);

    float getAnimationHeadYaw(float partialTicks);

    double getAnimationVariable(@NotNull String name);

    void setAnimationVariable(@NotNull String name, double value);

    @Nullable
    AnimatedLocator getAnimatedLocator(@NotNull String name);

    @NotNull
    Map<String, List<AnimatedLocator>> getAnimatedLocatorsByTag();

    @NotNull
    Map<String, AnimatedBoundingBox> getAnimatedBoundingBoxes();

    @NotNull
    Map<String, List<AnimatedBoundingBox>> getAnimatedBoundingBoxesByTag();

    @Nullable
    AxisAlignedBB getAnimatedWorldSpaceAABB(@NotNull String name);

    @NotNull
    Map<String, Pair<IBone, BoneSnapshot>> getBoneSnapshotCollection();

    @NotNull
    Map<String, BoneSnapshot> sampleAnimationPose(@NotNull Animation animation, double tick);

    default void createSwirler(@NotNull RiftSwirlerBuilder builder) {
        this.createSwirler(builder, null);
    }

    void createSwirler(@NotNull RiftSwirlerBuilder builder, @Nullable Vec3d targetPosition);

    void createRay(@NotNull RiftLibRayBuilder rayBuilder, @NotNull String locatorName);

    void createMoveGraphic(@NotNull CreatureMoveGraphic graphic, @Nullable EntityLivingBase target);

    @Nullable
    RayTraceResult getCrosshairTargets();

    boolean isSprinting();

    boolean canSprintToAttack();

    void prepareRush(double speedMultiplier, int maximumTicks);

    void prepareRush(double speedMultiplier, int maximumTicks, boolean includeKnockback);

    void prepareRush(double speedMultiplier, int maximumTicks, boolean includeKnockback, @Nullable Consumer<ICreature> impactEffect);

    void prepareRush(double speedMultiplier, int maximumTicks, boolean includeKnockback, boolean stopOnImpact, @Nullable Consumer<ICreature> impactEffect);

    void prepareRush(
            double speedMultiplier, int maximumTicks, boolean includeKnockback, boolean stopOnImpact,
            boolean straightAndLevelFlight, @Nullable Consumer<ICreature> impactEffect
    );

    void finishMoveUse();

    boolean canLeapToAttack();

    boolean canBurrowToAttack(@NotNull EntityLivingBase target);

    boolean isBurrowing();

    boolean atFrustrationThreshold();

    boolean isUnableToPathToTarget();

    boolean hasStraightWalkingPathTo(@NotNull EntityLivingBase target);

    boolean canDoHerding();

    boolean isInHerd();

    public void mergeHerdWith(@NotNull ICreature other);

    ICreature getHerdLeader();

    boolean getUseBlockBreak();

    boolean getWasRecentlyHit();

    boolean isCloaked();

    void setCloaked(boolean value);

    boolean isTamed();

    @NotNull
    RiftCreatureEnums.TameTargeting getTameTargeting();

    public void setTameTargeting(@NotNull RiftCreatureEnums.TameTargeting value);

    @Nullable
    RiftCreatureEnums.CreatureDeployment getDeploymentType();

    boolean isTemporaryAlly();

    public void setTemporaryAllyLifetime(int ticks);

    int getTicksExisted();

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    boolean isHerdLeader();

    @NotNull
    CreatureNavigationBuilder getNavigationBuilder();

    boolean isNocturnalDaytime();

    boolean getIsSleeping();

    <I extends AbstractPropertyValue<?>> I getProperty(String key);

    boolean hasProperty(String key);

    /**
     * Sets a property locally without sending the update to clients.
     * */
    <I> void setProperty(@NotNull String key, I value);

    /**
     * Sets a property and optionally synchronizes this update from the server to clients.
     * */
    <I> void setProperty(@NotNull String key, I value, boolean syncToClient);

    @NotNull
    String getCurrentMove();

    @NotNull
    String getCurrentMovePhase();

    //index of the current move's selected animation variant
    int getCurrentMoveAnimationIndex();

    @NotNull
    String getPhase();

    /**
     * Change to a registered phase, or the default phase named "".
     * */
    void setPhase(@NotNull String value);

    @NotNull
    AbstractCreatureBuilder<?> getPhaseConfiguration();

    @Nullable
    AbstractCreatureBuilder<?> getPhaseConfiguration(@NotNull String phase);

    @NotNull
    String getCreatureName();

    @NotNull
    RiftCreatureConfig getCreatureConfig();

    void affectEntitiesWithinBounds(double size, @NotNull Consumer<EntityLivingBase> effect);

    int getLevel();

    void setLevel(int value);

    void applyCreatureStats();

    RiftCreatureEnums.Nature getNature();

    int getAgeInTicks();

    boolean isBaby();

    float getHealth();

    float getMaxHealth();

    void heal(float amount);

    float getStamina();

    float getMaxStamina();

    boolean hasCollisionHitboxes();

    void addPotionEffect(PotionEffect potionEffect);

    @Nullable
    PotionEffect getActivePotionEffect(Potion potionIn);

    boolean isRelatedToEntity(@Nullable Entity entity);

    void createOffenseHitboxesByTag(@NotNull String tagName, int lifetime);

    void createOffenseHitboxesByTag(@NotNull String tagName, int lifetime, @Nullable Consumer<Entity> entityHitEffect);

    @Nullable
    Vec3d getRiddenAimPosition();

    default void launchProjectile(@NotNull ProjectileBuilder projectileBuilder, float velocity, float inaccuracy) {
        this.launchProjectile(projectileBuilder, velocity, inaccuracy, 0f, 0f);
    }

    void launchProjectile(@NotNull ProjectileBuilder projectileBuilder, float velocity, float inaccuracy, float pitchOffset, float yawOffset);

    default void launchProjectile(@NotNull ProjectileBuilder projectileBuilder, @NotNull EntityLivingBase target, float velocity, float inaccuracy) {
        this.launchProjectile(projectileBuilder, target, velocity, inaccuracy, 0f, 0f);
    }

    void launchProjectile(@NotNull ProjectileBuilder projectileBuilder, @NotNull EntityLivingBase target, float velocity, float inaccuracy, float pitchOffset, float yawOffset);
}
