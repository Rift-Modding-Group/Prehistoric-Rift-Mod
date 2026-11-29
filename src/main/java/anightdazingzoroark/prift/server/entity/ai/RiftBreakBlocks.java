package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreaturePathNavigate;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Clears a planned corridor without selecting or running a combat move.
 */
public class RiftBreakBlocks extends EntityAIBase {
    @NotNull
    private RiftCreature creature;

    public RiftBreakBlocks(@NotNull RiftCreature creature) {
        this.creature = creature;
        this.setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase target = this.creature.getAttackTarget();
        return !this.creature.isBeingRidden() && !this.creature.getIsSleeping() && !this.creature.isStaggered()
                && !this.creature.isBoxSitting() && !this.creature.isMoveUseBlocked() && !this.creature.isLeaping()
                && this.creature.getCurrentMove().isEmpty() && !this.creature.isSprinting()
                && !this.creature.getBlockBreakAnimations().isEmpty() && target != null && target.isEntityAlive()
                && !this.creature.getAnimationData().getAnimatedBoundingBoxesByTag().getOrDefault("frontZone", List.of()).isEmpty()
                && ForgeEventFactory.getMobGriefingEvent(this.creature.world, this.creature)
                && this.creature.getCreaturePathNavigate().shouldUseBlockBreakPath(target);
    }

    @Override
    public void startExecuting() {
        this.creature.setUseBlockBreak(true);
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (this.creature.isBeingRidden() || this.creature.getIsSleeping() || this.creature.isStaggered()
                || this.creature.isBoxSitting() || this.creature.isMoveUseBlocked()) return false;
        return this.creature.isBreakingBlocks() || this.creature.isLeaping() || this.shouldExecute();
    }

    @Override
    public boolean isInterruptible() {
        return !this.creature.isBreakingBlocks() && !this.creature.isLeaping();
    }

    @Override
    public void updateTask() {
        if (this.creature.isBreakingBlocks() || this.creature.isLeaping()) return;
        EntityLivingBase target = this.creature.getAttackTarget();
        if (target == null || !target.isEntityAlive()) return;

        RiftCreaturePathNavigate navigation = this.creature.getCreaturePathNavigate();
        Vec3d approach = navigation.getBlockBreakApproachPosition();
        double x = (approach == null ? target.posX : approach.x) - this.creature.posX;
        double z = (approach == null ? target.posZ : approach.z) - this.creature.posZ;
        if (x * x + z * z >= 1E-4D) {
            float yaw = (float) Math.toDegrees(Math.atan2(-x, z));
            this.creature.rotationYaw = this.creature.prevRotationYaw = yaw;
            this.creature.renderYawOffset = this.creature.prevRenderYawOffset = yaw;
            this.creature.rotationYawHead = this.creature.prevRotationYawHead = yaw;
        }
        this.creature.setUnableToPathToTarget(false);
        if (this.creature.hasBreakableBlocksInFront()) {
            this.creature.setBreakingBlocks(true);
        }
        else if (!navigation.tryMoveAlongBlockBreakApproach(1D)) {
            navigation.clearPath();
            this.creature.getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1D);
        }
    }

    @Override
    public void resetTask() {
        this.creature.setUseBlockBreak(false);
        this.creature.getNavigator().clearPath();
    }
}
