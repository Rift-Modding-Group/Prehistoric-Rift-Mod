package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder.CometDive;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.effect.RiftStunnedEffect;
import anightdazingzoroark.prift.server.entity.RiftDamage;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import anightdazingzoroark.prift.server.spawning.RiftInvasion;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class RiftCometDiveHelper {
    public static final String POSE = "CometPose";
    public static final String PITCH = "CometPitch";
    public static final int WINDUP_TICKS = 14;
    public static final int WARNING_TICKS = 200;
    public static final int ATTACK_DIVE_TICKS = 60;
    public static final int LANDING_TICKS = 12;
    private static final int FLIP_TICKS = 5;
    private static final double SPEED = 343D / 20D;
    private static final double HEIGHT = 96D;
    @Nullable
    private Flight flight;
    private float yaw;
    private boolean used;
    private int retryTicks;

    public boolean isActive() {
        return this.flight != null;
    }

    public boolean canLaunch(@NotNull CometDive settings, float health, float maximum, boolean tamed, boolean used) {
        return !tamed && !used && health > 0f && health <= maximum * settings.healthFraction();
    }

    private boolean pathLoaded(@NotNull World world, @NotNull AxisAlignedBB path) {
        return world.isAreaLoaded(new BlockPos(path.minX, path.minY, path.minZ),
                new BlockPos(path.maxX, path.maxY, path.maxZ));
    }

    /**
     * A null target identifies an invasion arrival at a fixed site.
     * */
    @Nullable
    public Flight plan(@NotNull RiftCreature creature, @NotNull Vec3d site, @Nullable UUID targetId) {
        World world = creature.world;
        boolean lethal = targetId != null;
        if (lethal && !this.pathLoaded(world, new AxisAlignedBB(creature.getPositionVector(), site).grow(2D))) return null;
        Vec3d landing = this.landingFloor(creature, site);
        if (landing == null) return null;
        double top = Math.min(world.getActualHeight(), landing.y + HEIGHT + creature.height);
        AxisAlignedBB column = creature.getEntityBoundingBox().offset(landing.subtract(creature.getPositionVector()));
        for (AxisAlignedBB obstacle : world.getCollisionBoxes(null, column.expand(0D, HEIGHT, 0D))) {
            top = Math.min(top, obstacle.minY);
        }
        double apexY = top - creature.height;
        if (apexY < landing.y + 4D || lethal && apexY < creature.posY + 4D) return null;
        double rise = apexY - creature.posY;
        AxisAlignedBB body = creature.getEntityBoundingBox();
        if (lethal && world.collidesWithAnyBlock(body.expand(0D, rise, 0D))) return null;

        double yaw = lethal ? creature.renderYawOffset : world.rand.nextDouble() * 360D;
        for (int attempt = 0; attempt < 8; attempt++) {
            Vec3d apex = this.approachPoint(landing, apexY, yaw + attempt * 45D);
            Vec3d offset = apex.subtract(landing);
            if (!this.clearFlightPath(world, column, offset) || !world.checkNoEntityCollision(column.offset(offset))) continue;
            if (lethal && !this.clearFlightPath(world, body.offset(0D, rise, 0D),
                    apex.subtract(creature.posX, apexY, creature.posZ))) continue;
            Flight flight = new Flight(apex, landing, lethal);
            flight.targetId = targetId;
            return flight;
        }
        return null;
    }

    /**
     * Returns false after the landing pose finishes or if the path is interrupted.
     * */
    private boolean tick(@NotNull RiftCreature creature, @NotNull Flight flight, @NotNull CometDive settings) {
        if (!(creature.world instanceof WorldServer world)) return false;
        Vec3d site = flight.landing;
        // AI can lose sight of the target during the climb. Keep its identity until reappearance.
        if (flight.targetId != null && world.getEntityFromUuid(flight.targetId) instanceof EntityLivingBase target
                && target.isEntityAlive() && target.world == world) {
            site = target.getPositionVector();
        }
        Vec3d origin = creature.getPositionVector();
        if (!world.isAreaLoaded(new BlockPos(site), 4) || !this.pathLoaded(world, new AxisAlignedBB(origin, site).grow(2D))) return false;
        if (flight.targetId != null && flight.warningTicks == 0) {
            site = this.landingFloor(creature, site);
            if (site == null || site.y >= creature.posY) return false;
        }
        creature.getNavigator().clearPath();
        creature.getCreatureMoveHelper().stopMovement();
        creature.motionX = creature.motionY = creature.motionZ = 0D;
        creature.fallDistance = 0f;

        boolean wasClimbing = flight.climbing;
        Step next = flight.stepFrom(origin, site);
        if (next.pose() == Pose.NORMAL) return false;
        // Keep the flight rig and folded wings through client position interpolation and the ice burst.
        if (next.pose() == Pose.LANDING) {
            creature.setProperty(PITCH, flight.descentPitch(), true);
            return true;
        }

        Pose previous = creature.getCometPose();
        if (previous != next.pose()) creature.setProperty(POSE, next.pose().ordinal(), true);
        creature.setSprinting(next.pose().isDescending());
        if (next.pose() == Pose.WINK && flight.warningTicks == WARNING_TICKS - 1) {
            creature.setProperty(PITCH, flight.descentPitch(), true);
            // A reload during the crossing or descent must not replay the wink over the target.
            if (wasClimbing) {
                world.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, true, origin.x, origin.y, origin.z,
                        32, 0.5D, 0.5D, 0.5D, 0.12D);
                for (int i = -10; i <= 10; i++) {
                    if (i == 0) continue;
                    double offset = i * 0.95D;
                    int count = 6 - Math.abs(i) / 2;
                    double width = MathUtil.slopeResult(Math.abs(i), true, 1D, 10D, 0.38D, 0.05D);
                    world.spawnParticle(EnumParticleTypes.END_ROD, true, origin.x + offset, origin.y,
                            origin.z, count, 0.2D, width, width, 0D);
                    world.spawnParticle(EnumParticleTypes.END_ROD, true, origin.x, origin.y,
                            origin.z + offset, count, width, width, 0.2D, 0D);
                }
                world.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_FIREWORK_TWINKLE,
                        SoundCategory.HOSTILE, 2f, 1.5f);
            }
            return true;
        }

        Vec3d step = next.motion();
        if (next.pose() == Pose.WINK && !this.pathLoaded(world, new AxisAlignedBB(origin, origin.add(step)).grow(2D))) return false;
        if (flight.climbing) {
            // Match the deepest crouch at 0.30 s and the folded wings at 0.60 s.
            double pitch = MathUtil.slopeResult(WINDUP_TICKS - flight.windupTicks, true, 6D, 12D, 0D, -90D);
            creature.setProperty(PITCH, (int) Math.round(pitch), true);
            if (next.pose() == Pose.WINDUP && flight.windupTicks == 4 && !creature.isSilent()) {
                world.playSound(null, origin.x, origin.y + creature.height * 0.5D, origin.z,
                        SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 0.9f, 1.7f);
            }
        }
        else if (next.pose().isDescending()) creature.setProperty(PITCH, flight.descentPitch(), true);
        if (step.lengthSquared() == 0D && flight.landingTicks == 0) return true;

        // Sweep both the hidden crossing and the inclined dive in small horizontal steps.
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(step.x, step.z)));
        for (int i = 0; i < steps; i++) {
            creature.move(MoverType.SELF, step.x / steps, step.y / steps, step.z / steps);
            if (creature.collided) break;
        }
        Vec3d end = creature.getPositionVector();
        if (end.squareDistanceTo(origin.add(step)) > 0.0001D) return false;
        if (next.pose() == Pose.ASCENT) {
            if (previous == Pose.WINDUP && !creature.isSilent()) {
                world.playSound(null, origin.x, origin.y + creature.height * 0.5D, origin.z,
                        SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.6f, 0.85f);
            }
            // Leave the launch point clear. Only the visible climb gets a trail, never the hidden crossing.
            double firstY = previous == Pose.WINDUP ? origin.y + 6D : origin.y;
            for (double y = firstY; y < end.y; y += 2D) {
                world.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, true, origin.x, y, origin.z,
                        8, 0.65D, 0.55D, 0.65D, 0.06D);
            }
            return true;
        }
        if (next.pose().hidesParticles()) return true;
        // Fill the entire dive path even when the final ticks cover many blocks.
        int segments = Math.max(1, (int) Math.ceil(end.distanceTo(origin) / 2D));
        Vec3d stride = end.subtract(origin).scale(1D / segments);
        for (int i = 0; i < segments; i++) {
            Vec3d point = origin.add(stride.scale(i + 0.5D));
            world.spawnParticle(
                    EnumParticleTypes.END_ROD, true, point.x, point.y, point.z,
                    4, 0.28D, 0.65D, 0.28D, 0.035D
            );
            world.spawnParticle(
                    EnumParticleTypes.FIREWORKS_SPARK, true, point.x, point.y, point.z,
                    10, 0.85D, 0.85D, 0.85D, 0.1D
            );
        }
        if (flight.landingTicks == 0) return true;

        Vec3d landing = flight.landing;
        // Digging out the floor after reappearance also evades the strike.
        BlockPos surface = new BlockPos(landing.x, landing.y - 0.01D, landing.z);
        if (world.isAirBlock(surface)) return false;
        if (flight.lethal) {
            RiftDamage.CometDamageSource source = new RiftDamage.CometDamageSource(creature);
            AxisAlignedBB area = new AxisAlignedBB(landing, landing).grow(settings.radius());
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
                if (victim == creature || !victim.isEntityAlive() || victim.getIsInvulnerable() || creature.isRelatedToEntity(victim)
                        || victim instanceof EntityPlayer player && !RiftInvasion.canHunt(player)
                        || !flight.contains(victim.getPositionVector(), settings.radius())) continue;
                victim.hurtResistantTime = 0;
                victim.attackEntityFrom(source, victim.getHealth() + victim.getAbsorptionAmount() + 1f);
            }
        }
        settings.onImpact().accept(creature, new RayTraceResult(landing, EnumFacing.UP, surface));
        world.playSound(null, landing.x, landing.y, landing.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE, 3f, 0.7f);
        creature.getSprintHelper().endSprint(true);
        creature.setProperty(POSE, Pose.LANDING.ordinal(), true);
        return true;
    }

    @NotNull
    public Vec3d approachPoint(@NotNull Vec3d landing, double apexY, double yaw) {
        // Leave room for the invasion site's distance from the player within the 64-block tracking range.
        double run = Math.min(40D, (apexY - landing.y) * 0.5D);
        double angle = Math.toRadians(yaw);
        return new Vec3d(landing.x + Math.sin(angle) * run, apexY, landing.z - Math.cos(angle) * run);
    }

    private boolean clearFlightPath(@NotNull World world, @NotNull AxisAlignedBB body, @NotNull Vec3d offset) {
        if (!this.pathLoaded(world, body.expand(offset.x, offset.y, offset.z))) return false;
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(offset.x, offset.z)));
        Vec3d stride = offset.scale(1D / steps);
        AxisAlignedBB sweep = body.expand(stride.x, stride.y, stride.z);
        for (int i = 0; i < steps; i++) {
            if (!world.getWorldBorder().contains(sweep) || world.collidesWithAnyBlock(sweep)) return false;
            sweep = sweep.offset(stride);
        }
        return true;
    }

    @Nullable
    private Vec3d landingFloor(@NotNull RiftCreature creature, @NotNull Vec3d site) {
        World world = creature.world;
        BlockPos center = new BlockPos(site);
        if (!world.isAreaLoaded(center, 4) || !world.getWorldBorder().contains(center)) return null;
        Vec3d start = site.add(0D, 0.5D, 0D);
        RayTraceResult floor = world.rayTraceBlocks(start, site.subtract(0D, HEIGHT, 0D), true, true, false);
        if (floor == null || floor.sideHit != EnumFacing.UP || floor.hitVec.y < 1D) return null;
        AxisAlignedBB body = creature.getEntityBoundingBox().offset(floor.hitVec.subtract(creature.getPositionVector()));
        if (!world.getWorldBorder().contains(body) || world.containsAnyLiquid(body)) return null;
        return floor.hitVec;
    }

    public void startArrival(@NotNull RiftCreature creature, @Nullable Flight arrival) {
        this.flight = arrival;
        if (arrival == null) return;
        this.yaw = arrival.descentYaw();
        this.applyYaw(creature);
        creature.setProperty(POSE, Pose.ARRIVAL.ordinal(), true);
        creature.setProperty(PITCH, arrival.descentPitch(), true);
        creature.setSprinting(true);
    }

    public void writeToNBT(@NotNull RiftCreature creature, @NotNull NBTTagCompound compound) {
        if (this.used) compound.setBoolean("UsedCometDive", true);
        if (this.flight != null && creature.getCometPose() != Pose.LANDING) {
            compound.setTag("CometDive", this.flight.save());
        }
    }

    public void readFromNBT(@NotNull RiftCreature creature, @NotNull NBTTagCompound compound) {
        this.used = compound.getBoolean("UsedCometDive");
        this.flight = null;
        if (creature.isFlying() && !creature.isTamed() && creature.getCreatureType().getCometDive() != null
                && compound.hasKey("CometDive", 10)
        ) {
            this.flight = new Flight(compound.getCompoundTag("CometDive"), creature.getPositionVector());
            // Vanilla saves the locked heading in the entity's rotation.
            this.yaw = creature.rotationYaw;
            this.applyYaw(creature);
        }
    }

    public void updateCometDive(@NotNull RiftCreature creature, @Nullable UUID invasionTarget) {
        CometDive settings = creature.getCreatureType().getCometDive();
        if (settings == null || this.flight == null && !this.canLaunch(settings, creature.getHealth(),
                creature.getMaxHealth(), creature.isTamed(), this.used)) return;

        OtherEntityProperties properties = OtherEntityProperties.get(creature);
        boolean canDive = !creature.isTamed() && !creature.isTemporaryAlly() && !creature.isBeingRidden()
                && !creature.getEntityData().getBoolean(OtherEntityProperties.HYPNOTIZED_SUMMON)
                && creature.isEntityAlive() && !creature.isAIDisabled() && !creature.getIsSleeping() && !creature.isStaggered()
                && !RiftStunnedEffect.blocksActions(creature) && !creature.isLeaping() && !creature.bodyTouchingLiquid()
                && (properties == null || !properties.isStinkBombed() && !properties.isSnowed());
        if (this.retryTicks > 0) this.retryTicks--;
        if (this.flight == null) {
            if (this.retryTicks > 0 || !canDive || creature.isMoveUseBlocked()) return;
            EntityLivingBase target = creature.getAttackTarget();
            if (creature.isInvader() && invasionTarget != null) target = creature.world.getPlayerEntityByUUID(invasionTarget);
            if (target == null || !target.isEntityAlive()) target = creature.getRevengeTarget();
            if (target != null && target.isEntityAlive() && target.world == creature.world
                    && creature.getDistanceSq(target) <= RiftInvasion.PURSUIT_RANGE_SQ) {
                this.flight = this.plan(creature, target.getPositionVector(), target.getUniqueID());
            }
            if (this.flight == null) {
                this.retryTicks = 10;
                return;
            }
            this.yaw = creature.renderYawOffset;
            this.used = true;
            creature.interruptMoveUse();
            creature.setBreakingBlocks(false);
            creature.getSprintHelper().endSprint(false);
            creature.setFlying(true);
        }

        if (!canDive || !this.tick(creature, this.flight, settings)) {
            if (creature.getCometPose() == Pose.LANDING) creature.setFlying(false);
            else creature.getSprintHelper().endSprint(true);
            this.flight = null;
            creature.setProperty(PITCH, 0, true);
            creature.setProperty(POSE, Pose.NORMAL.ordinal(), true);
            return;
        }

        // Face the approach while hidden, then hold the committed line through impact.
        Pose pose = creature.getCometPose();
        if (pose == Pose.WINK || pose == Pose.SPRINT) this.yaw = this.flight.descentYaw();
        this.applyYaw(creature);
    }

    private void applyYaw(@NotNull RiftCreature creature) {
        // Keep AI steering out of the pitch flip, even while tracking the landing site.
        creature.rotationYaw = creature.prevRotationYaw = this.yaw;
        creature.renderYawOffset = creature.prevRenderYawOffset = this.yaw;
        creature.rotationYawHead = creature.prevRotationYawHead = this.yaw;
    }

    public static class Flight {
        @NotNull
        public Vec3d apex;
        @NotNull
        public Vec3d landing;
        public final boolean lethal;
        @Nullable
        private UUID targetId;
        private boolean climbing;
        private int windupTicks;
        private int warningTicks;
        private int descentTicks;
        private int landingTicks;

        public Flight(@NotNull Vec3d apex, @NotNull Vec3d landing, boolean lethal) {
            this.apex = apex;
            this.landing = landing;
            this.lethal = lethal;
            this.climbing = lethal;
            this.windupTicks = lethal ? WINDUP_TICKS : 0;
            this.warningTicks = lethal ? WARNING_TICKS : 0;
        }

        @NotNull
        public NBTTagCompound save() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setDouble("X", this.landing.x);
            tag.setDouble("Y", this.landing.y);
            tag.setDouble("Z", this.landing.z);
            tag.setDouble("ApexX", this.apex.x);
            tag.setDouble("ApexY", this.apex.y);
            tag.setDouble("ApexZ", this.apex.z);
            tag.setBoolean("Lethal", this.lethal);
            if (this.targetId != null) tag.setUniqueId("Target", this.targetId);
            tag.setBoolean("Climbing", this.climbing);
            tag.setInteger("WindupTicks", this.windupTicks);
            tag.setInteger("FlipTicks", this.descentTicks);
            return tag;
        }

        /**
         * Keep the last known position and give returning players a full warning before a lethal descent.
         * */
        public Flight(@NotNull NBTTagCompound tag, @NotNull Vec3d position) {
            Vec3d landing = new Vec3d(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
            double apexX = tag.hasKey("ApexX") ? tag.getDouble("ApexX") : landing.x;
            double apexZ = tag.hasKey("ApexZ") ? tag.getDouble("ApexZ") : landing.z;
            Vec3d apex = new Vec3d(apexX, tag.getDouble("ApexY"), apexZ);
            if (tag.getBoolean("Lethal") && tag.getInteger("FlipTicks") > 0) apex = position;
            this(apex, landing, tag.getBoolean("Lethal"));
            if (tag.hasUniqueId("Target")) this.targetId = tag.getUniqueId("Target");
            this.climbing = tag.getBoolean("Climbing");
            this.windupTicks = Math.clamp(tag.getInteger("WindupTicks"), 0, WINDUP_TICKS);
            if (!this.lethal) this.descentTicks = Math.clamp(tag.getInteger("FlipTicks"), 0, ATTACK_DIVE_TICKS - 1);
        }

        /** Keep animation and motion on the same server tick, including the recovery after contact. */
        @NotNull
        public Step stepFrom(@NotNull Vec3d position, @Nullable Vec3d targetPosition) {
            if (this.lethal && this.descentTicks == 0 && targetPosition != null) {
                // Follow the target from the same horizontal offset until the dive becomes visible.
                this.apex = this.apex.add(targetPosition.x - this.landing.x, 0D, targetPosition.z - this.landing.z);
                this.landing = targetPosition;
            }
            if (this.landingTicks > 0) {
                if (this.landingTicks >= LANDING_TICKS) return new Step(Pose.NORMAL, Vec3d.ZERO);
                this.landingTicks++;
                return new Step(Pose.LANDING, Vec3d.ZERO);
            }
            if (this.windupTicks > 0) {
                this.windupTicks--;
                return new Step(Pose.WINDUP, Vec3d.ZERO);
            }
            // The climb and wink stay above takeoff, independent of the target's position.
            if (this.climbing) {
                double rise = this.apex.y - position.y;
                if (rise > 0.0001D) return new Step(Pose.ASCENT, new Vec3d(0D, Math.min(rise, SPEED), 0D));
                this.climbing = false;
            }
            if (this.warningTicks > 0) {
                this.warningTicks--;
                if (this.warningTicks == WARNING_TICKS - 1) return new Step(Pose.WINK, Vec3d.ZERO);
                Vec3d crossing = this.apex.subtract(position);
                if (crossing.lengthSquared() < 0.00000001D) return new Step(Pose.WINK, Vec3d.ZERO);
                if (crossing.lengthSquared() > SPEED * SPEED) crossing = crossing.normalize().scale(SPEED);
                return new Step(Pose.WINK, crossing);
            }
            // The first visible descent frame commits the strike.
            this.targetId = null;
            if (this.descentTicks == 0) this.apex = position;
            Vec3d delta = this.landing.subtract(position);
            Pose descent = this.lethal ? Pose.SPRINT : Pose.ARRIVAL;
            this.descentTicks++;
            // Both dives accelerate through the first half of the drop, then finish at sonic speed.
            int ticksLeft = ATTACK_DIVE_TICKS - this.descentTicks;
            if (ticksLeft > 0 && delta.length() <= ticksLeft * SPEED) {
                double averageSpeed = this.apex.distanceTo(this.landing) / ATTACK_DIVE_TICKS;
                double speed = MathUtil.slopeResult(this.descentTicks, true, 0D, ATTACK_DIVE_TICKS, 0D, averageSpeed);
                return new Step(descent, delta.normalize().scale(speed));
            }
            if (delta.lengthSquared() > SPEED * SPEED) delta = delta.normalize().scale(SPEED);
            else this.landingTicks = 1;
            return new Step(descent, delta);
        }

        public boolean contains(@NotNull Vec3d feet, int radius) {
            double dx = feet.x - this.landing.x;
            double dz = feet.z - this.landing.z;
            return this.lethal && dx * dx + dz * dz <= radius * radius && Math.abs(feet.y - this.landing.y) <= radius;
        }

        /**
         * Keep the turn unwrapped through impact so interpolation follows the full forward flip.
         * */
        public int descentPitch() {
            Vec3d delta = this.landing.subtract(this.apex);
            double pitch = Math.toDegrees(Math.atan2(-delta.y, Math.hypot(delta.x, delta.z)));
            if (this.landingTicks > 0) {
                return (int) Math.round(MathUtil.slopeResult(this.landingTicks, true, 1D, 6D, pitch + 360D, 360D));
            }
            return (int) Math.round(MathUtil.slopeResult(this.descentTicks, true, 0D, FLIP_TICKS, pitch, pitch + 360D));
        }

        public float descentYaw() {
            return (float) Math.toDegrees(Math.atan2(this.apex.x - this.landing.x, this.landing.z - this.apex.z));
        }
    }

    public enum Pose {
        NORMAL, WINDUP, SPRINT, WINK, LANDING, ASCENT, ARRIVAL;

        public boolean usesSprintPose() {
            return this == ASCENT || this.isDescending() || this == WINK || this == LANDING;
        }

        public boolean isDescending() {
            return this == SPRINT || this == ARRIVAL;
        }

        public boolean hidesParticles() {
            return this == WINDUP || this == ASCENT || this == WINK;
        }
    }

    public record Step(@NotNull Pose pose, @NotNull Vec3d motion) {}
}
