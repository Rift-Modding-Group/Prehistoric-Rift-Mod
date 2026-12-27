package anightdazingzoroark.prift.server.entity.projectile;

import anightdazingzoroark.riftlib.hitbox.HitboxBounds;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.projectile.IProjectile;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.server.entity.RiftDamage;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import anightdazingzoroark.prift.server.entity.creatureMoves.aiming.ProjectileAimUtil;
import anightdazingzoroark.riftlib.core.manager.AnimationDataProjectile;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.AbstractPropertyValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.projectile.RiftLibProjectile;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Random;
import java.util.function.Function;

public class RiftProjectile extends RiftLibProjectile implements IProjectile {
    private static final DataParameter<String> NAME = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.STRING);
    private static final DataParameter<Byte> MODEL = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BYTE);
    private static final DataParameter<NBTTagCompound> PARTICLE_TRAIL = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.COMPOUND_TAG);
    private static final DataParameter<Float> SCALE = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.FLOAT);
    private static final DataParameter<Boolean> VERTICAL_ROTATE = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> DESTROY_ON_HIT = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> STRAIGHT_FLIGHT = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> IGNORE_WATER_DRAG = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> STOP_AFTER_IMPACT = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> STOPPED = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> TRANSLUCENCY_GLOW = EntityDataManager.createKey(RiftProjectile.class, DataSerializers.BOOLEAN);

    @Nullable
    private AnimationDataProjectile data;
    @NotNull
    private final ProjectileBuilder projectileBuilder;
    @NotNull
    private final CreatureMoveBuilder creatureMoveBuilder;
    @Nullable
    private Function<EntityPlayer, Double> damageByPlayer;
    @Nullable
    private final ProjectileSourceType projectileSource;
    //--custom property values, which can be called and manipulated from a projectile builder--
    @NotNull
    private Map<String, AbstractPropertyValue<?>> propertyValueMap = Map.of();

    public RiftProjectile(World worldIn) {
        super(worldIn);
        this.projectileBuilder = new ProjectileBuilder();
        this.creatureMoveBuilder = new CreatureMoveBuilder();
        this.projectileSource = null;
    }

    //---reserved for projectiles by dispensers---
    public RiftProjectile(World worldIn, double x, double y, double z, @NotNull ProjectileBuilder builder) {
        super(worldIn, x, y, z);
        this.projectileBuilder = builder;
        this.creatureMoveBuilder = new CreatureMoveBuilder();
        this.setFromBuilder(builder);
        this.projectileSource = ProjectileSourceType.DISPENSER;
    }

    //---reserved for projectiles by players---
    public RiftProjectile(@NotNull EntityPlayer shooter, @NotNull ProjectileBuilder builder, @NotNull Function<EntityPlayer, Double> damageByPlayer) {
        super(shooter.world, shooter);
        this.projectileBuilder = builder;
        this.creatureMoveBuilder = new CreatureMoveBuilder();
        this.setPosition(shooter.posX, shooter.posY + shooter.height / 2D, shooter.posZ);
        this.setFromBuilder(builder);
        this.projectileSource = ProjectileSourceType.PLAYER;
        this.damageByPlayer = damageByPlayer;
    }

    //---reserved for projectiles by riftcreatures---
    public RiftProjectile(@NotNull RiftCreature shooter, @NotNull ProjectileBuilder builder, @NotNull CreatureMoveBuilder creatureMoveBuilder) {
        super(shooter.world, shooter);
        this.projectileBuilder = builder;
        if (creatureMoveBuilder.getElementProvider() != null) {
            // Resolve terrain-dependent damage once, alongside the projectile's appearance and effects.
            this.creatureMoveBuilder = creatureMoveBuilder.copy().setElement(creatureMoveBuilder.getElementProvider().apply(shooter));
            this.creatureMoveBuilder.lock();
        }
        else this.creatureMoveBuilder = creatureMoveBuilder;
        Vec3d position;
        if (builder.getSpawnPosition() != null) position = builder.getSpawnPosition().apply(shooter);
        else position = shooter.getPositionVector().add(0D, shooter.height / 2D, 0D);
        this.setPosition(position.x, position.y, position.z);
        this.setFromBuilder(builder);
        this.projectileSource = ProjectileSourceType.CREATURE;
    }

    public RiftProjectile(@NotNull RiftProjectile launcher, @NotNull ProjectileBuilder builder) {
        super(launcher.world, launcher.posX, launcher.posY, launcher.posZ);
        this.shootingEntity = launcher.shootingEntity;
        this.projectileBuilder = builder;
        this.creatureMoveBuilder = launcher.creatureMoveBuilder;
        this.projectileSource = launcher.projectileSource;
        this.damageByPlayer = launcher.damageByPlayer;
        this.setFromBuilder(builder);
    }

    private void setFromBuilder(@NotNull ProjectileBuilder builder) {
        this.dataManager.set(NAME, builder.getName());
        this.dataManager.set(MODEL, (byte) builder.getProjectileModel().ordinal());
        this.dataManager.set(SCALE, builder.getScale());
        this.dataManager.set(VERTICAL_ROTATE, builder.getRotateAlongPitch());
        this.dataManager.set(DESTROY_ON_HIT, !builder.getStayAfterImpact());
        this.dataManager.set(STRAIGHT_FLIGHT, builder.getStraightFlight());
        this.dataManager.set(IGNORE_WATER_DRAG, builder.getIgnoreWaterDrag());
        this.dataManager.set(STOP_AFTER_IMPACT, builder.getStopAfterImpact());
        this.dataManager.set(TRANSLUCENCY_GLOW, builder.getTranslucencyGlow());
        this.setNoGravity(builder.getStraightFlight());
        if (builder.getProjectileTrail() != null) this.dataManager.set(PARTICLE_TRAIL, ParticleBuilder.toNBT(builder.getProjectileTrail()));
        if (builder.getPropertyValueMap() != null) this.propertyValueMap = Map.copyOf(builder.getPropertyValueMap());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(NAME, "");
        this.dataManager.register(MODEL, (byte) 2);
        this.dataManager.register(PARTICLE_TRAIL, new NBTTagCompound());
        this.dataManager.register(SCALE, 1f);
        this.dataManager.register(VERTICAL_ROTATE, false);
        this.dataManager.register(DESTROY_ON_HIT, false);
        this.dataManager.register(STRAIGHT_FLIGHT, false);
        this.dataManager.register(IGNORE_WATER_DRAG, false);
        this.dataManager.register(STOP_AFTER_IMPACT, false);
        this.dataManager.register(STOPPED, false);
        this.dataManager.register(TRANSLUCENCY_GLOW, false);
    }

    //should help out in being able to aim at target dummies
    @Override
    @Nullable
    protected Entity findEntityOnPath(@NotNull Vec3d start, @NotNull Vec3d end) {
        if (this.isStopped()) return null;
        Entity closest = null;
        double closestDistance = start.squareDistanceTo(end);
        for (Entity candidate : HitboxBounds.candidates(this.world,
                this, this.getEntityBoundingBox().expand(this.motionX, this.motionY, this.motionZ).grow(1D), entity -> {
                    if (entity == null || entity.isDead || !EntitySelectors.NOT_SPECTATING.apply(entity)
                            || !this.projectileBuilder.getEntityHitPredicate().test(this, entity)) return false;
                    Entity parent = entity instanceof MultiPartEntityPart part ? (Entity) part.parent : entity;
                    return this.shootingEntity == null || !this.shootingEntity.isRidingSameEntity(parent);
                }
        )) {
            AxisAlignedBB bounds = HitboxBounds.of(candidate).grow(0.3f);
            RayTraceResult hit = bounds.calculateIntercept(start, end);
            if (hit == null) continue;
            double distance = start.squareDistanceTo(hit.hitVec);
            if (closest == null || distance < closestDistance) {
                closest = candidate;
                closestDistance = distance;
            }
        }
        return closest;
    }

    @Override
    protected void onHit(@NotNull RayTraceResult result) {
        if (!this.dataManager.get(STOP_AFTER_IMPACT)) {
            super.onHit(result);
            return;
        }
        if (this.world.isRemote || this.dataManager.get(STOPPED)) return;

        Vec3d position = result.hitVec;
        if (result.entityHit != null) {
            RayTraceResult contact = HitboxBounds.of(result.entityHit).grow(0.3D).calculateIntercept(
                    this.getPositionVector(), this.getPositionVector().add(this.getMotionVector())
            );
            if (contact != null) position = contact.hitVec;
        }
        // Keep the blast origin just outside the contacted surface.
        position = position.subtract(this.getMotionVector().normalize().scale(0.05D));
        this.setPosition(position.x, position.y, position.z);
        this.stop();
    }

    @Override
    public void onUpdate() {
        if (this.dataManager.get(STOPPED)) this.setVelocity(0D, 0D, 0D);
        Vec3d launchMotion = this.getMotionVector();
        super.onUpdate();

        if (this.dataManager.get(STRAIGHT_FLIGHT) && !this.dataManager.get(STOPPED) && !this.inGround && !this.isDead) {
            this.motionX = launchMotion.x;
            this.motionY = launchMotion.y;
            this.motionZ = launchMotion.z;
        }
        else if (this.dataManager.get(IGNORE_WATER_DRAG) && !this.dataManager.get(STOPPED) && this.isInWater() && !this.inGround && !this.isDead) {
            // Replace arrow water drag after RiftLibrary updates, preserving gravity and impact motion.
            double dragCorrection = (double) 0.99f / 0.6f;
            double gravity = this.hasNoGravity() ? 0D : 0.05f;
            this.motionX *= dragCorrection;
            this.motionY = (this.motionY + gravity) * dragCorrection - gravity;
            this.motionZ *= dragCorrection;
        }

        if (this.world.isRemote || this.isDead) return;
        if (this.projectileBuilder.getUpdateEffect() != null) this.projectileBuilder.getUpdateEffect().accept(this);
    }

    @Override
    public boolean isStopped() {
        return this.dataManager.get(STOPPED);
    }

    @Override
    public void stop() {
        this.dataManager.set(STOPPED, true);
        this.setNoGravity(true);
        this.setVelocity(0D, 0D, 0D);
        this.velocityChanged = true;
    }

    @Override
    public void setDead() {
        if (this.data != null) this.data.setVariable("variable.projectile_dead", 1D);
        super.setDead();
    }

    @Override
    public void launchProjectile(@NotNull ProjectileBuilder builder, @NotNull Entity target, float velocity, float inaccuracy) {
        if (this.world.isRemote || !target.isEntityAlive()) return;
        RiftProjectile projectile = new RiftProjectile(this, builder);
        Vec3d direction = ProjectileAimUtil.getLaunchVelocity(
                projectile.getPositionVector(), target.getEntityBoundingBox().getCenter(),
                velocity, builder.getStraightFlight()
        );
        if (direction.lengthSquared() <= 1E-8D) return;
        projectile.shoot(direction.x, direction.y, direction.z, velocity, inaccuracy);
        this.world.spawnEntity(projectile);
    }

    //-----mostly to ensure that projectile disappears when reloading world-----
    @Override
    public boolean writeToNBTOptional(@NotNull NBTTagCompound compound) {
        return false;
    }

    @Override
    public boolean writeToNBTAtomically(@NotNull NBTTagCompound compound) {
        return false;
    }

    //-----special client-friendly getters-----
    public boolean getTranslucencyGlow() {
        return this.dataManager.get(TRANSLUCENCY_GLOW);
    }

    @NotNull
    public String getName() {
        return this.dataManager.get(NAME);
    }

    public ProjectileBuilder.ProjectileModel getProjectileModel() {
        return ProjectileBuilder.ProjectileModel.values()[this.dataManager.get(MODEL)];
    }

    public float getProjectileScale() {
        return this.dataManager.get(SCALE);
    }

    public NBTTagCompound getParticleTrailNBT() {
        return this.dataManager.get(PARTICLE_TRAIL);
    }

    //-----properties management-----
    @SuppressWarnings("unchecked")
    public <I extends AbstractPropertyValue<?>> I getProperty(@NotNull String key) {
        if (!this.propertyValueMap.containsKey(key)) {
            throw new UnsupportedOperationException("Key " + key + " does not exist in property map for projectile " + this.getName() + "!");
        }
        return (I) this.propertyValueMap.get(key);
    }

    public <I> void setProperty(@NotNull String key, I value) {
        AbstractPropertyValue<I> propertyValue = this.getProperty(key);
        if (propertyValue.getHeldClass() != value.getClass()) {
            throw new UnsupportedOperationException("Key " + key + " does not represent given value " + value + "!");
        }
        propertyValue.setValue(value);
        //todo: make this able to sync to client as well
    }

    //-----from RiftLibProjectile-----
    @Override
    public void projectileImpactEffects(@Nullable EntityLivingBase hitEntity, @NotNull Vec3d hitPos) {
        //other effects
        if (this.projectileSource == ProjectileSourceType.CREATURE && this.projectileBuilder.getOnImpactFromCreatureEffect() != null) {
            this.projectileBuilder.getOnImpactFromCreatureEffect().accept(this.getCreatureShooter(), this, hitEntity, hitPos);
        }
        else if (this.projectileSource == ProjectileSourceType.PLAYER && this.projectileBuilder.getOnImpactFromPlayerEffect() != null) {
            this.projectileBuilder.getOnImpactFromPlayerEffect().accept(this.getPlayerShooter(), this, hitEntity, hitPos);
        }
        else if (this.projectileSource == ProjectileSourceType.DISPENSER && this.projectileBuilder.getOnImpactFromDispenserEffect() != null) {
            this.projectileBuilder.getOnImpactFromDispenserEffect().accept(this, hitEntity, hitPos);
        }
    }

    @Override
    @NotNull
    public DamageSource getDamageSource() {
        Element element;
        if (this.shootingEntity instanceof ICreature creature && this.creatureMoveBuilder.getElementProvider() != null) {
            element = this.creatureMoveBuilder.getElementProvider().apply(creature);
        }
        else element = this.creatureMoveBuilder.getElement();
        return RiftDamage.getElementDamageSource(
                "arrow", this, this.shootingEntity == null ? this : this.shootingEntity,
                element
        ).setProjectile();
    }

    @Override
    public double getDamage() {
        if (this.projectileSource == ProjectileSourceType.PLAYER && this.damageByPlayer != null) {
            return this.damageByPlayer.apply(this.getPlayerShooter());
        }
        else if (this.projectileSource == ProjectileSourceType.CREATURE && this.shootingEntity instanceof RiftCreature shooter) {
            return CreatureMoveHelper.calculateDamage(shooter, null, this.creatureMoveBuilder);
        }
        return 0;
    }

    @Override
    public double getDamageMultiplierFromVelocity() {
        return 0D;
    }

    @Override
    public boolean canSelfDestroyUponHit() {
        return this.dataManager.get(DESTROY_ON_HIT);
    }

    @Override
    public boolean canRotateVertically() {
        return this.dataManager.get(VERTICAL_ROTATE);
    }

    @Override
    public void initializeAnimationData(@NotNull AnimationDataProjectile animData) {
        animData.setScale(this.getProjectileScale());
        animData.setVariable("variable.projectile_dead", this.isDead ? 1D : 0D);

        NBTTagCompound particleTrailNBT = this.getParticleTrailNBT();
        if (!particleTrailNBT.isEmpty()) {
            animData.addParticleEffect(ParticleBuilder.fromNBT(particleTrailNBT), "center");
        }
    }

    @Override
    @NotNull
    public AnimationDataProjectile getAnimationData() {
        if (this.data == null) this.data = new AnimationDataProjectile(this);
        return this.data;
    }

    @Override
    public SoundEvent getOnProjectileHitSound() {
        return this.projectileBuilder.getImpactSoundEvent();
    }

    //-----other IProjectile stuff-----
    @Override
    public void playSound(@Nullable SoundEvent sound, @NotNull SoundCategory category, float volume, float pitch) {
        Vec3d position = this.getPositionVector();
        this.getEntityWorld().playSound(null, position.x, position.y, position.z, sound, category, volume, pitch);
    }

    @Override
    public Random getRNG() {
        return this.world.rand;
    }

    public boolean isOnGround() {
        return this.onGround;
    }

    @Nullable
    public ICreature getCreatureShooter() {
        return (ICreature) this.shootingEntity;
    }

    @Nullable
    public EntityPlayer getPlayerShooter() {
        return (EntityPlayer) this.shootingEntity;
    }

    @NotNull
    @Override
    public Vec3d getMotionVector() {
        return new Vec3d(this.motionX, this.motionY, this.motionZ);
    }

    private enum ProjectileSourceType {
        CREATURE,
        PLAYER,
        DISPENSER
    }
}
