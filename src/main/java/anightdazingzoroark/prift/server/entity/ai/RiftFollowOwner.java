package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.api.creature.RiftCreatureEnums.CreatureDeployment;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIFollowOwner;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.NotNull;

public class RiftFollowOwner extends EntityAIFollowOwner {
    @NotNull
    private final RiftCreature creature;
    private final double stopDistance;
    private int recalculatePath;

    public RiftFollowOwner(@NotNull RiftCreature creature, @NotNull CreatureDomesticationBuilder domestication) {
        super(creature, 1D, domestication.getOwnerFollowStartDistance(), domestication.getOwnerFollowDistance());
        this.creature = creature;
        this.stopDistance = domestication.getOwnerFollowDistance();
    }

    @Override
    public boolean shouldExecute() {
        return this.canFollow() && super.shouldExecute();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.canFollow() && super.shouldContinueExecuting();
    }

    @Override
    public void startExecuting() {
        super.startExecuting();
        this.recalculatePath = 0;
    }

    @Override
    public void updateTask() {
        if (this.stopDistance <= 4D) {
            super.updateTask();
            return;
        }

        EntityLivingBase owner = this.creature.getOwner();
        if (owner == null || this.creature.isSitting()) return;
        this.creature.getLookHelper().setLookPositionWithEntity(owner, 10f, this.creature.getVerticalFaceSpeed());
        if (--this.recalculatePath > 0) return;
        this.recalculatePath = 10;
        if (this.creature.getNavigator().tryMoveToEntityLiving(owner, 1D)
                || this.creature.getLeashed() || this.creature.isRiding() || this.creature.getDistanceSq(owner) < 144D) return;

        // Vanilla teleports within two blocks. Search around the configured distance instead.
        double direction = Math.atan2(this.creature.posZ - owner.posZ, this.creature.posX - owner.posX);
        int y = MathHelper.floor(owner.getEntityBoundingBox().minY);
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = direction + attempt * Math.TAU / 16D;
            int x = MathHelper.floor(owner.posX + Math.cos(angle) * (this.stopDistance + 1D));
            int z = MathHelper.floor(owner.posZ + Math.sin(angle) * (this.stopDistance + 1D));
            AxisAlignedBB bounds = this.creature.getEntityBoundingBox().offset(
                    x + 0.5D - this.creature.posX, y - this.creature.posY, z + 0.5D - this.creature.posZ);
            if (!this.creature.world.isAreaLoaded(new BlockPos(x, y, z), MathHelper.ceil(this.creature.width))
                    || !this.creature.world.getWorldBorder().contains(bounds)
                    || !this.isTeleportFriendlyBlock(x, z, y, 0, 0)
                    || !this.creature.world.getCollisionBoxes(this.creature, bounds).isEmpty()
                    || !this.creature.world.checkNoEntityCollision(bounds, this.creature)) continue;
            this.creature.setLocationAndAngles(x + 0.5D, y, z + 0.5D, this.creature.rotationYaw, this.creature.rotationPitch);
            this.creature.getNavigator().clearPath();
            return;
        }
    }

    private boolean canFollow() {
        return !this.creature.getIsSleeping() && !this.creature.isBeingRidden()
                && this.creature.getDeploymentType() != CreatureDeployment.BASE
                && this.creature.getAttackTarget() == null && !this.creature.isStaggered()
                && !this.creature.isBoxSitting() && !this.creature.isEntityOnPlatform(this.creature.getOwner());
    }
}
