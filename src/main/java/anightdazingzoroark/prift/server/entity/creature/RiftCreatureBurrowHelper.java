package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.server.entity.RiftDamage;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.BurrowPath;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Server-owned burrowing. Only validated whitelist blocks are traversed; none are removed. */
public class RiftCreatureBurrowHelper {
    @NotNull
    private RiftCreature creature;
    @Nullable
    private BurrowPath path;
    @Nullable
    private BurrowPath cachedPath;
    @Nullable
    private Vec3d cachedOrigin;
    @Nullable
    private Vec3d cachedDestination;
    private long cachedTick = Long.MIN_VALUE;
    @Nullable
    private EntityLivingBase target;
    private int positionIndex;
    private int cooldown;
    private boolean returning;

    public RiftCreatureBurrowHelper(@NotNull RiftCreature creature) {
        this.creature = creature;
    }

    public int getCooldown() {
        return this.cooldown;
    }

    @Nullable
    public Vec3d getOrigin() {
        return this.path == null ? null : this.path.positions().getFirst();
    }

    /** Check every occupied block, including the creature's head and its full width. */
    public boolean canOccupy(@NotNull AxisAlignedBB bounds, boolean allowAir) {
        if (bounds.minY < 0D || bounds.maxY >= this.creature.world.getHeight()) return false;
        if (!this.creature.isWithinDeploymentRange((bounds.minX + bounds.maxX) / 2D, bounds.minY,
                (bounds.minZ + bounds.maxZ) / 2D)) return false;
        String[] whitelist = this.creature.getNavigationBuilder().getBurrowingBlockWhitelist();
        for (BlockPos position : BlockPos.getAllInBox(new BlockPos(bounds.minX + 1E-5D, bounds.minY + 1E-5D, bounds.minZ + 1E-5D),
                new BlockPos(bounds.maxX - 1E-5D, bounds.maxY - 1E-5D, bounds.maxZ - 1E-5D))) {
            if (!this.creature.world.isBlockLoaded(position) || !this.creature.world.getWorldBorder().contains(position)) return false;
            IBlockState state = this.creature.world.getBlockState(position);
            if (allowAir && state.getMaterial() == Material.AIR) continue;
            if (!RiftUtil.blockMatchesWhitelist(state, whitelist)) return false;
        }
        return true;
    }

    @Nullable
    public BurrowPath findPath(@NotNull EntityLivingBase target) {
        if (this.getCooldown() > 0) return null;
        Vec3d origin = this.creature.getPositionVector();
        Vec3d destination = new Vec3d(target.posX, target.getEntityBoundingBox().minY, target.posZ);
        long tick = this.creature.world.getTotalWorldTime();
        if (this.cachedOrigin != null && this.cachedDestination != null && tick - this.cachedTick < 10L
                && this.cachedOrigin.squareDistanceTo(origin) < 0.01D
                && this.cachedDestination.squareDistanceTo(destination) < 0.01D) return this.cachedPath;
        this.cachedOrigin = origin;
        this.cachedDestination = destination;
        this.cachedTick = tick;
        AxisAlignedBB emergence = BurrowPath.boundsAt(destination, this.creature.width, this.creature.height);
        if (!this.creature.world.getCollisionBoxes(this.creature, emergence).isEmpty()) {
            this.cachedPath = null;
            return null;
        }
        this.cachedPath = BurrowPath.create(origin, destination, this.creature.width, this.creature.height,
                bounds -> this.canOccupy(bounds, true), bounds -> this.canOccupy(bounds, false));
        return this.cachedPath;
    }

    public static void begin(@NotNull RiftCreature creature, @Nullable EntityLivingBase target) {
        if (target == null || !creature.canBurrowToAttack(target)) return;
        RiftCreatureBurrowHelper helper = creature.getBurrowHelper();
        helper.path = helper.findPath(target);
        if (helper.path == null || !creature.useStamina(0.1f)) {
            helper.path = null;
            return;
        }
        helper.target = target;
        helper.positionIndex = 0;
        helper.returning = false;
        creature.getSprintHelper().endSprint();
        creature.getNavigator().clearPath();
        creature.getCreatureMoveHelper().stopMovement();
        creature.setBurrowing(true);
        helper.spawnSurfaceParticles(creature.getPositionVector());
    }

    /** Broadcast debris from the actual surface blocks covered by the creature's feet. */
    private void spawnSurfaceParticles(@NotNull Vec3d position) {
        if (!(this.creature.world instanceof WorldServer world)) return;
        double halfWidth = this.creature.width / 2D;
        String[] whitelist = this.creature.getNavigationBuilder().getBurrowingBlockWhitelist();
        for (BlockPos footprint : BlockPos.getAllInBox(
                new BlockPos(position.x - halfWidth + 1E-5D, position.y - 0.05D, position.z - halfWidth + 1E-5D),
                new BlockPos(position.x + halfWidth - 1E-5D, position.y - 0.05D, position.z + halfWidth - 1E-5D))) {
            BlockPos source = footprint;
            if (!world.isBlockLoaded(source)) continue;
            if (world.isAirBlock(source)) source = source.down();
            if (!world.isBlockLoaded(source)) continue;
            IBlockState state = world.getBlockState(source);
            if (!state.getMaterial().isSolid() || !RiftUtil.blockMatchesWhitelist(state, whitelist)) continue;
            double minX = Math.max(position.x - halfWidth, source.getX());
            double maxX = Math.min(position.x + halfWidth, source.getX() + 1D);
            double minZ = Math.max(position.z - halfWidth, source.getZ());
            double maxZ = Math.min(position.z + halfWidth, source.getZ() + 1D);
            world.spawnParticle(EnumParticleTypes.BLOCK_CRACK,
                    (minX + maxX) / 2D,
                    source.getY() + state.getBoundingBox(world, source).maxY + 0.05D,
                    (minZ + maxZ) / 2D,
                    16, (maxX - minX) / 2D, 0.1D, (maxZ - minZ) / 2D, 0.15D,
                    Block.getStateId(state));
        }
    }

    /** Interrupted attacks retrace the entrance route and never apply emergence damage. */
    public void cancel() {
        if (this.path == null) return;
        this.returning = true;
        if (this.creature.getPositionVector().squareDistanceTo(this.path.positions().getFirst()) < 1E-6D) {
            this.positionIndex = 0;
        }
    }

    public void tick() {
        if (this.cooldown > 0) this.cooldown--;
        if (this.path == null) return;
        this.creature.getNavigator().clearPath();
        this.creature.getCreatureMoveHelper().stopMovement();
        this.creature.motionX = 0D;
        this.creature.motionY = 0D;
        this.creature.motionZ = 0D;
        this.creature.fallDistance = 0f;
        if (!this.creature.isEntityAlive() || this.creature.isBeingRidden() || this.creature.getIsSleeping()
                || this.creature.isStaggered() || this.creature.isMoveUseBlocked()
                || this.creature.isAIDisabled() || this.target == null || !this.target.isEntityAlive()
                || this.target.world != this.creature.world) this.cancel();

        int nextIndex = this.positionIndex + (this.returning ? -1 : 1);
        if (nextIndex >= 0 && nextIndex < this.path.positions().size()) {
            Vec3d position = this.path.positions().get(nextIndex);
            AxisAlignedBB bounds = BurrowPath.boundsAt(position, this.creature.width, this.creature.height)
                    .union(this.creature.getEntityBoundingBox());
            boolean surfacePosition = nextIndex == this.path.positions().size() - 1 || this.returning && nextIndex == 0;
            boolean blockedExit = surfacePosition
                    && !this.creature.world.getCollisionBoxes(this.creature,
                    BurrowPath.boundsAt(position, this.creature.width, this.creature.height)).isEmpty();
            if (!this.canOccupy(bounds, true) || blockedExit) {
                if (!this.returning) {
                    this.cancel();
                    return;
                }
                // If the return route changed too, emerge through a validated column overhead.
                Vec3d recovery = null;
                for (double rise = 0.25D; rise <= 8D; rise += 0.25D) {
                    Vec3d candidate = this.creature.getPositionVector().add(0D, rise, 0D);
                    AxisAlignedBB recoveryBounds = BurrowPath.boundsAt(candidate, this.creature.width, this.creature.height);
                    if (!this.canOccupy(recoveryBounds.union(this.creature.getEntityBoundingBox()), true)) break;
                    if (this.creature.world.getCollisionBoxes(this.creature, recoveryBounds).isEmpty()) {
                        recovery = candidate;
                        break;
                    }
                }
                if (recovery == null) return;
                this.creature.setPositionAndUpdate(recovery.x, recovery.y, recovery.z);
                this.positionIndex = 0;
            }
            else {
                Vec3d displacement = position.subtract(this.creature.getPositionVector());
                if (displacement.x * displacement.x + displacement.z * displacement.z > 1E-6D) {
                    this.creature.rotationYaw = (float) Math.toDegrees(Math.atan2(displacement.z, displacement.x)) - 90f;
                    this.creature.renderYawOffset = this.creature.rotationYaw;
                }
                this.creature.setPosition(position.x, position.y, position.z);
                this.creature.onGround = false;
                this.positionIndex = nextIndex;
            }
        }
        boolean emerged = this.positionIndex == this.path.positions().size() - 1;
        if (!emerged && (!this.returning || this.positionIndex > 0)) return;
        if (emerged && !this.returning && this.target != null && this.target.isEntityAlive()
                && !this.creature.isRelatedToEntity(this.target)
                && this.creature.horizontalDistanceFromEntity(this.target) <= (this.creature.width + this.target.width) / 2D + 1D
                && Math.abs(this.target.posY - this.creature.posY) <= 2D) {
            double damage = this.creature.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue()
                    * this.creature.getPhaseConfiguration().getBurrowBasePower() * 0.005D;
            this.target.attackEntityFrom(RiftDamage.getElementDamageSource("mob", this.creature, this.creature, Element.NEUTRAL, true), (float) damage);
            this.creature.setLastAttackedEntity(this.target);
        }
        this.spawnSurfaceParticles(this.creature.getPositionVector());
        this.path = null;
        this.target = null;
        this.cachedOrigin = null;
        this.cooldown = this.creature.getPhaseConfiguration().getBurrowCooldown();
        this.creature.setBurrowing(false);
    }
}
