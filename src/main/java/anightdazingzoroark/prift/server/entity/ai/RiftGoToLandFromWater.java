package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RiftGoToLandFromWater extends EntityAIBase {
    private static final double DETECT_RANGE = 16;
    @NotNull
    private final RiftCreature creature;
    @Nullable
    protected BlockPos landBlockPos;
    @Nullable
    private BlockPos failedSearchOrigin;
    private long retryTick;

    public RiftGoToLandFromWater(@NotNull RiftCreature creature) {
        this.creature = creature;
        this.setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        //cannot search when staggered
        if (this.creature.isStaggered() || this.creature.isBoxSitting()) return false;

        //cannot search when ridden
        if (this.creature.isBeingRidden()) return false;

        if (!this.creature.getPhaseConfiguration().getNavigation().getCanWalk()) return false;

        //cannot search if not in water
        if (!this.creature.bodyTouchingLiquid()) return false;

        long now = this.creature.world.getTotalWorldTime();
        BlockPos origin = this.creature.getPosition();
        if (now < this.retryTick && origin.equals(this.failedSearchOrigin)) return false;
        this.landBlockPos = this.creature.findNearestLandBlock(DETECT_RANGE, false);
        if (this.landBlockPos == null) {
            this.failedSearchOrigin = origin;
            this.retryTick = now + 10;
            return false;
        }
        this.failedSearchOrigin = null;
        return true;
    }


    @Override
    public boolean shouldContinueExecuting() {
        if (this.creature.isBeingRidden() || this.creature.isStaggered() || this.creature.isBoxSitting()) return false;
        BlockPos creaturePos = this.creature.getPosition();
        return this.creature.world.getBlockState(creaturePos).getMaterial() != Material.AIR
                || !this.creature.world.getBlockState(creaturePos.down()).getMaterial().isSolid();
    }

    @Override
    public void resetTask() {
        this.creature.getNavigator().clearPath();
        this.creature.getMoveHelper().setMoveTo(this.creature.posX, this.creature.posY, this.creature.posZ, 0D);
        this.landBlockPos = null;
    }

    @Override
    public void updateTask() {
        if (this.landBlockPos == null || this.creature.isBoxSitting()) return;

        if (this.creature.tryMoveOntoShore(this.landBlockPos)) {
            this.creature.getNavigator().clearPath();
            this.creature.getMoveHelper().setMoveTo(
                    this.creature.posX,
                    this.creature.posY,
                    this.creature.posZ,
                    0D
            );
            return;
        }
        this.creature.getMoveHelper().setMoveTo(this.landBlockPos.getX() + 0.5D, this.landBlockPos.getY(), this.landBlockPos.getZ() + 0.5D, 1D);
    }

}
