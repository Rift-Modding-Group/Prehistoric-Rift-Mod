package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxRange;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxTileEntity;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreaturePathNavigate;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreatureWalkNodeProcessor;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

public class RiftWander extends EntityAIWander {
    @NotNull
    private final RiftCreature creature;

    public RiftWander(@NotNull RiftCreature creature) {
        super(creature, 1D);
        this.creature = creature;
    }

    @Override
    @Nullable
    protected Vec3d getPosition() {
        if (this.creature.isFlying()) {
            Vec3d origin = this.creature.getPositionVector();
            Vec3d direction = Vec3d.fromPitchYaw(0f, this.creature.rotationYaw);
            Random random = this.creature.getRNG();
            int sizeX = MathHelper.floor(this.creature.width + 1f);
            int sizeY = MathHelper.floor(this.creature.height + 1f);
            int sizeZ = MathHelper.floor(this.creature.width + 1f);

            if (this.creature.isAiLandingRequested()) {
                Vec3d directLanding = null;
                Vec3d fallbackLanding = null;
                int startY = MathHelper.floor(origin.y);
                int minY = Math.max(1, startY - 24);
                for (int attempt = 0; attempt < 10; attempt++) {
                    int offsetX = attempt == 0 ? 0 : random.nextInt(21) - 10;
                    int offsetZ = attempt == 0 ? 0 : random.nextInt(21) - 10;
                    int blockX = MathHelper.floor(origin.x) + offsetX;
                    int blockZ = MathHelper.floor(origin.z) + offsetZ;
                    for (int y = startY; y >= minY; y--) {
                        BlockPos groundPos = new BlockPos(blockX, y - 1, blockZ);
                        IBlockState groundState = this.creature.world.getBlockState(groundPos);
                        if (groundState.getMaterial().isLiquid()) break;
                        if (!groundState.getMaterial().isSolid() && !groundState.isFullBlock()) continue;
                        BlockPos airPos = groundPos.up();
                        if (RiftCreatureWalkNodeProcessor.getFlyingNodeType(this.creature.world, airPos, sizeX, sizeY, sizeZ) != PathNodeType.OPEN) {
                            break;
                        }
                        Vec3d candidate = new Vec3d(blockX + 0.5D, airPos.getY(), blockZ + 0.5D);
                        if (!this.creature.isWithinDeploymentRange(candidate.x, candidate.y, candidate.z)) break;
                        fallbackLanding = candidate;
                        if (RiftCreaturePathNavigate.canFlyDirectly(this.creature.world, this.creature.getEntityBoundingBox(), candidate)) {
                            directLanding = candidate;
                        }
                        break;
                    }
                    if (directLanding != null) return directLanding;
                }
                return fallbackLanding;
            }

            Vec3d destination = null;
            Vec3d pathfindingDestination = null;
            double bestScore = -1D;
            for (int attempt = 0; attempt < 12; attempt++) {
                double angle = Math.toRadians(this.creature.rotationYaw + 90f) + (random.nextDouble() - 0.5D) * Math.PI * 1.35D;
                double horizontalRadius = 6D + random.nextDouble() * 12D;
                int blockX = MathHelper.floor(origin.x + Math.cos(angle) * horizontalRadius);
                int blockZ = MathHelper.floor(origin.z + Math.sin(angle) * horizontalRadius);
                int scanStartY = Math.clamp(MathHelper.floor(origin.y) + 8, 1, 250);
                int scanMinY = Math.max(1, MathHelper.floor(origin.y) - 24);
                int surfaceY = -1;
                for (int y = scanStartY; y >= scanMinY; y--) {
                    IBlockState state = this.creature.world.getBlockState(new BlockPos(blockX, y, blockZ));
                    if (state.getMaterial().isLiquid() || state.getMaterial().isSolid()
                            || state.getCollisionBoundingBox(this.creature.world, new BlockPos(blockX, y, blockZ)) != null) {
                        surfaceY = y + 1;
                        break;
                    }
                }
                int targetY;
                if (surfaceY > 0) targetY = Math.clamp(surfaceY + 5 + random.nextInt(10), 2, 248);
                else targetY = Math.clamp(MathHelper.floor(origin.y) + random.nextInt(9) - 4, 2, 248);

                BlockPos targetPos = new BlockPos(blockX, targetY, blockZ);
                if (RiftCreatureWalkNodeProcessor.getFlyingNodeType(this.creature.world, targetPos, sizeX, sizeY, sizeZ) != PathNodeType.OPEN) {
                    continue;
                }
                Vec3d candidate = new Vec3d(blockX + 0.5D, targetY, blockZ + 0.5D);
                if (!this.creature.isWithinDeploymentRange(candidate.x, candidate.y, candidate.z)) continue;
                pathfindingDestination = candidate;
                double x = candidate.x - origin.x;
                double z = candidate.z - origin.z;
                double score = x * x + z * z + Math.max(0D, x * direction.x + z * direction.z) * 4D;
                if (score > bestScore && RiftCreaturePathNavigate.canFlyDirectly(this.creature.world,
                        this.creature.getEntityBoundingBox(), candidate)) {
                    destination = candidate;
                    bestScore = score;
                }
            }
            if (destination != null) return destination;
            return pathfindingDestination;
        }

        CreatureBoxRange range = this.creature.getDeploymentRange();
        if (range != null && range.ship() != null && this.creature.getNavigationBuilder().getCanWalk()
                && !this.creature.isInSwimmableBlock()) {
            BlockPos center = new BlockPos(range.toLocal(this.creature.getPositionVector()));
            return CreatureBoxTileEntity.findStandingPosition(this.creature, range, center);
        }
        if (!this.creature.getNavigationBuilder().getCanSwim()) return super.getPosition();

        String[] swimmingBlocks = this.creature.getNavigationBuilder().getSwimmingBlockWhitelist();
        Vec3d origin = this.creature.getPositionVector();
        Vec3d direction = Vec3d.fromPitchYaw(0f, this.creature.rotationYaw);
        Vec3d destination = null;
        Vec3d pathfindingDestination = null;
        double bestScore = -1D;
        for (int attempt = 0; attempt < 10; attempt++) {
            Vec3d candidate = RandomPositionGenerator.findRandomTarget(this.creature, 10, 3);
            if (candidate == null || !this.creature.isWithinDeploymentRange(candidate.x, candidate.y, candidate.z)) continue;
            if (!RiftUtil.blockMatchesWhitelist(this.creature.world.getBlockState(new BlockPos(candidate)), swimmingBlocks)) continue;
            pathfindingDestination = candidate;
            double x = candidate.x - origin.x;
            double z = candidate.z - origin.z;
            double score = x * x + z * z + Math.max(0D, x * direction.x + z * direction.z) * 4D;
            if (score > bestScore && RiftCreaturePathNavigate.canSwimDirectly(this.creature.world,
                    this.creature.getEntityBoundingBox(), candidate, swimmingBlocks)) {
                destination = candidate;
                bestScore = score;
            }
        }
        if (destination != null) return destination;
        if (pathfindingDestination != null) return pathfindingDestination;
        if (!this.creature.isInSwimmableBlock() && this.creature.getNavigationBuilder().getCanWalk()) return super.getPosition();
        return null;
    }

    @Override
    public boolean shouldExecute() {
        if (!this.creature.canStartIdleTask()) return false;
        int executionChance = 120;
        if (this.creature.isInSwimmableBlock() || this.creature.isFlying()) executionChance = 1;
        this.setExecutionChance(executionChance);

        if (this.creature.isInSwimmableBlock() || this.creature.isFlying() && this.creature.isAiLandingRequested()) {
            this.makeUpdate();
        }
        return (!this.creature.isTamed() || this.creature.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE
                && this.creature.getBaseDeploymentBehavior() == RiftCreatureEnums.BaseDeploymentBehavior.WANDER)
                && !this.creature.getIsSleeping() && !this.creature.isStaggered() && this.creature.canLeadHerdBehavior() && super.shouldExecute();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return (!this.creature.isTamed() || this.creature.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE
                && this.creature.getBaseDeploymentBehavior() == RiftCreatureEnums.BaseDeploymentBehavior.WANDER)
                && !this.creature.getIsSleeping() && !this.creature.isStaggered() && this.creature.canLeadHerdBehavior() && super.shouldContinueExecuting();
    }

    @Override
    public void updateTask() {
        double computedSpeed = this.creature.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue();
        if (this.creature.isInWater() || this.creature.isInLava()) {
            computedSpeed *= this.creature.getEntityAttribute(EntityLivingBase.SWIM_SPEED).getAttributeValue();
        }
        this.creature.getNavigator().setSpeed(computedSpeed > 0.25D ? 0.25D / computedSpeed : 1D);
    }

    @Override
    public void resetTask() {
        if (this.creature.isTamed() && this.creature.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.BASE
                || this.creature.getBaseDeploymentBehavior() != RiftCreatureEnums.BaseDeploymentBehavior.WANDER
                || this.creature.isStaggered() || !this.creature.canLeadHerdBehavior()) this.creature.getNavigator().clearPath();
        super.resetTask();
    }
}
