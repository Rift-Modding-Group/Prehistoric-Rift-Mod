package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreaturePathNavigate;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
        this.setExecutionChance(this.creature.isInSwimmableBlock() ? 1 : 120);
        if (this.creature.isInSwimmableBlock()) this.makeUpdate();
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
