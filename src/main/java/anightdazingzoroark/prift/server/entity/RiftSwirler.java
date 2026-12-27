package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.swirler.RiftSwirlerBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.entity.creature.CreatureBlockQuery;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityNonLiving;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A particle swirler configured by its launching move.
 * */
public class RiftSwirler extends Entity implements IAnimatable<AnimationDataEntityNonLiving>, IEntityAdditionalSpawnData {
    @NotNull
    private RiftSwirlerBuilder swirlerBuilder = new RiftSwirlerBuilder();
    @NotNull
    private Element element = Element.NEUTRAL;

    @Nullable
    private RiftCreature creator;
    @Nullable
    private CreatureMoveBuilder move;
    private double damage;
    private double travelledDistance;
    @NotNull
    private final Set<UUID> hitEntities = new HashSet<>();
    @NotNull
    private Set<EntityLivingBase> trappedEntities = new HashSet<>();
    @Nullable
    private Vec3d clientTarget;
    private int interpolationTicks;
    @Nullable
    private AnimationDataEntityNonLiving animationData;

    public RiftSwirler(@NotNull World world) {
        super(world);
        this.setSize(1f, 1f);
        this.stepHeight = 1f;
        this.isImmuneToFire = true;
    }

    public RiftSwirler(
            @NotNull RiftCreature creator, @NotNull RiftSwirlerBuilder builder, @NotNull CreatureMoveBuilder move,
            @NotNull Vec3d origin, @NotNull Vec3d direction
    ) {
        this(creator.world);
        this.swirlerBuilder = builder;
        this.setSize(builder.getCollisionWidth(), builder.getCollisionHeight());
        this.setNoGravity(builder.getSpeed() <= 1E-8D);
        this.creator = creator;
        this.move = move;
        this.damage = CreatureMoveHelper.calculateDamage(creator, null, move);
        if (move.getElementProvider() != null) this.element = move.getElementProvider().apply(creator);
        else this.element = move.getElement();
        this.setPosition(origin.x, origin.y, origin.z);
        Vec3d velocity = new Vec3d(direction.x, 0D, direction.z).normalize().scale(builder.getSpeed());
        this.motionX = velocity.x;
        this.motionZ = velocity.z;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.isDead) return;
        if (this.world.isRemote) {
            double nextX = this.posX + this.motionX;
            double nextY = this.posY + this.motionY;
            double nextZ = this.posZ + this.motionZ;
            if (this.clientTarget != null && this.interpolationTicks > 0) {
                this.clientTarget = this.clientTarget.add(this.motionX, this.motionY, this.motionZ);
                this.setPosition(
                        MathUtil.slopeResult(1D, true, 0D, this.interpolationTicks, nextX, this.clientTarget.x),
                        MathUtil.slopeResult(1D, true, 0D, this.interpolationTicks, nextY, this.clientTarget.y),
                        MathUtil.slopeResult(1D, true, 0D, this.interpolationTicks, nextZ, this.clientTarget.z)
                );
                this.interpolationTicks--;
            }
            else this.setPosition(nextX, nextY, nextZ);
            return;
        }
        if (this.creator == null || this.move == null || this.travelledDistance >= this.swirlerBuilder.getMaximumDistance()
                || this.ticksExisted >= this.swirlerBuilder.getLifetime()) {
            this.setDead();
            return;
        }
        if (this.ticksExisted == 1 && !this.swirlerBuilder.getLoopingSound().isEmpty()) {
            RiftLibSoundHelper.playLoopingSound(this,
                    RiftSounds.getSound(this.swirlerBuilder.getLoopingSound()),
                    SoundCategory.NEUTRAL);
        }

        if (this.swirlerBuilder.getSpeed() <= 1E-8D) {
            AxisAlignedBB damageBounds = getDamageBounds(this.getPositionVector(), this.swirlerBuilder);
            if (this.swirlerBuilder.getVortex()) {
                if (this.ticksExisted % 20 == 0) this.hitEntities.clear();
                double radius = this.swirlerBuilder.getRadius();
                double horizontalPullRadius = Math.max(radius, this.swirlerBuilder.getVortexPullRadius());
                double horizontalExpansion = horizontalPullRadius - radius;
                Set<EntityLivingBase> nearby = new HashSet<>(this.world.getEntitiesWithinAABB(
                        EntityLivingBase.class, damageBounds.grow(horizontalExpansion,
                                this.swirlerBuilder.getVortexPullVerticalRange(), horizontalExpansion)));
                nearby.addAll(this.trappedEntities);
                for (EntityLivingBase living : nearby) {
                    if (!living.isEntityAlive() || !EntitySelectors.NOT_SPECTATING.apply(living)
                            || living.getLowestRidingEntity() == this.creator.getLowestRidingEntity()
                            || this.creator.isRelatedToEntity(living)) {
                        this.trappedEntities.remove(living);
                        continue;
                    }
                    Vec3d offset = living.getPositionVector().subtract(this.getPositionVector());
                    double distance = Math.sqrt(offset.x * offset.x + offset.z * offset.z);
                    double pullRadius = horizontalPullRadius + living.width * 0.5D;
                    if (!this.trappedEntities.contains(living) && distance > pullRadius) continue;
                    if (distance <= radius + living.width * 0.5D && damageBounds.intersects(living.getEntityBoundingBox())) {
                        this.trappedEntities.add(living);
                    }

                    double targetY = this.posY + Math.max(0D, (this.swirlerBuilder.getHeight() - living.height) * 0.5D);
                    if (this.trappedEntities.contains(living)) {
                        double confinementRadius = Math.max(0.25D, radius - living.width * 0.5D);
                        double confinedY = Math.clamp(living.posY, this.posY,
                                this.posY + Math.max(0D, this.swirlerBuilder.getHeight() - living.height));
                        if (distance > confinementRadius || living.posY != confinedY) {
                            double scale = Math.min(1D, confinementRadius / Math.max(distance, 1E-8D));
                            living.setPosition(this.posX + offset.x * scale, confinedY, this.posZ + offset.z * scale);
                            offset = living.getPositionVector().subtract(this.getPositionVector());
                        }
                        living.motionX = -offset.x * 0.2D - offset.z * 0.15D;
                        living.motionZ = -offset.z * 0.2D + offset.x * 0.15D;
                        if (this.hitEntities.add(living.getUniqueID())) {
                            living.attackEntityFrom(RiftDamage.getElementDamageSource("mob", this, this.creator, this.element), (float) this.damage);
                        }
                    }
                    else {
                        living.motionX -= offset.x / Math.max(distance, 1E-8D) * 0.12D;
                        living.motionZ -= offset.z / Math.max(distance, 1E-8D) * 0.12D;
                    }
                    living.motionY = Math.clamp((targetY - living.posY) * 0.2D, -0.25D, 0.25D);
                    living.fallDistance = 0f;
                    living.velocityChanged = true;
                }
                return;
            }
            for (EntityLivingBase living : this.world.getEntitiesWithinAABB(
                    EntityLivingBase.class, damageBounds,
                    living -> living != null && living.isEntityAlive() && EntitySelectors.NOT_SPECTATING.apply(living)
                            && living != this.creator && living != this.creator.getControllingPassenger()
                            && !this.creator.isRelatedToEntity(living)
            )) {
                if (!this.hitEntities.add(living.getUniqueID())) continue;
                living.attackEntityFrom(RiftDamage.getElementDamageSource("mob", this, this.creator, this.element), (float) this.damage);
            }
            return;
        }

        Vec3d velocity = new Vec3d(this.motionX, 0D, this.motionZ);
        double speed = Math.sqrt(velocity.lengthSquared());
        if (speed <= 1E-8D) {
            this.setDead();
            return;
        }
        Vec3d movement = velocity.scale(Math.min(speed, this.swirlerBuilder.getMaximumDistance() - this.travelledDistance) / speed);
        if (!this.hasNoGravity()) this.motionY -= 0.08D;
        boolean canBreakBlocks = this.swirlerBuilder.getBreaksBlocks() && ForgeEventFactory.getMobGriefingEvent(this.world, this.creator);
        AxisAlignedBB bounds = this.getEntityBoundingBox();
        AxisAlignedBB sweep = bounds.expand(movement.x, this.motionY, movement.z).expand(0D, this.stepHeight, 0D);
        List<AxisAlignedBB> collisions = new ArrayList<>();
        List<AxisAlignedBB> barriers = new ArrayList<>();
        for (BlockPos position : BlockPos.getAllInBoxMutable(new BlockPos(sweep.minX, sweep.minY - 1D, sweep.minZ),
                new BlockPos(Math.ceil(sweep.maxX) - 1D, Math.ceil(sweep.maxY) - 1D, Math.ceil(sweep.maxZ) - 1D))) {
            IBlockState state = this.world.getBlockState(position);
            List<AxisAlignedBB> blockCollisions = new ArrayList<>();
            state.addCollisionBoxToList(this.world, position, sweep, blockCollisions, this, false);
            collisions.addAll(blockCollisions);
            if (!canBreakBlocks || !canBreakBlock(this.world, position, state, this.swirlerBuilder.getFireEffects())) barriers.addAll(blockCollisions);
        }
        if (barriers.stream().anyMatch(bounds::intersects)) {
            this.setDead();
            return;
        }

        //floors and ceilings constrain gravity, including flammable surfaces such as wooden floors
        double vertical = this.motionY;
        for (AxisAlignedBB collision : collisions) vertical = collision.calculateYOffset(bounds, vertical);
        boolean grounded = this.motionY < 0D && vertical != this.motionY;
        AxisAlignedBB horizontalStart = bounds.offset(0D, vertical, 0D);
        double progress = 1D;
        boolean blocked = false;
        for (AxisAlignedBB barrier : barriers) {
            double contact = contactProgress(horizontalStart, barrier, movement);
            if (contact <= progress) {
                progress = contact;
                blocked = true;
            }
        }

        double stepUp = 0D;
        double stepDown = 0D;
        if (blocked && (this.onGround || grounded)) {
            double clearance = this.stepHeight;
            for (AxisAlignedBB collision : collisions) clearance = collision.calculateYOffset(horizontalStart, clearance);
            AxisAlignedBB stepped = horizontalStart.offset(0D, clearance, 0D);
            double stepProgress = 1D;
            boolean stepBlocked = false;
            for (AxisAlignedBB barrier : barriers) {
                double contact = contactProgress(stepped, barrier, movement);
                if (contact <= stepProgress) {
                    stepProgress = contact;
                    stepBlocked = true;
                }
            }
            if (stepProgress > progress) {
                stepUp = clearance;
                horizontalStart = stepped;
                progress = stepProgress;
                blocked = stepBlocked;
                AxisAlignedBB stepEnd = stepped.offset(movement.x * progress, 0D, movement.z * progress);
                stepDown = -clearance;
                for (AxisAlignedBB collision : collisions) stepDown = collision.calculateYOffset(stepEnd, stepDown);
                grounded = stepDown > -clearance;
            }
        }

        if (blocked && progress <= 1E-8D) {
            this.setDead();
            return;
        }
        Vec3d actualMovement = movement.scale(progress);
        AxisAlignedBB destination = horizontalStart.offset(actualMovement.x, stepDown, actualMovement.z);
        AxisAlignedBB damageBounds = getDamageBounds(this.getPositionVector(), this.swirlerBuilder);
        AxisAlignedBB damageStart = damageBounds.offset(0D, vertical + stepUp, 0D);
        AxisAlignedBB damageEnd = damageStart.offset(actualMovement.x, stepDown, actualMovement.z);
        List<AxisAlignedBB> damageVerticalSweeps = List.of(
                damageBounds.expand(0D, vertical + stepUp, 0D),
                damageEnd.expand(0D, -stepDown, 0D)
        );
        AxisAlignedBB damageArea = damageStart.expand(actualMovement.x, 0D, actualMovement.z)
                .union(damageVerticalSweeps.getFirst()).union(damageVerticalSweeps.getLast());
        for (EntityLivingBase target : this.world.getEntitiesWithinAABB(EntityLivingBase.class, damageArea)) {
            if (!target.isEntityAlive()
                    || target.getLowestRidingEntity() == this.creator.getLowestRidingEntity()
                    || this.creator.isRelatedToEntity(target) || this.hitEntities.contains(target.getUniqueID())
                    || (contactProgress(damageStart, target.getEntityBoundingBox(), actualMovement) > 1D
                    && damageVerticalSweeps.stream().noneMatch(box -> box.intersects(target.getEntityBoundingBox())))
            ) {
                continue;
            }
            this.hitEntities.add(target.getUniqueID());
            Element element;
            if (this.move.getElementProvider() != null) {
                element = this.move.getElementProvider().apply(this.creator);
            }
            else element = this.move.getElement();
            if (target.attackEntityFrom(RiftDamage.getElementDamageSource("mob", this, this.creator, element), (float) this.damage)
                    && this.swirlerBuilder.getFireEffects()
            ) {
                target.setFire(5);
            }
        }

        this.setPosition(this.posX + actualMovement.x, destination.minY, this.posZ + actualMovement.z);
        this.onGround = grounded;
        this.collidedHorizontally = blocked;
        this.collidedVertically = vertical != this.motionY || stepUp + stepDown > 0D;
        this.collided = this.collidedHorizontally || this.collidedVertically;
        if (this.collidedVertically) this.motionY = 0D;
        else this.motionY *= 0.98D;
        this.travelledDistance += Math.sqrt(actualMovement.lengthSquared());
        if (canBreakBlocks) {
            //include supporting blocks directly below the storm, without reaching blocks behind a wall
            AxisAlignedBB breakingStart = damageStart.grow(0D, 0.01D, 0D);
            for (BlockPos position : BlockPos.getAllInBoxMutable(
                    new BlockPos(damageArea.minX, damageArea.minY - 0.01D, damageArea.minZ),
                    new BlockPos(Math.ceil(damageArea.maxX) - 1D, Math.ceil(damageArea.maxY) - 1D, Math.ceil(damageArea.maxZ) - 1D))
            ) {
                IBlockState state = this.world.getBlockState(position);
                if (!canBreakBlock(this.world, position, state, this.swirlerBuilder.getFireEffects())) continue;
                AxisAlignedBB blockBounds = new AxisAlignedBB(position);
                if (contactProgress(breakingStart, blockBounds, actualMovement) <= 1D
                        || damageVerticalSweeps.stream().anyMatch(box -> box.grow(0D, 0.01D, 0D).intersects(blockBounds))
                ) {
                    CreatureBlockQuery.destroyBlock(this.world, position, state);
                }
            }
            if (this.swirlerBuilder.getFireEffects()) {
                for (BlockPos position : BlockPos.getAllInBoxMutable(
                        new BlockPos(damageArea.minX, damageArea.minY - 2D, damageArea.minZ),
                        new BlockPos(Math.ceil(damageArea.maxX) - 1D, damageArea.minY + 1D, Math.ceil(damageArea.maxZ) - 1D))) {
                    if (this.world.isAirBlock(position) && Blocks.FIRE.canPlaceBlockAt(this.world, position)) {
                        this.world.setBlockState(position, Blocks.FIRE.getDefaultState(), 3);
                    }
                }
            }
        }
        if (blocked || this.travelledDistance >= this.swirlerBuilder.getMaximumDistance() - 1E-8D) this.setDead();
    }

    @NotNull
    public static AxisAlignedBB getDamageBounds(@NotNull Vec3d position, @NotNull RiftSwirlerBuilder builder) {
        return new AxisAlignedBB(
                position.x - builder.getRadius(), position.y, position.z - builder.getRadius(),
                position.x + builder.getRadius(), position.y + builder.getHeight(), position.z + builder.getRadius()
        );
    }

    /**
     * Returns a finite sentinel beyond the movement when the swept volumes do not meet.
     * */
    public static double contactProgress(@NotNull AxisAlignedBB moving, @NotNull AxisAlignedBB collider, @NotNull Vec3d movement) {
        if (!moving.expand(movement.x, movement.y, movement.z).intersects(collider)) return 2D;
        if (moving.intersects(collider)) return 0D;
        if (movement.lengthSquared() <= 1E-12D) return 2D;
        Vec3d center = moving.getCenter();
        AxisAlignedBB expanded = collider.grow(
                (moving.maxX - moving.minX) * 0.5D,
                (moving.maxY - moving.minY) * 0.5D,
                (moving.maxZ - moving.minZ) * 0.5D
        );
        RayTraceResult contact = expanded.calculateIntercept(center, center.add(movement));
        if (contact == null) return 2D;
        return Math.clamp(center.distanceTo(contact.hitVec) / Math.sqrt(movement.lengthSquared()), 0D, 1D);
    }

    public static boolean canBreakBlock(
            @NotNull World world, @NotNull BlockPos position, @NotNull IBlockState state, boolean fiery
    ) {
        if (fiery) {
            for (EnumFacing face : EnumFacing.values()) {
                if (state.getBlock().isFlammable(world, position, face)) return true;
            }
            return false;
        }
        float hardness = state.getBlockHardness(world, position);
        return hardness > 0f && hardness <= 1f;
    }


    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int ticks, boolean teleport) {
        if (teleport && this.getDistanceSq(x, y, z) > 16D) {
            this.setPosition(x, y, z);
            this.clientTarget = null;
            this.interpolationTicks = 0;
        }
        else {
            this.clientTarget = new Vec3d(x, y, z);
            this.interpolationTicks = Math.max(1, ticks);
        }
    }

    @Override
    public void writeSpawnData(@NotNull ByteBuf buffer) {
        buffer.writeDouble(this.motionX);
        buffer.writeDouble(this.motionY);
        buffer.writeDouble(this.motionZ);
        buffer.writeInt(this.ticksExisted);
        buffer.writeDouble(this.swirlerBuilder.getSpeed());
        buffer.writeDouble(this.swirlerBuilder.getMaximumDistance());
        buffer.writeDouble(this.swirlerBuilder.getRadius());
        buffer.writeFloat(this.swirlerBuilder.getHeight());
        buffer.writeFloat(this.swirlerBuilder.getCollisionWidth());
        buffer.writeFloat(this.swirlerBuilder.getCollisionHeight());
        buffer.writeInt(this.swirlerBuilder.getLifetime());
        buffer.writeInt(this.swirlerBuilder.getEmissionTicks());
        buffer.writeBoolean(this.swirlerBuilder.getFireEffects());
        buffer.writeBoolean(this.swirlerBuilder.getBreaksBlocks());
        buffer.writeInt(this.swirlerBuilder.getCount());
        buffer.writeBoolean(this.swirlerBuilder.getSpawnAtTarget());
        buffer.writeBoolean(this.swirlerBuilder.getVortex());
        buffer.writeDouble(this.swirlerBuilder.getVortexPullRadius());
        buffer.writeDouble(this.swirlerBuilder.getVortexPullVerticalRange());
        ByteBufUtils.writeUTF8String(buffer, this.swirlerBuilder.getLoopingSound());
        buffer.writeInt(this.swirlerBuilder.getParticles().size());
        for (ParticleBuilder particle : this.swirlerBuilder.getParticles()) {
            ByteBufUtils.writeTag(buffer, ParticleBuilder.toNBT(particle));
        }
    }

    @Override
    public void readSpawnData(@NotNull ByteBuf buffer) {
        this.setVelocity(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        this.ticksExisted = buffer.readInt();
        this.swirlerBuilder = new RiftSwirlerBuilder()
                .setSpeed(buffer.readDouble())
                .setMaximumDistance(buffer.readDouble())
                .setRadius(buffer.readDouble())
                .setHeight(buffer.readFloat())
                .setCollisionWidth(buffer.readFloat())
                .setCollisionHeight(buffer.readFloat())
                .setLifetime(buffer.readInt())
                .setEmissionTicks(buffer.readInt())
                .setFireEffects(buffer.readBoolean())
                .setBreaksBlocks(buffer.readBoolean())
                .setCount(buffer.readInt())
                .setSpawnAtTarget(buffer.readBoolean())
                .setVortex(buffer.readBoolean())
                .setVortexPullRange(buffer.readDouble(), buffer.readDouble())
                .setLoopingSound(ByteBufUtils.readUTF8String(buffer));
        ParticleBuilder[] particles = new ParticleBuilder[buffer.readInt()];
        for (int index = 0; index < particles.length; index++) {
            NBTTagCompound particle = ByteBufUtils.readTag(buffer);
            if (particle == null) throw new IllegalArgumentException("Missing swirler particle configuration");
            particles[index] = ParticleBuilder.fromNBT(particle);
        }
        this.swirlerBuilder.setParticles(particles);
        this.setSize(this.swirlerBuilder.getCollisionWidth(), this.swirlerBuilder.getCollisionHeight());
        this.setNoGravity(this.swirlerBuilder.getSpeed() <= 1E-8D);
    }

    @Override
    public void setDead() {
        if (this.isDead) return;
        if (!this.swirlerBuilder.getLoopingSound().isEmpty()) {
            RiftLibSoundHelper.stopLoopingSound(this, RiftSounds.getSound(this.swirlerBuilder.getLoopingSound()), SoundCategory.NEUTRAL);
        }
        if (this.animationData != null) this.animationData.setVariable("variable.storm_dissipating", 1D);
        super.setDead();
    }

    @Override
    protected void readEntityFromNBT(@NotNull NBTTagCompound compound) {
        this.setDead();
    }

    @Override
    protected void writeEntityToNBT(@NotNull NBTTagCompound compound) {
    }

    @Override
    public boolean writeToNBTOptional(@NotNull NBTTagCompound compound) {
        return false;
    }

    @Override
    public boolean writeToNBTAtomically(@NotNull NBTTagCompound compound) {
        return false;
    }

    //---animation stuff---
    @Override
    @NotNull
    public AnimationDataEntityNonLiving getAnimationData() {
        if (this.animationData == null) this.animationData = new AnimationDataEntityNonLiving(this);
        return this.animationData;
    }

    @NotNull
    public RiftSwirlerBuilder getSwirlerBuilder() {
        return this.swirlerBuilder;
    }

    @Override
    public void initializeAnimationData(@NotNull AnimationDataEntityNonLiving animationData) {
        animationData.setVariable("variable.storm_radius", this.swirlerBuilder.getRadius());
        animationData.setVariable("variable.storm_height", this.swirlerBuilder.getHeight());
        animationData.setVariable("variable.storm_dissipating", this.isDead ? 1D : 0D);
        animationData.addOnUpdateAnimationValue("variable.storm_emitting",
                () -> this.isDead || this.ticksExisted >= this.swirlerBuilder.getEmissionTicks() ? 0D : 1D);
        for (ParticleBuilder particle : this.swirlerBuilder.getParticles()) {
            animationData.addParticleEffect(particle, "base");
        }
    }
}
