package anightdazingzoroark.prift.server.entity.ai.pathfinding;

import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.spawning.RiftInvasion;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.event.ForgeEventFactory;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ground navigator for creatures for this mod
 * */
public class RiftCreaturePathNavigate extends PathNavigateGround {
    private static final int WALKING_PATH_CACHE_TICKS = 10;
    private static final double MAXIMUM_STRAIGHT_PATH_DEVIATION_SQUARED = 1D;
    private static final double DIRECT_SUPPORT_SCAN_STEP = 0.25D;
    private static final double DIRECT_SUPPORT_PROBE_RADIUS = 0.05D;
    private static final double DIRECT_SUPPORT_VERTICAL_RANGE = RiftCreatureMoveHelper.STANDARD_JUMP_CLEARANCE;
    private static final int BLOCK_BREAK_PATH_CACHE_TICKS = 5;
    private static final double BLOCK_BREAK_SCAN_STEP = 0.25D;
    private static final double BLOCK_BREAK_SHORTCUT_EPSILON = 1E-4D;
    private static final double BLOCK_BREAK_SUPPORT_DEPTH = 0.25D;
    private static final int BLOCK_BREAK_DENIAL_TICKS = 100;

    private RiftCreatureWalkNodeProcessor riftNodeProcessor;
    private PathFinder riftPathFinder;
    @Nullable
    private BlockPos flyingTargetPos;
    private final RiftCreature creature;
    @Nullable
    private Path blockedAttackApproachPath;
    @Nullable
    private BlockPos cachedWalkingPathOrigin;
    @Nullable
    private BlockPos cachedWalkingPathTarget;
    private long cachedWalkingPathTime = Long.MIN_VALUE;
    private boolean cachedWalkingPathResult;
    private boolean supportCheckPending;
    private boolean cachedSafeDownwardWalkingPathResult;
    @Nullable
    private Path cachedCompleteWalkingPath;
    @Nullable
    private BlockPos cachedBlockBreakOrigin;
    @Nullable
    private BlockPos cachedBlockBreakTarget;
    private long cachedBlockBreakPathTime = Long.MIN_VALUE;
    private boolean cachedBlockBreakPathResult;
    private final Map<BlockPos, BlockBreakPlanEntry> cachedBlockBreakPlan = new HashMap<>();
    @Nullable
    private Path cachedBlockBreakApproachPath;
    @Nullable
    private Vec3d cachedBlockBreakApproachLanding;
    private final Map<BlockPos, Long> temporarilyDeniedBlockBreaks = new HashMap<>();

    public RiftCreaturePathNavigate(RiftCreature creature, World world) {
        super(creature, world);
        this.creature = creature;
        this.setCanSwim(true);
    }

    @Override
    protected PathFinder getPathFinder() {
        this.riftNodeProcessor = new RiftCreatureWalkNodeProcessor((RiftCreature) this.entity, true);
        this.nodeProcessor = this.riftNodeProcessor;
        this.nodeProcessor.setCanEnterDoors(true);
        this.riftPathFinder = new PathFinder(this.nodeProcessor);
        return this.riftPathFinder;
    }

    @Override
    @NotNull
    public RiftCreatureWalkNodeProcessor getNodeProcessor() {
        return this.riftNodeProcessor;
    }

    @Override
    public float getPathSearchRange() {
        float range = super.getPathSearchRange();
        Entity target = this.entity.getAttackTarget();
        if (target != null && target.isEntityAlive()) {
            // A player may have teleported since the previous invasion tick.
            if (this.creature.isInvader() && this.creature.getDistanceSq(target) > RiftInvasion.PURSUIT_RANGE_SQ) return range;
            // The search budget covers cumulative Manhattan travel, including the descent.
            double travel = Math.abs(target.posX - this.entity.posX)
                    + Math.abs(target.getEntityBoundingBox().minY - this.entity.getEntityBoundingBox().minY)
                    + Math.abs(target.posZ - this.entity.posZ);
            return (float) Math.max(range, travel + this.entity.width + this.entity.getMaxFallHeight());
        }
        return range;
    }

    @Override
    @Nullable
    public Path getPathToEntityLiving(Entity target) {
        if (this.creature.isBoxSitting() || !this.creature.isWithinDeploymentRange(target.posX, target.posY, target.posZ)) return null;
        if (this.creature.isFlying()) {
            if (!this.canNavigate()) return null;
            BlockPos entityPos = new BlockPos(target);
            if (this.currentPath != null && !this.currentPath.isFinished() && entityPos.equals(this.flyingTargetPos)) {
                return this.currentPath;
            }
            this.flyingTargetPos = entityPos;
            float searchRange = this.getPathSearchRange();
            this.world.profiler.startSection("pathfind");
            Path path = this.riftPathFinder.findPath(this.createFlyingChunkCache(searchRange), this.creature, target, searchRange);
            this.world.profiler.endSection();
            return path;
        }
        this.riftNodeProcessor.setWaterPathingAllowed(true);
        Path path = super.getPathToEntityLiving(target);
        this.riftNodeProcessor.setWaterPathingAllowed(false);
        return path;
    }

    public boolean tryMoveToPositionUsingWater(BlockPos target, double speed) {
        if (this.creature.isBoxSitting() || !this.creature.isWithinDeploymentRange(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D)) return false;
        this.riftNodeProcessor.setWaterPathingAllowed(true);
        Path path = this.getPathToPos(target);
        this.riftNodeProcessor.setWaterPathingAllowed(false);
        return path != null && this.setPath(path, speed);
    }

    @Override
    @Nullable
    public Path getPathToPos(@NotNull BlockPos target) {
        if (this.creature.isBoxSitting() || !this.creature.isWithinDeploymentRange(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D)) return null;
        CreatureNavigationBuilder navigation = this.creature.getNavigationBuilder();
        if (!this.creature.isFlying() && navigation.getCanSwim() && !navigation.getCanWalk() && !this.canEntityStandOnPos(target)) return null;
        if (this.creature.isFlying()) {
            if (!this.canNavigate()) return null;
            if (this.currentPath != null && !this.currentPath.isFinished() && target.equals(this.flyingTargetPos)) {
                return this.currentPath;
            }
            this.flyingTargetPos = target;
            float searchRange = this.getPathSearchRange();
            this.world.profiler.startSection("pathfind");
            Path path = this.riftPathFinder.findPath(this.createFlyingChunkCache(searchRange), this.creature, target, searchRange);
            this.world.profiler.endSection();
            return path;
        }
        return super.getPathToPos(target);
    }

    @NotNull
    private ChunkCache createFlyingChunkCache(float searchRange) {
        BlockPos center = new BlockPos(this.creature).up();
        int radius = (int) (searchRange + 16f);
        return new ChunkCache(
                this.world,
                center.add(-radius, -radius, -radius),
                center.add(radius, radius, radius),
                0
        );
    }

    @Override
    public void clearPath() {
        this.flyingTargetPos = null;
        super.clearPath();
    }

    @Override
    public boolean canEntityStandOnPos(@NotNull BlockPos position) {
        if (this.creature.isNocturnalSleepPosition(position)) return false;
        if (this.creature.isFlying()) {
            if (this.creature.isAiLandingRequested()) {
                return !this.world.getBlockState(position).getMaterial().isLiquid() && super.canEntityStandOnPos(position);
            }
            int nodeSize = MathHelper.floor(this.creature.width + 1f);
            BlockPos nodePosition = new BlockPos(
                    position.getX() + 0.5D - nodeSize * 0.5D,
                    position.getY(),
                    position.getZ() + 0.5D - nodeSize * 0.5D
            );
            return RiftCreatureWalkNodeProcessor.getFlyingNodeType(
                    this.world, nodePosition,
                    nodeSize, MathHelper.ceil(this.creature.height), nodeSize
            ) == PathNodeType.OPEN;
        }
        CreatureNavigationBuilder navigation = this.creature.getNavigationBuilder();
        if (navigation.getCanSwim() && (!navigation.getCanWalk()
                || RiftUtil.blockMatchesWhitelist(this.world.getBlockState(position), navigation.getSwimmingBlockWhitelist()))) {
            int nodeSize = MathHelper.floor(this.creature.width + 1f);
            BlockPos nodePosition = new BlockPos(
                    position.getX() + 0.5D - nodeSize * 0.5D,
                    position.getY(),
                    position.getZ() + 0.5D - nodeSize * 0.5D
            );
            return RiftCreatureWalkNodeProcessor.getSwimmingNodeType(
                    this.world, nodePosition,
                    nodeSize, MathHelper.ceil(this.creature.height), nodeSize, navigation.getSwimmingBlockWhitelist()
            ) == PathNodeType.WATER;
        }
        return super.canEntityStandOnPos(position);
    }

    @Override
    public void onUpdateNavigation() {
        if (!this.noPath() && !this.creature.isLeaping()
                && !this.canStayAwakeBetween(this.creature.getPositionVector(), this.currentPath.getPosition(this.creature))) {
            this.clearPath();
        }
        if (!this.creature.isInSwimmableBlock() && !this.creature.isFlying()) {
            super.onUpdateNavigation();
            return;
        }
        this.totalTicks++;
        if (this.tryUpdatePath) this.updatePath();
        if (this.noPath()) return;
        this.pathFollow();
        if (!this.noPath()) {
            Vec3d waypoint = this.currentPath.getPosition(this.creature);
            this.creature.getMoveHelper().setMoveTo(waypoint.x, waypoint.y, waypoint.z, this.speed);
        }
    }

    @Override
    public boolean setPath(@Nullable Path path, double speed) {
        if (this.creature.isBoxSitting()) {
            this.clearPath();
            return false;
        }
        if (path != null && (this.creature.getDeploymentBounds() != null
                || this.creature.getPhaseConfiguration().getIsNocturnal() && this.world.isDaytime())) {
            Vec3d previous = this.creature.getPositionVector();
            for (int index = path.getCurrentPathIndex(); index < path.getCurrentPathLength(); index++) {
                Vec3d point = path.getVectorFromIndex(this.creature, index);
                if (!this.creature.isWithinDeploymentRange(point.x, point.y, point.z)
                        || !this.canStayAwakeBetween(previous, point)) {
                    this.clearPath();
                    return false;
                }
                previous = point;
            }
        }
        return super.setPath(path, speed);
    }

    @Override
    protected boolean canNavigate() {
        CreatureNavigationBuilder navigation = this.creature.getNavigationBuilder();
        return this.creature.isInSwimmableBlock() || this.creature.isFlying()
                || (navigation.getCanWalk() || navigation.getCanClimb())
                && (super.canNavigate() || this.creature.bodyTouchingLiquid() || this.creature.isOnLadder());
    }

    @Override
    protected Vec3d getEntityPosition() {
        if (this.creature.isInSwimmableBlock() || this.creature.isFlying()
                || this.creature.bodyTouchingLiquid() || this.riftNodeProcessor.isFollowingClimbPath(this.currentPath)) {
            return new Vec3d(this.creature.posX, this.creature.posY, this.creature.posZ);
        }
        return super.getEntityPosition();
    }

    @Override
    protected void pathFollow() {
        if (this.creature.isInSwimmableBlock() || this.creature.isFlying()) {
            Vec3d position = this.getEntityPosition();
            double radius = Math.max(0.35D, this.creature.width * 0.5D);
            boolean holdFinalLandingPoint = this.creature.isFlying() && !this.creature.isInSwimmableBlock()
                    && this.creature.isAiLandingRequested() && !this.creature.onGround;
            while (this.currentPath != null && !this.currentPath.isFinished()
                    && position.squareDistanceTo(this.currentPath.getPosition(this.creature)) <= radius * radius) {
                if (holdFinalLandingPoint && this.currentPath.getCurrentPathIndex() >= this.currentPath.getCurrentPathLength() - 1) {
                    break;
                }
                this.currentPath.incrementPathIndex();
            }
            if (this.currentPath != null && !this.currentPath.isFinished()) {
                for (int index = Math.min(this.currentPath.getCurrentPathIndex() + 6, this.currentPath.getCurrentPathLength() - 1);
                     index > this.currentPath.getCurrentPathIndex(); index--) {
                    Vec3d waypoint = this.currentPath.getVectorFromIndex(this.creature, index);
                    boolean directShortcut;
                    if (this.creature.isInSwimmableBlock()) {
                        directShortcut = canSwimDirectly(
                                this.world, this.creature.getEntityBoundingBox(), waypoint,
                                this.creature.getNavigationBuilder().getSwimmingBlockWhitelist()
                        );
                    }
                    else {
                        directShortcut = canFlyDirectly(this.world, this.creature.getEntityBoundingBox(), waypoint);
                    }
                    if (this.canStayAwakeBetween(this.creature.getPositionVector(), waypoint) && directShortcut) {
                        this.currentPath.setCurrentPathIndex(index);
                        break;
                    }
                }
            }
            this.checkForStuck(position);
            return;
        }
        if (this.currentPath != null && this.currentPath.getCurrentPathIndex() == 0
                && (this.currentPath.getCurrentPathLength() > 1 || this.currentPath == this.blockedAttackApproachPath)) {
            Vec3d position = this.getEntityPosition();
            Vec3d start = this.currentPath.getVectorFromIndex(this.creature, 0);
            double radius = Math.max(0.75D, this.creature.width * 0.5D);
            // The initial node represents the occupied footprint, even when its center overhangs a step.
            if (Math.abs(position.x - start.x) < radius && Math.abs(position.z - start.z) < radius
                    && Math.abs(position.y - start.y) < 1D) {
                this.currentPath.incrementPathIndex();
                // A lone obstruction-approach node also represents the footprint already occupied at the lip.
                if (this.currentPath == this.blockedAttackApproachPath && this.currentPath.isFinished()) {
                    this.creature.setUnableToPathToTarget(true);
                    return;
                }
            }
        }
        if (this.riftNodeProcessor.isFollowingClimbPath(this.currentPath)) {
            Vec3d ledge = this.currentPath.getPosition(this.creature);
            if (this.creature.posY < ledge.y - 1E-3D
                    || Math.abs(this.creature.posX - ledge.x) > 0.25D
                    || Math.abs(this.creature.posZ - ledge.z) > 0.25D) {
                // Reach the ledge before turning, even when a wide body's usual waypoint radius overlaps it.
                this.checkForStuck(this.getEntityPosition());
                return;
            }
        }
        if (this.currentPath instanceof AttackApproachPath approachPath && !this.currentPath.isFinished()
                && this.currentPath.getCurrentPathIndex() == this.currentPath.getCurrentPathLength() - 1
        ) {
            Vec3d position = this.getEntityPosition();
            Vec3d endpoint = this.currentPath.getVectorFromIndex(this.creature, this.currentPath.getCurrentPathIndex());
            // Large creatures normally consume waypoints early; an attack position needs closer alignment.
            if (Math.abs(position.x - endpoint.x) < 0.15D && Math.abs(position.z - endpoint.z) < 0.15D
                    && Math.abs(position.y - endpoint.y) < 1D
            ) {
                if (this.currentPath == this.blockedAttackApproachPath) {
                    this.currentPath.incrementPathIndex();
                    this.creature.setUnableToPathToTarget(true);
                }
                else if (AttackApproachPath.canFinish(approachPath)) this.currentPath.incrementPathIndex();
                else if (position.squareDistanceTo(endpoint) < 1E-4D) {
                    // The planned position no longer connects with the current pose or target.
                    this.clearPath();
                }
            }
            this.checkForStuck(position);
            return;
        }

        if (!this.creature.bodyTouchingLiquid() && !this.isFollowingWaterPath()) {
            Vec3d position = this.getEntityPosition();
            if (this.currentPath != null && !this.currentPath.isFinished()) {
                int levelPathEnd = this.currentPath.getCurrentPathLength();
                for (int index = this.currentPath.getCurrentPathIndex(); index < levelPathEnd; index++) {
                    if (this.currentPath.getPathPointFromIndex(index).y != Math.floor(position.y)) {
                        levelPathEnd = index;
                        break;
                    }
                }

                this.maxDistanceToWaypoint = this.creature.width > 0.75f ? this.creature.width * 0.5f : 0.75f - this.creature.width * 0.5f;
                // Match the footprint center used by the move helper, including on lower waypoints.
                Vec3d waypoint = this.currentPath.getPosition(this.creature);
                if (Math.abs(position.x - waypoint.x) < this.maxDistanceToWaypoint
                        && Math.abs(position.z - waypoint.z) < this.maxDistanceToWaypoint
                        && Math.abs(this.creature.posY - waypoint.y) < 1D
                ) {
                    this.currentPath.incrementPathIndex();
                }

                int width = MathHelper.ceil(this.creature.width);
                int height = MathHelper.ceil(this.creature.height);
                // Keep vanilla's shortcuts on the current level; slopes still require their own waypoints.
                for (int index = levelPathEnd - 1; index >= this.currentPath.getCurrentPathIndex(); index--) {
                    if (this.isDirectPathBetweenPoints(
                            position, this.currentPath.getVectorFromIndex(this.creature, index),
                            width, height, width)
                    ) {
                        this.currentPath.setCurrentPathIndex(index);
                        break;
                    }
                }
            }
            this.checkForStuck(position);
            return;
        }

        Vec3d creaturePosition = this.getEntityPosition();
        this.maxDistanceToWaypoint = Math.max(0.75F, this.creature.width * 0.5F);
        double waypointDistanceSq = this.maxDistanceToWaypoint * this.maxDistanceToWaypoint;

        while (this.currentPath != null && !this.currentPath.isFinished()) {
            Vec3d waypoint = this.currentPath.getVectorFromIndex(
                    this.creature,
                    this.currentPath.getCurrentPathIndex()
            );
            double displacementX = waypoint.x - this.creature.posX;
            double displacementZ = waypoint.z - this.creature.posZ;
            if (displacementX * displacementX + displacementZ * displacementZ > waypointDistanceSq) break;
            this.currentPath.incrementPathIndex();
        }

        this.checkForStuck(creaturePosition);
    }

    @Override
    protected boolean isDirectPathBetweenPoints(@NotNull Vec3d start, @NotNull Vec3d destination, int sizeX, int sizeY, int sizeZ) {
        return this.canStayAwakeBetween(start, destination) && super.isDirectPathBetweenPoints(start, destination, sizeX, sizeY, sizeZ);
    }

    public boolean canStayAwakeBetween(@NotNull Vec3d start, @NotNull Vec3d destination) {
        if (!this.creature.getPhaseConfiguration().getIsNocturnal() || !this.world.isDaytime()) return true;
        int seaLevel = this.world.getSeaLevel();
        if (Math.max(start.y, destination.y) < seaLevel) return true;
        int samples = Math.max(1, (int) Math.ceil(start.distanceTo(destination) / DIRECT_SUPPORT_SCAN_STEP));
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);
        for (int sample = 1; sample <= samples; sample++) {
            int x = MathHelper.floor(MathUtil.slopeResult(sample, false, 0, samples, start.x, destination.x));
            int y = MathHelper.floor(MathUtil.slopeResult(sample, false, 0, samples, start.y, destination.y));
            int z = MathHelper.floor(MathUtil.slopeResult(sample, false, 0, samples, start.z, destination.z));
            if (position.getX() == x && position.getY() == y && position.getZ() == z) continue;
            position.setPos(x, y, z);
            if (y >= seaLevel && this.world.canSeeSky(position)) return false;
        }
        return true;
    }

    public static boolean canSwimDirectly(
            @NotNull IBlockAccess blocks, @NotNull AxisAlignedBB body,
            @NotNull Vec3d destination, @NotNull String[] whitelist
    ) {
        Vec3d center = body.getCenter();
        double x = destination.x - center.x;
        double y = destination.y - body.minY;
        double z = destination.z - center.z;
        int samples = Math.max(1, (int) Math.ceil(Math.sqrt(x * x + y * y + z * z) / 0.25D));
        AxisAlignedBB previousBody = body;
        for (int sample = 0; sample <= samples; sample++) {
            AxisAlignedBB nextBody = body.offset(
                    MathUtil.slopeResult(sample, false, 0, samples, 0D, x),
                    MathUtil.slopeResult(sample, false, 0, samples, 0D, y),
                    MathUtil.slopeResult(sample, false, 0, samples, 0D, z));
            AxisAlignedBB sweptBody = previousBody.union(nextBody);
            BlockPos minimum = new BlockPos(sweptBody.minX + 1E-6D, sweptBody.minY + 1E-6D, sweptBody.minZ + 1E-6D);
            BlockPos maximum = new BlockPos(sweptBody.maxX - 1E-6D, sweptBody.maxY - 1E-6D, sweptBody.maxZ - 1E-6D);
            for (BlockPos block : BlockPos.getAllInBoxMutable(minimum, maximum)) {
                if (block.getY() < 0 || block.getY() >= 256
                        || !RiftUtil.blockMatchesWhitelist(blocks.getBlockState(block), whitelist)) return false;
            }
            previousBody = nextBody;
        }
        return true;
    }

    public static boolean canFlyDirectly(
            @NotNull World world, @NotNull AxisAlignedBB body, @NotNull Vec3d destination
    ) {
        Vec3d center = body.getCenter();
        double x = destination.x - center.x;
        double y = destination.y - body.minY;
        double z = destination.z - center.z;
        int samples = Math.max(1, (int) Math.ceil(Math.sqrt(x * x + y * y + z * z) / 0.25D));
        AxisAlignedBB previousBody = body;
        for (int sample = 0; sample <= samples; sample++) {
            AxisAlignedBB nextBody = body.offset(
                    MathUtil.slopeResult(sample, false, 0, samples, 0D, x),
                    MathUtil.slopeResult(sample, false, 0, samples, 0D, y),
                    MathUtil.slopeResult(sample, false, 0, samples, 0D, z)
            );
            AxisAlignedBB sweptBody = previousBody.union(nextBody);
            if (sweptBody.minY < 0D || sweptBody.maxY >= 256D
                    || world.collidesWithAnyBlock(sweptBody)
                    || world.containsAnyLiquid(sweptBody)) {
                return false;
            }
            BlockPos minimum = new BlockPos(sweptBody.minX + 1E-6D, sweptBody.minY + 1E-6D, sweptBody.minZ + 1E-6D);
            BlockPos maximum = new BlockPos(sweptBody.maxX - 1E-6D, sweptBody.maxY - 1E-6D, sweptBody.maxZ - 1E-6D);
            for (BlockPos block : BlockPos.getAllInBoxMutable(minimum, maximum)) {
                Block blockType = world.getBlockState(block).getBlock();
                if (blockType == Blocks.FIRE || blockType == Blocks.WEB || blockType == Blocks.CACTUS) return false;
            }
            previousBody = nextBody;
        }
        return true;
    }

    public boolean isFollowingWaterPath() {
        if (this.currentPath == null || this.currentPath.isFinished()) return false;
        PathPoint currentPoint = this.currentPath.getPathPointFromIndex(this.currentPath.getCurrentPathIndex());
        return currentPoint.nodeType == PathNodeType.WATER;
    }

    @Override
    @SuppressWarnings("SuspiciousNameCombination")
    public boolean tryMoveToEntityLiving(Entity target, double speed) {
        if (target.isInWater() && !this.creature.isFlying()) return this.tryMoveToEntityLivingUsingWater(target, speed);
        if (!this.canNavigate()) return false;

        Path path = this.getPathToEntityLiving(target);
        boolean blockedAttackRoute = false;
        if (!this.creature.isFlying() && target == this.creature.getAttackTarget() && path != null) {
            for (int index = Math.max(1, path.getCurrentPathIndex()); index < path.getCurrentPathLength(); index++) {
                PathPoint from = path.getPathPointFromIndex(index - 1);
                PathPoint to = path.getPathPointFromIndex(index);
                if (!this.riftNodeProcessor.isLeapEdge(from, to) || this.riftNodeProcessor.hasClearLeapArc(from, to)) continue;

                // A blocked leap is irrelevant when the body can walk and step up instead.
                AxisAlignedBB walkingBody = this.creature.getEntityBoundingBox();
                double offsetX = target.posX - this.creature.posX;
                double offsetZ = target.posZ - this.creature.posZ;
                int samples = Math.max(1, (int) Math.ceil(Math.hypot(offsetX, offsetZ) / DIRECT_SUPPORT_SCAN_STEP));
                double walkingY = walkingBody.minY;
                boolean canWalkDirectly = true;
                for (int sample = 1; sample <= samples; sample++) {
                    AxisAlignedBB nextBody = walkingBody.offset(
                            MathUtil.slopeResult(sample, false, 0, samples, 0D, offsetX),
                            walkingY - walkingBody.minY,
                            MathUtil.slopeResult(sample, false, 0, samples, 0D, offsetZ)
                    );
                    double step = 0D;
                    while (this.world.collidesWithAnyBlock(nextBody) && step < RiftCreatureMoveHelper.STANDARD_JUMP_HEIGHT) {
                        nextBody = nextBody.offset(0D, 0.125D, 0D);
                        step += 0.125D;
                    }
                    if (this.world.collidesWithAnyBlock(nextBody)
                            || !this.world.collidesWithAnyBlock(nextBody.offset(0D, -0.125D, 0D))) {
                        canWalkDirectly = false;
                        break;
                    }
                    walkingY = nextBody.minY;
                }
                if (canWalkDirectly && Math.abs(walkingY - target.getEntityBoundingBox().minY) < 0.125D) break;

                this.updateWalkingPathCache(target);
                if (this.cachedCompleteWalkingPath != null) {
                    path = this.cachedCompleteWalkingPath;
                    break;
                }

                // Approach the obstruction without committing to a leap through the ceiling.
                int approachLength = index;
                for (int approachIndex = path.getCurrentPathIndex() + 1; approachIndex < index; approachIndex++) {
                    if (target.getEntityBoundingBox().minY >= this.creature.getEntityBoundingBox().minY
                            && path.getPathPointFromIndex(approachIndex).y < MathHelper.floor(this.creature.getEntityBoundingBox().minY)
                    ) {
                        // Do not drop into a pit whose exit depends on that blocked leap.
                        approachLength = approachIndex;
                        break;
                    }
                }
                // A leap edge may begin before the lip; retain the supported walk up to it.
                List<PathPoint> approachPoints = new ArrayList<>();
                for (int approachIndex = 0; approachIndex < approachLength; approachIndex++) {
                    approachPoints.add(path.getPathPointFromIndex(approachIndex));
                }
                PathPoint lipStart = approachPoints.getLast();
                PathPoint beyondLip = path.getPathPointFromIndex(approachLength);
                int stepsToLip = Math.max(Math.abs(beyondLip.x - lipStart.x), Math.abs(beyondLip.z - lipStart.z));
                int nodeSize = MathHelper.floor(this.creature.width + 1F);
                for (int step = 1; step <= stepsToLip; step++) {
                    int x = MathHelper.floor(MathUtil.slopeResult(step, false, 0, stepsToLip, lipStart.x, beyondLip.x));
                    int z = MathHelper.floor(MathUtil.slopeResult(step, false, 0, stepsToLip, lipStart.z, beyondLip.z));
                    AxisAlignedBB body = walkingBody.offset(
                            x + nodeSize * 0.5D - this.creature.posX,
                            lipStart.y - walkingBody.minY,
                            z + nodeSize * 0.5D - this.creature.posZ
                    );
                    if (this.world.collidesWithAnyBlock(body)
                            || !this.world.collidesWithAnyBlock(body.offset(0D, -0.125D, 0D))) break;
                    PathNodeType type = this.riftNodeProcessor.getPathNodeType(this.world, x, lipStart.y, z,
                            this.creature, nodeSize, MathHelper.ceil(this.creature.height), nodeSize,
                            this.nodeProcessor.getCanOpenDoors(), this.nodeProcessor.getCanEnterDoors());
                    if (type != PathNodeType.OPEN && type != PathNodeType.WALKABLE) break;
                    PathPoint lipPoint = new PathPoint(x, lipStart.y, z);
                    lipPoint.nodeType = PathNodeType.WALKABLE;
                    approachPoints.add(lipPoint);
                }
                int currentIndex = path.getCurrentPathIndex();
                path = new AttackApproachPath(new Path(approachPoints.toArray(PathPoint[]::new)));
                path.setCurrentPathIndex(currentIndex);
                blockedAttackRoute = true;
                this.clearPath();
                break;
            }
        }
        boolean startedPath = path != null && this.setPath(path, speed);
        if (target == this.creature.getAttackTarget()) {
            this.blockedAttackApproachPath = blockedAttackRoute && startedPath ? this.currentPath : null;
            this.creature.setUnableToPathToTarget(!startedPath
                    || !blockedAttackRoute && path.getCurrentPathLength() <= 1
                    // A partial route to the wall does not reach a target standing above it.
                    || !blockedAttackRoute && path.getFinalPathPoint().y < MathHelper.floor(target.getEntityBoundingBox().minY) - (this.creature.isFlying() ? 1 : 0)
                    || !this.pathIsSafe(path));
        }
        return startedPath;
    }

    public boolean tryMoveToEntityLivingUsingWater(Entity target, double speed) {
        if (!this.canNavigate()) return false;

        Path path = this.getPathToEntityLiving(target);
        boolean startedPath = path != null && this.pathUsesWater(path) && this.setPath(path, speed);
        if (target == this.creature.getAttackTarget()) {
            this.creature.setUnableToPathToTarget(!startedPath || path.getCurrentPathLength() <= 1);
        }
        return startedPath;
    }

    private boolean pathUsesWater(Path path) {
        for (int index = 0; index < path.getCurrentPathLength(); index++) {
            if (path.getPathPointFromIndex(index).nodeType == PathNodeType.WATER) return true;
        }
        return false;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean pathReachesTarget(@Nullable Path path, Entity target) {
        if (path == null) return false;

        PathPoint finalPoint = path.getFinalPathPoint();
        if (finalPoint == null) return false;

        int nodeSize = MathHelper.floor(this.creature.width + 1F);
        return finalPoint.x == MathHelper.floor(target.posX - nodeSize * 0.5D)
                && finalPoint.y == MathHelper.floor(target.getEntityBoundingBox().minY)
                && finalPoint.z == MathHelper.floor(target.posZ - nodeSize * 0.5D);
    }

    private boolean pathIsSafe(Path path) {
        for (int index = path.getCurrentPathIndex(); index < path.getCurrentPathLength(); index++) {
            PathNodeType nodeType = path.getPathPointFromIndex(index).nodeType;
            if (this.isDangerous(nodeType)) return false;
        }
        return true;
    }

    private boolean isDangerous(PathNodeType nodeType) {
        return nodeType == PathNodeType.DANGER_FIRE
                || nodeType == PathNodeType.DAMAGE_FIRE
                || nodeType == PathNodeType.DANGER_CACTUS
                || nodeType == PathNodeType.DAMAGE_CACTUS
                || nodeType == PathNodeType.DANGER_OTHER
                || nodeType == PathNodeType.DAMAGE_OTHER;
    }

    /**
     * Returns whether the current walking waypoint is immediately followed by a survivable
     * lower waypoint. The move helper uses this to avoid treating the ledge between them as a
     * blocked gap before the creature can reach the downward part of its path.
     */
    boolean isApproachingSafeDownwardPathTransition() {
        if (this.currentPath == null || this.currentPath.isFinished()) return false;

        int currentIndex = this.currentPath.getCurrentPathIndex();
        int nextIndex = currentIndex + 1;
        if (nextIndex >= this.currentPath.getCurrentPathLength()) return false;

        PathPoint currentPoint = this.currentPath.getPathPointFromIndex(currentIndex);
        PathPoint nextPoint = this.currentPath.getPathPointFromIndex(nextIndex);
        int downwardDistance = currentPoint.y - nextPoint.y;
        return downwardDistance > 0
                && downwardDistance <= this.creature.getMaxFallHeight()
                && nextPoint.nodeType == PathNodeType.WALKABLE;
    }

    public boolean hasStraightWalkingPathTo(Entity target) {
        if (this.creature.isBoxSitting()) return false;
        if (this.creature.isFlying()) {
            Vec3d targetPos = new Vec3d(target.posX, target.getEntityBoundingBox().minY, target.posZ);
            return this.canStayAwakeBetween(this.creature.getPositionVector(), targetPos)
                    && canFlyDirectly(this.world, this.creature.getEntityBoundingBox(), targetPos);
        }
        this.updateWalkingPathCache(target);
        // Downward-route and blocked-leap checks do not need a support probe every quarter block.
        if (this.supportCheckPending) {
            this.cachedWalkingPathResult = this.directRouteHasSupport(target);
            this.supportCheckPending = false;
        }
        return this.cachedWalkingPathResult;
    }

    public boolean hasSafeDownwardWalkingPathTo(Entity target) {
        if (this.creature.isBoxSitting() || this.creature.isFlying()) return false;
        double creatureY = this.creature.getEntityBoundingBox().minY;
        double targetY = target.getEntityBoundingBox().minY;
        if (MathHelper.floor(creatureY + 1E-3D) <= MathHelper.floor(targetY + 1E-3D)
                || creatureY - targetY > this.creature.getMaxFallHeight() + 1E-3D) {
            return false;
        }

        this.updateWalkingPathCache(target);
        return this.cachedSafeDownwardWalkingPathResult;
    }

    /**
     * Returns whether breaking the obstructions in a safe direct corridor would provide a
     * shorter route than the creature's normal path, including any available leap path.
     */
    public boolean shouldUseBlockBreakPath(@NotNull Entity target) {
        if (this.creature.isBoxSitting() || this.creature.isFlying()) return false;
        this.clearExpiredBlockBreakDenials();

        int creatureY = MathHelper.floor(this.creature.getEntityBoundingBox().minY + 1E-3D);
        int targetY = MathHelper.floor(target.getEntityBoundingBox().minY + 1E-3D);
        if (Math.abs(targetY - creatureY) > 1
                || this.creature.bodyTouchingLiquid() && !this.creature.getNavigationBuilder().getCanSwim()) {
            this.invalidateBlockBreakPathCache();
            return false;
        }

        BlockPos origin = new BlockPos(this.creature);
        BlockPos destination = new BlockPos(target);
        long worldTime = this.world.getTotalWorldTime();
        boolean cacheExpired = this.cachedBlockBreakOrigin == null
                || worldTime < this.cachedBlockBreakPathTime
                || worldTime - this.cachedBlockBreakPathTime >= BLOCK_BREAK_PATH_CACHE_TICKS;
        if (cacheExpired || !origin.equals(this.cachedBlockBreakOrigin) || !destination.equals(this.cachedBlockBreakTarget)) {
            this.cachedBlockBreakOrigin = origin;
            this.cachedBlockBreakTarget = destination;
            this.cachedBlockBreakPathTime = worldTime;
            BlockBreakRoute blockBreakRoute = this.calculateBlockBreakPath(target);
            this.cachedBlockBreakPathResult = blockBreakRoute != null;
            this.cachedBlockBreakPlan.clear();
            this.cachedBlockBreakApproachPath = blockBreakRoute == null
                    ? null
                    : blockBreakRoute.approachPath();
            this.cachedBlockBreakApproachLanding = blockBreakRoute == null
                    ? null
                    : blockBreakRoute.approachLanding();
            if (blockBreakRoute != null) {
                for (BlockBreakObstruction obstruction : blockBreakRoute.obstructions().values()) {
                    this.cachedBlockBreakPlan.put(
                            obstruction.blockPos(),
                            new BlockBreakPlanEntry(
                                    obstruction.routeBounds(),
                                    obstruction.routeFeetY(),
                                    obstruction.standardJumpAllowed()
                            )
                    );
                }
            }
        }
        return this.cachedBlockBreakPathResult;
    }

    public void invalidateBlockBreakPathCache() {
        this.cachedBlockBreakOrigin = null;
        this.cachedBlockBreakTarget = null;
        this.cachedBlockBreakPathResult = false;
        this.cachedBlockBreakPlan.clear();
        this.cachedBlockBreakApproachPath = null;
        this.cachedBlockBreakApproachLanding = null;
    }

    @Nullable
    public Vec3d getBlockBreakApproachPosition() {
        if (!this.cachedBlockBreakPathResult || this.cachedBlockBreakApproachLanding == null) {
            return null;
        }
        if (this.cachedBlockBreakApproachPath != null) {
            Path approachPath = this.currentPath != null
                    && this.currentPath.isSamePath(this.cachedBlockBreakApproachPath)
                    ? this.currentPath
                    : this.cachedBlockBreakApproachPath;
            if (!approachPath.isFinished()) return approachPath.getPosition(this.creature);
        }
        return this.cachedBlockBreakApproachLanding;
    }

    public boolean tryMoveAlongBlockBreakApproach(double speed) {
        if (!this.cachedBlockBreakPathResult
                || this.cachedBlockBreakApproachLanding == null) {
            return false;
        }
        if (this.cachedBlockBreakApproachPath != null) {
            if (this.currentPath != null && this.currentPath.isSamePath(this.cachedBlockBreakApproachPath)) {
                if (!this.currentPath.isFinished()) {
                    this.setSpeed(speed);
                    return true;
                }
            }
            else if (!this.cachedBlockBreakApproachPath.isFinished()
                    && this.setPath(this.cachedBlockBreakApproachPath, speed)) {
                return true;
            }
        }

        double x = this.cachedBlockBreakApproachLanding.x - this.creature.posX;
        double y = this.cachedBlockBreakApproachLanding.y - this.creature.getEntityBoundingBox().minY;
        double z = this.cachedBlockBreakApproachLanding.z - this.creature.posZ;
        if (x * x + z * z <= BLOCK_BREAK_SCAN_STEP * BLOCK_BREAK_SCAN_STEP
                && Math.abs(y) <= BLOCK_BREAK_SCAN_STEP) {
            this.cachedBlockBreakApproachPath = null;
            this.cachedBlockBreakApproachLanding = null;
            return false;
        }

        this.clearPath();
        this.creature.getMoveHelper().setMoveTo(
                this.cachedBlockBreakApproachLanding.x,
                this.cachedBlockBreakApproachLanding.y,
                this.cachedBlockBreakApproachLanding.z,
                speed
        );
        return true;
    }

    @NotNull
    public Map<BlockPos, BlockBreakPlanEntry> copyPlannedBlockBreaks() {
        return new HashMap<>(this.cachedBlockBreakPlan);
    }

    @Nullable
    public BlockBreakPlanEntry getPlannedBlockBreak(@NotNull BlockPos blockPos) {
        return this.cachedBlockBreakPathResult ? this.cachedBlockBreakPlan.get(blockPos) : null;
    }

    public void markBlockBreakDenied(@NotNull BlockPos blockPos) {
        this.temporarilyDeniedBlockBreaks.put(
                blockPos.toImmutable(),
                this.world.getTotalWorldTime() + BLOCK_BREAK_DENIAL_TICKS
        );
        this.invalidateBlockBreakPathCache();
    }

    public boolean isBlockBreakTemporarilyDenied(@NotNull BlockPos blockPos) {
        Long denialEndTime = this.temporarilyDeniedBlockBreaks.get(blockPos);
        if (denialEndTime == null) return false;
        if (this.world.getTotalWorldTime() < denialEndTime) return true;

        this.temporarilyDeniedBlockBreaks.remove(blockPos);
        return false;
    }

    private void clearExpiredBlockBreakDenials() {
        long worldTime = this.world.getTotalWorldTime();
        this.temporarilyDeniedBlockBreaks.entrySet().removeIf(entry -> entry.getValue() <= worldTime);
    }

    @Nullable
    private BlockBreakRoute calculateBlockBreakPath(Entity target) {
        if (!ForgeEventFactory.getMobGriefingEvent(this.world, this.creature)) return null;

        BlockBreakRoute directRoute = this.findBlockBreakRoute(target);
        if (directRoute == null) return null;

        Path ordinaryPath = this.findFreshPathToEntityLiving(target);
        boolean ordinaryPathIsUsable = ordinaryPath != null
                && this.pathIsSafe(ordinaryPath)
                && this.pathLeapArcsAreClear(ordinaryPath);
        BlockBreakRoute plannedRoute = ordinaryPathIsUsable
                ? this.removeLeapTraversedObstructions(ordinaryPath, directRoute, target)
                : directRoute;
        if (plannedRoute == null || !this.routeObstructionsAreBreakable(plannedRoute)) return null;
        if (!ordinaryPathIsUsable || !this.pathReachesTarget(ordinaryPath, target)) return plannedRoute;
        return this.pathLength(ordinaryPath, target)
                > plannedRoute.length() + BLOCK_BREAK_SHORTCUT_EPSILON
                ? plannedRoute
                : null;
    }

    @Nullable
    private Path findFreshPathToEntityLiving(@NotNull Entity target) {
        Path activePath = this.currentPath;
        this.currentPath = null;
        Path freshPath = this.getPathToEntityLiving(target);
        this.currentPath = activePath;
        return freshPath;
    }

    private boolean routeObstructionsAreBreakable(@NotNull BlockBreakRoute route) {
        for (BlockBreakObstruction obstruction : route.obstructions().values()) {
            if (!obstruction.breakable()) return false;
        }
        return true;
    }

    public boolean pathLeapArcsAreClear(@NotNull Path path) {
        int firstEdgeEndIndex = Math.max(1, path.getCurrentPathIndex());
        for (int index = firstEdgeEndIndex; index < path.getCurrentPathLength(); index++) {
            PathPoint from = path.getPathPointFromIndex(index - 1);
            PathPoint to = path.getPathPointFromIndex(index);
            if (this.riftNodeProcessor.isLeapEdge(from, to)
                    && !this.riftNodeProcessor.hasClearLeapArc(from, to)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private BlockBreakRoute removeLeapTraversedObstructions(
            @NotNull Path path,
            @NotNull BlockBreakRoute route,
            @NotNull Entity target
    ) {
        double leapClearance = this.creature.getNavigationBuilder().getLeapHeight() + 1E-3D;
        Set<BlockPos> leapTraversedObstructions = new HashSet<>();
        Map<Integer, Double> firstObstructionDistanceByLeapEdge = new HashMap<>();
        int firstEdgeEndIndex = Math.max(1, path.getCurrentPathIndex());
        for (int index = firstEdgeEndIndex; index < path.getCurrentPathLength(); index++) {
            PathPoint from = path.getPathPointFromIndex(index - 1);
            PathPoint to = path.getPathPointFromIndex(index);
            if (!this.riftNodeProcessor.isLeapEdge(from, to)
                    || !this.riftNodeProcessor.hasClearLeapArc(from, to)) {
                continue;
            }

            for (BlockBreakObstruction obstruction : route.obstructions().values()) {
                if (obstruction.collisionBounds().maxY - obstruction.routeFeetY() <= leapClearance
                        && this.pathEdgeCrossesObstruction(from, to, obstruction)) {
                    leapTraversedObstructions.add(obstruction.blockPos());
                    firstObstructionDistanceByLeapEdge.merge(
                            index,
                            obstruction.firstDistance(),
                            Math::min
                    );
                }
            }
        }
        if (leapTraversedObstructions.isEmpty()) return route;

        Map<BlockPos, BlockBreakObstruction> remainingObstructions = new HashMap<>(route.obstructions());
        leapTraversedObstructions.forEach(remainingObstructions::remove);
        if (remainingObstructions.isEmpty()) return null;

        double firstRemainingObstructionDistance = Double.POSITIVE_INFINITY;
        for (BlockBreakObstruction obstruction : remainingObstructions.values()) {
            firstRemainingObstructionDistance = Math.min(
                    firstRemainingObstructionDistance,
                    obstruction.firstDistance()
            );
        }

        Path approachPath = null;
        Vec3d approachLanding = null;
        double plannedLength = route.length();
        for (int index = firstEdgeEndIndex; index < path.getCurrentPathLength(); index++) {
            Double firstTraversedDistance = firstObstructionDistanceByLeapEdge.get(index);
            if (firstTraversedDistance == null
                    || firstTraversedDistance + BLOCK_BREAK_SHORTCUT_EPSILON
                    >= firstRemainingObstructionDistance) {
                continue;
            }

            approachPath = this.copyPathThrough(path, index);
            PathPoint landing = path.getPathPointFromIndex(index);
            double centerOffset = MathHelper.floor(this.creature.width + 1F) * 0.5D;
            approachLanding = new Vec3d(
                    landing.x + centerOffset,
                    landing.y,
                    landing.z + centerOffset
            );
            plannedLength = this.pathLengthThrough(path, index)
                    + this.distanceFromPathPointToTarget(landing, target);
            break;
        }
        return new BlockBreakRoute(
                plannedLength,
                remainingObstructions,
                approachPath,
                approachLanding
        );
    }

    @NotNull
    private Path copyPathThrough(@NotNull Path path, int finalIndex) {
        int firstIndex = Math.min(path.getCurrentPathIndex(), finalIndex);
        PathPoint[] points = new PathPoint[finalIndex - firstIndex + 1];
        for (int index = firstIndex; index <= finalIndex; index++) {
            points[index - firstIndex] = path.getPathPointFromIndex(index);
        }
        return new Path(points);
    }

    private boolean pathEdgeCrossesObstruction(
            @NotNull PathPoint from,
            @NotNull PathPoint to,
            @NotNull BlockBreakObstruction obstruction
    ) {
        double centerOffset = MathHelper.floor(this.creature.width + 1F) * 0.5D;
        double fromX = from.x + centerOffset;
        double fromZ = from.z + centerOffset;
        double toX = to.x + centerOffset;
        double toZ = to.z + centerOffset;
        double displacementX = toX - fromX;
        double displacementZ = toZ - fromZ;
        double horizontalDistance = Math.hypot(displacementX, displacementZ);
        int samples = Math.max(1, (int)Math.ceil(horizontalDistance / BLOCK_BREAK_SCAN_STEP));
        AxisAlignedBB creatureBounds = this.creature.getEntityBoundingBox();
        double halfWidthX = (creatureBounds.maxX - creatureBounds.minX) * 0.5D;
        double halfWidthZ = (creatureBounds.maxZ - creatureBounds.minZ) * 0.5D;
        AxisAlignedBB collisionBounds = obstruction.collisionBounds();

        for (int sample = 0; sample <= samples; sample++) {
            double progress = (double)sample / samples;
            double centerX = fromX + displacementX * progress;
            double centerZ = fromZ + displacementZ * progress;
            if (collisionBounds.maxX > centerX - halfWidthX + 1E-5D
                    && collisionBounds.minX < centerX + halfWidthX - 1E-5D
                    && collisionBounds.maxZ > centerZ - halfWidthZ + 1E-5D
                    && collisionBounds.minZ < centerZ + halfWidthZ - 1E-5D) {
                return true;
            }
        }
        return false;
    }

    private double pathLength(@NotNull Path path, @NotNull Entity target) {
        int finalIndex = path.getCurrentPathLength() - 1;
        if (finalIndex < path.getCurrentPathIndex()) return this.creature.getDistance(target);
        return this.pathLengthThrough(path, finalIndex)
                + this.distanceFromPathPointToTarget(path.getPathPointFromIndex(finalIndex), target);
    }

    private double pathLengthThrough(@NotNull Path path, int finalIndex) {
        double previousX = this.creature.posX;
        double previousY = this.creature.getEntityBoundingBox().minY;
        double previousZ = this.creature.posZ;
        double length = 0D;
        double centerOffset = MathHelper.floor(this.creature.width + 1F) * 0.5D;

        for (int index = path.getCurrentPathIndex(); index <= finalIndex; index++) {
            PathPoint point = path.getPathPointFromIndex(index);
            double pointX = point.x + centerOffset;
            double pointY = point.y;
            double pointZ = point.z + centerOffset;
            double x = pointX - previousX;
            double y = pointY - previousY;
            double z = pointZ - previousZ;
            length += Math.sqrt(x * x + y * y + z * z);
            previousX = pointX;
            previousY = pointY;
            previousZ = pointZ;
        }
        return length;
    }

    private double distanceFromPathPointToTarget(@NotNull PathPoint point, @NotNull Entity target) {
        double centerOffset = MathHelper.floor(this.creature.width + 1F) * 0.5D;
        double x = target.posX - (point.x + centerOffset);
        double y = target.getEntityBoundingBox().minY - point.y;
        double z = target.posZ - (point.z + centerOffset);
        return Math.sqrt(x * x + y * y + z * z);
    }

    @Nullable
    private BlockBreakRoute findBlockBreakRoute(Entity target) {
        double displacementX = target.posX - this.creature.posX;
        double displacementZ = target.posZ - this.creature.posZ;
        double horizontalDistance = Math.sqrt(displacementX * displacementX + displacementZ * displacementZ);
        if (horizontalDistance < 1E-4D) return null;

        double directionX = displacementX / horizontalDistance;
        double directionZ = displacementZ / horizontalDistance;
        AxisAlignedBB startingBounds = this.creature.getEntityBoundingBox();
        AxisAlignedBB targetBounds = target.getEntityBoundingBox();
        double creatureRadius = this.projectedHorizontalRadius(startingBounds, directionX, directionZ);
        double targetRadius = this.projectedHorizontalRadius(targetBounds, directionX, directionZ);
        double travelDistance = horizontalDistance - creatureRadius - targetRadius;
        if (travelDistance <= BLOCK_BREAK_SHORTCUT_EPSILON) return null;

        int samples = Math.max(1, (int)Math.ceil(travelDistance / BLOCK_BREAK_SCAN_STEP));
        RiftCreatureWalkNodeProcessor directNodeProcessor = new RiftCreatureWalkNodeProcessor(this.creature, false);
        directNodeProcessor.init(this.world, this.creature);
        Map<BlockPos, BlockBreakObstruction> routeObstructions = new HashMap<>();
        double routeFeetY = startingBounds.minY;
        double targetFeetY = targetBounds.minY;
        double previousX = this.creature.posX;
        double previousZ = this.creature.posZ;
        double routeLength = 0D;

        boolean routeInvalid = false;
        for (int sample = 1; sample <= samples; sample++) {
            double sampleDistance = travelDistance * sample / samples;
            double offsetX = directionX * sampleDistance;
            double offsetZ = directionZ * sampleDistance;
            BlockBreakRouteSample routeSample = this.findBlockBreakRouteSample(
                    startingBounds,
                    offsetX,
                    offsetZ,
                    sampleDistance,
                    routeFeetY,
                    targetFeetY,
                    directNodeProcessor
            );
            if (routeSample == null) {
                routeInvalid = true;
                break;
            }

            double sampleX = (routeSample.bounds().minX + routeSample.bounds().maxX) * 0.5D;
            double sampleZ = (routeSample.bounds().minZ + routeSample.bounds().maxZ) * 0.5D;
            routeLength += Math.sqrt(
                    Math.pow(sampleX - previousX, 2D)
                            + Math.pow(routeSample.bounds().minY - routeFeetY, 2D)
                            + Math.pow(sampleZ - previousZ, 2D)
            );
            routeFeetY = routeSample.bounds().minY;
            previousX = sampleX;
            previousZ = sampleZ;
            for (BlockBreakObstruction obstruction : routeSample.obstructions().values()) {
                routeObstructions.merge(
                        obstruction.blockPos(),
                        obstruction,
                        this::mergeBlockBreakObstructions
                );
            }
        }
        BlockBreakRoute route = null;
        if (!routeInvalid && !routeObstructions.isEmpty()) {
            routeLength += Math.sqrt(
                    Math.pow(target.posX - previousX, 2D)
                            + Math.pow(targetFeetY - routeFeetY, 2D)
                            + Math.pow(target.posZ - previousZ, 2D)
            );
            route = new BlockBreakRoute(routeLength, routeObstructions, null, null);
        }
        directNodeProcessor.postProcess();
        return route;
    }

    @Nullable
    private BlockBreakRouteSample findBlockBreakRouteSample(
            AxisAlignedBB startingBounds,
            double offsetX,
            double offsetZ,
            double sampleDistance,
            double previousFeetY,
            double targetFeetY,
            RiftCreatureWalkNodeProcessor directNodeProcessor
    ) {
        double[] candidateFeetLevels = new double[]{
                previousFeetY,
                startingBounds.minY,
                targetFeetY
        };
        BlockBreakRouteSample bestSample = null;
        for (int index = 0; index < candidateFeetLevels.length; index++) {
            double candidateFeetY = candidateFeetLevels[index];
            boolean duplicate = false;
            for (int priorIndex = 0; priorIndex < index; priorIndex++) {
                if (Math.abs(candidateFeetY - candidateFeetLevels[priorIndex]) < BLOCK_BREAK_SHORTCUT_EPSILON) {
                    duplicate = true;
                    break;
                }
            }
            if (duplicate) continue;

            AxisAlignedBB candidateBounds = startingBounds.offset(
                    offsetX,
                    candidateFeetY - startingBounds.minY,
                    offsetZ
            );
            BlockBreakRouteSample candidate = this.evaluateBlockBreakRouteSample(
                    candidateBounds,
                    sampleDistance,
                    previousFeetY,
                    startingBounds.minY,
                    targetFeetY,
                    directNodeProcessor
            );
            if (candidate == null) continue;

            int candidateUnbreakableCount = this.unbreakableObstructionCount(candidate);
            int bestUnbreakableCount = bestSample == null
                    ? Integer.MAX_VALUE
                    : this.unbreakableObstructionCount(bestSample);
            if (bestSample == null
                    || candidateUnbreakableCount < bestUnbreakableCount
                    || candidateUnbreakableCount == bestUnbreakableCount
                    && candidate.obstructions().size() < bestSample.obstructions().size()
                    || candidateUnbreakableCount == bestUnbreakableCount
                    && candidate.obstructions().size() == bestSample.obstructions().size()
                    && Math.abs(candidate.bounds().minY - previousFeetY)
                    < Math.abs(bestSample.bounds().minY - previousFeetY)) {
                bestSample = candidate;
            }
        }
        return bestSample;
    }

    private int unbreakableObstructionCount(@NotNull BlockBreakRouteSample sample) {
        int count = 0;
        for (BlockBreakObstruction obstruction : sample.obstructions().values()) {
            if (!obstruction.breakable()) count++;
        }
        return count;
    }

    @Nullable
    private BlockBreakRouteSample evaluateBlockBreakRouteSample(
            AxisAlignedBB bounds,
            double sampleDistance,
            double previousFeetY,
            double startingFeetY,
            double targetFeetY,
            RiftCreatureWalkNodeProcessor directNodeProcessor
    ) {
        if (this.creature.isNocturnalSleepPosition(new BlockPos(
                (bounds.minX + bounds.maxX) * 0.5D, bounds.minY, (bounds.minZ + bounds.maxZ) * 0.5D))) return null;
        boolean swimmableRoute = this.routeCrossesSwimmableBlock(bounds);
        if (!this.hasFullRouteSupport(bounds, startingFeetY, targetFeetY) && !swimmableRoute) {
            return null;
        }

        int floorY = MathHelper.floor(bounds.minY + 1E-3D);
        BlockPos minimum = new BlockPos(
                Math.floor(bounds.minX + 1E-5D),
                floorY,
                Math.floor(bounds.minZ + 1E-5D)
        );
        BlockPos maximum = new BlockPos(
                Math.ceil(bounds.maxX - 1E-5D) - 1D,
                Math.ceil(bounds.maxY - 1E-5D) - 1D,
                Math.ceil(bounds.maxZ - 1E-5D) - 1D
        );

        for (int x = minimum.getX(); x <= maximum.getX(); x++) {
            for (int z = minimum.getZ(); z <= maximum.getZ(); z++) {
                PathNodeType nodeType = directNodeProcessor.getPathNodeType(
                        this.world, x, floorY, z,
                        this.creature, 1, 1, 1, false, false
                );
                if (this.isDangerous(nodeType)) return null;
            }
        }

        boolean standardJumpAllowed = this.creature.getNavigationBuilder().getCanWalk() && !swimmableRoute;
        Map<BlockPos, BlockBreakObstruction> obstructions = new HashMap<>();
        for (BlockPos blockPos : BlockPos.getAllInBoxMutable(minimum, maximum)) {
            BlockPos immutablePos = blockPos.toImmutable();
            IBlockState blockState = this.world.getBlockState(immutablePos);
            AxisAlignedBB collisionBounds = blockState.getCollisionBoundingBox(this.world, immutablePos);
            if (collisionBounds == null) continue;

            AxisAlignedBB worldCollisionBounds = collisionBounds.offset(immutablePos);
            if (!worldCollisionBounds.intersects(bounds)) continue;

            BlockBreakPlanEntry planEntry = new BlockBreakPlanEntry(bounds, previousFeetY, standardJumpAllowed);
            if (standardJumpAllowed && this.isStandardJumpable(planEntry, worldCollisionBounds)
                    || !standardJumpAllowed
                    && worldCollisionBounds.maxY <= previousFeetY + this.creature.stepHeight + 1E-3D
            ) {
                continue;
            }
            obstructions.put(immutablePos, new BlockBreakObstruction(
                    immutablePos,
                    worldCollisionBounds,
                    bounds,
                    previousFeetY,
                    sampleDistance,
                    standardJumpAllowed,
                    !this.isBlockBreakTemporarilyDenied(blockPos) && this.creature.canBreakBlock(blockPos)
            ));
        }
        return new BlockBreakRouteSample(bounds, obstructions);
    }

    private BlockBreakObstruction mergeBlockBreakObstructions(@NotNull BlockBreakObstruction first, @NotNull BlockBreakObstruction second) {
        BlockBreakObstruction lowerApproach = first.routeFeetY() <= second.routeFeetY() ? first : second;
        return new BlockBreakObstruction(
                first.blockPos(),
                first.collisionBounds(),
                lowerApproach.routeBounds(),
                Math.min(first.routeFeetY(), second.routeFeetY()),
                Math.min(first.firstDistance(), second.firstDistance()),
                first.standardJumpAllowed() && second.standardJumpAllowed(),
                first.breakable() && second.breakable()
        );
    }

    public boolean isStandardJumpable(@NotNull BlockBreakPlanEntry planEntry, @NotNull AxisAlignedBB collisionBounds) {
        if (!planEntry.standardJumpAllowed() || !this.creature.getNavigationBuilder().getCanWalk()
                || this.creature.bodyTouchingLiquid()
                || collisionBounds.maxY > planEntry.routeFeetY() + DIRECT_SUPPORT_VERTICAL_RANGE + 1E-3D
        ) {
            return false;
        }

        AxisAlignedBB raisedBounds = planEntry.routeBounds().offset(
                0D,
                collisionBounds.maxY - planEntry.routeBounds().minY,
                0D
        );
        return !this.world.collidesWithAnyBlock(raisedBounds);
    }

    private boolean hasFullRouteSupport(AxisAlignedBB bounds, double startingFeetY, double targetFeetY) {
        double insetX = Math.min(DIRECT_SUPPORT_PROBE_RADIUS, (bounds.maxX - bounds.minX) * 0.25D);
        double insetZ = Math.min(DIRECT_SUPPORT_PROBE_RADIUS, (bounds.maxZ - bounds.minZ) * 0.25D);
        double minimumX = bounds.minX + insetX;
        double maximumX = bounds.maxX - insetX;
        double minimumZ = bounds.minZ + insetZ;
        double maximumZ = bounds.maxZ - insetZ;
        double centerX = (bounds.minX + bounds.maxX) * 0.5D;
        double centerZ = (bounds.minZ + bounds.maxZ) * 0.5D;

        //The center selects the discrete floor level. Corners may straddle the lower and
        //upper surfaces during a normal one-block step, but every point still needs support.
        return this.hasRouteSupportAt(centerX, centerZ, bounds.minY)
                && this.hasRouteSupportAtEitherLevel(minimumX, minimumZ, startingFeetY, targetFeetY)
                && this.hasRouteSupportAtEitherLevel(minimumX, maximumZ, startingFeetY, targetFeetY)
                && this.hasRouteSupportAtEitherLevel(maximumX, minimumZ, startingFeetY, targetFeetY)
                && this.hasRouteSupportAtEitherLevel(maximumX, maximumZ, startingFeetY, targetFeetY);
    }

    private boolean hasRouteSupportAtEitherLevel(double x, double z, double startingFeetY, double targetFeetY) {
        return this.hasRouteSupportAt(x, z, startingFeetY)
                || Math.abs(targetFeetY - startingFeetY) >= BLOCK_BREAK_SHORTCUT_EPSILON
                && this.hasRouteSupportAt(x, z, targetFeetY);
    }

    private boolean hasRouteSupportAt(double x, double z, double feetY) {
        AxisAlignedBB supportProbe = new AxisAlignedBB(
                x - 1E-3D,
                feetY - BLOCK_BREAK_SUPPORT_DEPTH,
                z - 1E-3D,
                x + 1E-3D,
                feetY + 1E-3D,
                z + 1E-3D
        );
        BlockPos minimum = new BlockPos(supportProbe.minX, supportProbe.minY, supportProbe.minZ);
        BlockPos maximum = new BlockPos(supportProbe.maxX, supportProbe.maxY, supportProbe.maxZ);
        for (BlockPos blockPos : BlockPos.getAllInBoxMutable(minimum, maximum)) {
            IBlockState blockState = this.world.getBlockState(blockPos);
            AxisAlignedBB collisionBounds = blockState.getCollisionBoundingBox(this.world, blockPos);
            if (collisionBounds == null) continue;

            AxisAlignedBB worldCollisionBounds = collisionBounds.offset(blockPos);
            if (worldCollisionBounds.maxY <= feetY + 1E-3D
                    && worldCollisionBounds.maxY >= feetY - BLOCK_BREAK_SUPPORT_DEPTH - 1E-3D
                    && worldCollisionBounds.intersects(supportProbe)) {
                return true;
            }
        }
        return false;
    }

    private double projectedHorizontalRadius(AxisAlignedBB bounds, double directionX, double directionZ) {
        double halfWidthX = (bounds.maxX - bounds.minX) * 0.5D;
        double halfWidthZ = (bounds.maxZ - bounds.minZ) * 0.5D;
        return Math.abs(directionX) * halfWidthX + Math.abs(directionZ) * halfWidthZ;
    }

    private record BlockBreakRoute(
            double length,
            Map<BlockPos, BlockBreakObstruction> obstructions,
            @Nullable Path approachPath,
            @Nullable Vec3d approachLanding
    ) {}

    private record BlockBreakRouteSample(AxisAlignedBB bounds, Map<BlockPos, BlockBreakObstruction> obstructions) {}

    private record BlockBreakObstruction(
            BlockPos blockPos,
            AxisAlignedBB collisionBounds,
            AxisAlignedBB routeBounds,
            double routeFeetY,
            double firstDistance,
            boolean standardJumpAllowed,
            boolean breakable
    ) {}

    public record BlockBreakPlanEntry(AxisAlignedBB routeBounds, double routeFeetY, boolean standardJumpAllowed) {}

    private boolean routeCrossesSwimmableBlock(AxisAlignedBB bounds) {
        if (!this.creature.getNavigationBuilder().getCanSwim()) return false;

        BlockPos minimum = new BlockPos(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos maximum = new BlockPos(bounds.maxX, bounds.minY, bounds.maxZ);
        for (BlockPos blockPos : BlockPos.getAllInBoxMutable(minimum, maximum)) {
            IBlockState blockState = this.world.getBlockState(blockPos);
            if (RiftUtil.blockMatchesWhitelist(blockState, this.creature.getNavigationBuilder().getSwimmingBlockWhitelist())) return true;
        }
        return false;
    }

    private void updateWalkingPathCache(Entity target) {
        BlockPos origin = new BlockPos(this.creature);
        BlockPos destination = new BlockPos(target);
        long worldTime = this.world.getTotalWorldTime();
        boolean cacheExpired = worldTime < this.cachedWalkingPathTime || worldTime - this.cachedWalkingPathTime >= WALKING_PATH_CACHE_TICKS;
        if (cacheExpired || !origin.equals(this.cachedWalkingPathOrigin) || !destination.equals(this.cachedWalkingPathTarget)) {
            this.cachedWalkingPathOrigin = origin;
            this.cachedWalkingPathTarget = destination;
            this.cachedWalkingPathTime = worldTime;
            this.updateWalkingPathResults(target);
        }
    }

    private void updateWalkingPathResults(Entity target) {
        this.cachedWalkingPathResult = false;
        this.supportCheckPending = false;
        this.cachedSafeDownwardWalkingPathResult = false;
        this.cachedCompleteWalkingPath = null;
        if (!this.canNavigate()) return;

        RiftCreatureWalkNodeProcessor walkingProcessor = new RiftCreatureWalkNodeProcessor(this.creature, false);
        walkingProcessor.setCanEnterDoors(this.nodeProcessor.getCanEnterDoors());
        walkingProcessor.setCanOpenDoors(this.nodeProcessor.getCanOpenDoors());
        walkingProcessor.setCanSwim(this.nodeProcessor.getCanSwim());
        PathFinder walkingPathFinder = new PathFinder(walkingProcessor);
        float searchRange = this.getPathSearchRange();
        BlockPos cacheCenter = new BlockPos(this.creature).up();
        int cacheRadius = (int)(searchRange + 16F);
        ChunkCache chunkCache = new ChunkCache(
                this.world,
                cacheCenter.add(-cacheRadius, -cacheRadius, -cacheRadius),
                cacheCenter.add(cacheRadius, cacheRadius, cacheRadius),
                0
        );
        Path path = walkingPathFinder.findPath(chunkCache, this.creature, target, searchRange);
        if (!this.pathReachesTarget(path, target)) return;

        //a partial walking path ending at the same height can merely be the near edge of a gap
        //only a path that reaches the target node proves that walking down is possible
        this.cachedSafeDownwardWalkingPathResult = this.pathIsSafe(path);
        if (this.cachedSafeDownwardWalkingPathResult) this.cachedCompleteWalkingPath = path;
        this.supportCheckPending = this.pathIsStraight(path);
    }

    private boolean pathIsStraight(Path path) {
        if (path.getCurrentPathLength() <= 1) return true;

        PathPoint start = path.getPathPointFromIndex(0);
        PathPoint end = path.getFinalPathPoint();
        if (end == null) return false;
        double directionX = end.x - start.x;
        double directionZ = end.z - start.z;
        double lengthSq = directionX * directionX + directionZ * directionZ;
        if (lengthSq < 1E-6D) return true;

        double lastProgress = 0D;
        for (int index = 1; index < path.getCurrentPathLength(); index++) {
            PathPoint point = path.getPathPointFromIndex(index);
            double pointX = point.x - start.x;
            double pointZ = point.z - start.z;
            double progress = (pointX * directionX + pointZ * directionZ) / lengthSq;
            if (progress + 1E-6D < lastProgress) return false;

            double closestX = directionX * Math.clamp(progress, 0D, 1D);
            double closestZ = directionZ * Math.clamp(progress, 0D, 1D);
            double deviationX = pointX - closestX;
            double deviationZ = pointZ - closestZ;
            if (deviationX * deviationX + deviationZ * deviationZ > MAXIMUM_STRAIGHT_PATH_DEVIATION_SQUARED) {
                return false;
            }
            lastProgress = progress;
        }
        return true;
    }

    private boolean directRouteHasSupport(Entity target) {
        double displacementX = target.posX - this.creature.posX;
        double displacementY = target.posY - this.creature.getEntityBoundingBox().minY;
        double displacementZ = target.posZ - this.creature.posZ;
        double horizontalDistance = Math.sqrt(displacementX * displacementX + displacementZ * displacementZ);
        int samples = Math.max(1, (int)Math.ceil(horizontalDistance / DIRECT_SUPPORT_SCAN_STEP));

        for (int sample = 1; sample <= samples; sample++) {
            double progress = (double)sample / samples;
            double sampleX = this.creature.posX + displacementX * progress;
            double sampleY = this.creature.getEntityBoundingBox().minY + displacementY * progress;
            double sampleZ = this.creature.posZ + displacementZ * progress;
            AxisAlignedBB supportProbe = new AxisAlignedBB(
                    sampleX - DIRECT_SUPPORT_PROBE_RADIUS,
                    sampleY - DIRECT_SUPPORT_VERTICAL_RANGE,
                    sampleZ - DIRECT_SUPPORT_PROBE_RADIUS,
                    sampleX + DIRECT_SUPPORT_PROBE_RADIUS,
                    sampleY + DIRECT_SUPPORT_VERTICAL_RANGE,
                    sampleZ + DIRECT_SUPPORT_PROBE_RADIUS
            );
            if (!this.world.collidesWithAnyBlock(supportProbe)) return false;
        }
        return true;
    }
}
