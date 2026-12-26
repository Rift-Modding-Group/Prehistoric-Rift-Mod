package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureSprintBuilder;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.api.util.TriConsumer;
import anightdazingzoroark.prift.server.entity.ai.RiftAvoidStinkBomb;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything relating to managing a creature's sprint happens here.
 */
public class RiftCreatureSprintHelper {
    @NotNull
    private final RiftCreature creature;
    @NotNull
    private final List<EntityLivingBase> hitEntities = new ArrayList<>();
    private int sprintTicks;
    private boolean riddenSprint;
    private boolean sprintedInFlight;
    private boolean touchingSolidBlock;

    public RiftCreatureSprintHelper(@NotNull RiftCreature creature) {
        this.creature = creature;
    }

    public void setSprintingFromRider(@NotNull EntityPlayer rider, boolean sprinting) {
        if (this.creature.world.isRemote || this.creature.getControllingPassenger() != rider) return;
        boolean shouldSprint = sprinting && this.creature.riderCanControl() && !this.creature.isLeaping()
                && this.creature.getStamina() > 0f && this.canSprint();
        if (shouldSprint) {
            if (!this.creature.isSprinting()) this.beginSprint(true, true);
        }
        else this.endSprint();
    }

    /**
     * Advances either controller's sprint through the same hit detection and duration tracking.
     */
    public void updateSprint(@NotNull UpdatePhase phase) {
        // Landing can clear the flight flag during movement, before the server checks impacts.
        if (!this.creature.world.isRemote && this.creature.isSprinting() && this.creature.isFlying()) {
            this.sprintedInFlight = true;
        }
        if (phase == UpdatePhase.TRAVEL) {
            if (this.creature.isSprinting() && this.creature.isBeingRidden()
                    && !this.canTurnWhileSprinting() && this.creature.riderCanControl()
            ) {
                this.creature.rotationYaw = this.creature.renderYawOffset;
            }
            return;
        }
        if (this.creature.world.isRemote) return;
        if (this.creature.getSprintCooldown() > 0) {
            this.setCooldown(this.creature.getSprintCooldown() - 1);
        }
        if (this.riddenSprint && (!this.creature.isBeingRidden() || !this.creature.isSprinting()
                || !this.creature.riderCanControl() || this.creature.isLeaping() || this.creature.getStamina() <= 0f)
        ) {
            this.endSprint();
            return;
        }
        if (!this.creature.isSprinting()) return;

        int elapsedTicks = ++this.sprintTicks;
        // An escape sprint should not damage or freeze anything in the flight path.
        if (RiftAvoidStinkBomb.shouldSprintAway(this.creature)) return;
        CreatureSprintBuilder sprint = this.creature.getPhaseConfiguration().getSprint();
        TriConsumer<ICreature, Integer, RayTraceResult> effect = sprint.getOnSprintHitEffect();
        RayTraceResult blockHit = null;
        List<EntityLivingBase> newlyHitEntities = new ArrayList<>();
        List<AnimatedBoundingBox> frontZones = this.creature.getAnimationData().getAnimatedBoundingBoxesByTag().get("frontZone");

        //find entities in front zone to hit
        if (frontZones != null) {
            for (AnimatedBoundingBox frontZone : frontZones) {
                AxisAlignedBB frontBounds = this.creature.getAnimationData().getWorldSpaceAABB(frontZone.getName());
                if (frontBounds == null) continue;
                if (effect != null) blockHit = this.findBlockHit(frontBounds, blockHit);

                for (EntityLivingBase hitEntity : this.creature.world.getEntitiesWithinAABB(EntityLivingBase.class, frontBounds)) {
                    if (hitEntity == this.creature
                            || newlyHitEntities.contains(hitEntity)
                            || this.hitEntities.contains(hitEntity)
                            || !hitEntity.isEntityAlive()
                            || this.creature.isRelatedToEntity(hitEntity)
                    ) {
                        continue;
                    }
                    newlyHitEntities.add(hitEntity);
                }
            }
        }

        // Resolve terrain contact before a custom hit effect can change the terrain.
        boolean breakBlocks = sprint.getBreakBlocksOnSprint();
        boolean hitBreakableBlocks = this.riddenSprint && breakBlocks && this.creature.hasBreakableBlocksInFront();
        if (effect != null) {
            // Vanilla stops the body flush against walls, ceilings and landing surfaces.
            boolean verticalImpact = this.creature.collidedVertically
                    && (!this.creature.onGround || this.sprintedInFlight || this.creature.posY < this.creature.prevPosY);
            if (this.creature.collidedHorizontally || verticalImpact) {
                AxisAlignedBB bounds = this.creature.getEntityBoundingBox();
                if (this.creature.collidedHorizontally) bounds = bounds.grow(1E-5D, 0D, 1E-5D);
                if (verticalImpact) bounds = bounds.expand(0D, this.creature.onGround ? -1E-5D : 1E-5D, 0D);
                blockHit = this.findBlockHit(bounds, blockHit);
            }
        }

        //deal damage to and knock back aforementioned hit entities
        for (EntityLivingBase hitEntity : newlyHitEntities) {
            this.creature.attackEntityFromSprint(hitEntity);

            double displacementX = hitEntity.posX - this.creature.posX;
            double displacementZ = hitEntity.posZ - this.creature.posZ;
            double horizontalDisplacement = Math.sqrt(displacementX * displacementX + displacementZ * displacementZ);
            if (horizontalDisplacement <= 1E-5D) {
                double yawRadians = Math.toRadians(this.creature.rotationYaw);
                displacementX = -Math.sin(yawRadians);
                displacementZ = Math.cos(yawRadians);
                horizontalDisplacement = 1D;
            }
            hitEntity.addVelocity(
                    displacementX / horizontalDisplacement * 2D,
                    0.5D,
                    displacementZ / horizontalDisplacement * 2D
            );
            hitEntity.velocityChanged = true;
            if (effect != null) {
                effect.accept(this.creature, elapsedTicks, new RayTraceResult(hitEntity, hitEntity.getEntityBoundingBox().getCenter()));
            }
        }
        this.hitEntities.addAll(newlyHitEntities);

        if (effect != null && blockHit != null && !this.touchingSolidBlock) effect.accept(this.creature, elapsedTicks, blockHit);
        this.touchingSolidBlock = blockHit != null;

        boolean stopSprint = this.sprintedInFlight && this.creature.onGround && this.creature.collidedVertically;
        // Stop at the original contact even if the custom effect removed the obstacle.
        if (!breakBlocks && blockHit != null) stopSprint = true;
        if (this.riddenSprint) {
            if (hitBreakableBlocks) this.creature.breakBlocksInFrontInPathing();
            stopSprint |= !newlyHitEntities.isEmpty() || hitBreakableBlocks || !this.canContinueSprinting();
        }
        if (stopSprint) this.endSprint(true);
    }

    @Nullable
    private RayTraceResult findBlockHit(@NotNull AxisAlignedBB bounds, @Nullable RayTraceResult closest) {
        Vec3d center = this.creature.getEntityBoundingBox().getCenter();
        BlockPos minimum = new BlockPos(bounds.minX, bounds.minY - 1D, bounds.minZ);
        BlockPos maximum = new BlockPos(Math.ceil(bounds.maxX) - 1D, Math.ceil(bounds.maxY) - 1D, Math.ceil(bounds.maxZ) - 1D);
        List<AxisAlignedBB> collisions = new ArrayList<>();
        for (BlockPos pos : BlockPos.getAllInBoxMutable(minimum, maximum)) {
            IBlockState state = this.creature.world.getBlockState(pos);
            if (!state.getMaterial().isSolid()) continue;
            collisions.clear();
            state.addCollisionBoxToList(this.creature.world, pos, bounds, collisions, this.creature, false);
            for (AxisAlignedBB collision : collisions) {
                RayTraceResult hit = collision.calculateIntercept(center, collision.getCenter());
                if (hit == null) continue;
                if (closest == null || center.squareDistanceTo(hit.hitVec) < center.squareDistanceTo(closest.hitVec)) {
                    closest = new RayTraceResult(hit.hitVec, hit.sideHit, pos.toImmutable());
                }
            }
        }
        return closest;
    }

    public void beginSprint(boolean sprinting, boolean riddenSprint) {
        this.sprintTicks = 0;
        this.hitEntities.clear();
        this.sprintedInFlight = false;
        this.touchingSolidBlock = false;
        this.riddenSprint = sprinting && riddenSprint;
        if (this.riddenSprint && !this.canTurnWhileSprinting()) {
            this.creature.rotationYaw = this.creature.renderYawOffset;
        }
        this.creature.setSprinting(sprinting);
    }

    public boolean canContinueSprinting() {
        return this.creature.isSprinting()
                && this.sprintTicks < this.creature.getPhaseConfiguration().getSprint().getMaxSprintTicks() && !this.creature.collidedHorizontally;
    }

    /**
     * Ordinary interruptions charge a cooldown for an advanced rider sprint. AI cooldowns
     * normally belong to the move ticker, except when a landing ends the sprint immediately.
     * */
    public void endSprint() {
        this.endSprint(this.riddenSprint && this.sprintTicks > 0);
    }

    public void endSprint(boolean startCooldown) {
        if (startCooldown) {
            if (this.riddenSprint) this.setCooldown(this.getRiddenSprintCooldown(this.sprintTicks));
            else this.resetCooldown();
        }
        this.creature.setSprinting(false);
        this.sprintTicks = 0;
        this.hitEntities.clear();
        this.riddenSprint = false;
    }

    public int getRiddenSprintCooldown(int sprintTicks) {
        CreatureSprintBuilder sprint = this.creature.getPhaseConfiguration().getSprint();
        return (int) Math.ceil(MathUtil.slopeResult(
                sprintTicks, true,
                0, sprint.getMaxSprintTicks(),
                0D, Math.max(0, sprint.getSprintCooldown())
        ));
    }

    public boolean canSprint() {
        return this.creature.getNavigationBuilder().getCanSprint() && this.creature.getSprintCooldown() == 0;
    }

    public void setCooldown(int cooldown) {
        this.creature.setSprintCooldown(cooldown);
    }

    public void removeCooldown() {
        this.setCooldown(0);
    }

    public void resetCooldown() {
        this.setCooldown(this.creature.getPhaseConfiguration().getSprint().getSprintCooldown());
    }

    public boolean canTurnWhileSprinting() {
        // Only the server tracks which controller started the sprint.
        return (this.creature.world.isRemote || this.riddenSprint)
                && this.creature.getPhaseConfiguration().getSprint().getCanTurnWhileSprinting()
                && this.creature.riderCanControl();
    }

    /**
     * Selects which creature update hook is calling the helper, keeping sprint progression from advancing twice per tick.
     * */
    public enum UpdatePhase {
        //called from onLivingUpdate for server cooldowns, AI or rider sprint progression, and hit detection.
        TICK,
        //called from travel to align ridden sprint direction on either side without advancing its lifetime.
        TRAVEL
    }
}
