package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.api.creature.RiftCreatureEnums.BaseDeploymentBehavior;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums.CreatureDeployment;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxRange;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RiftFollowBoxOwner extends EntityAIBase {
    @NotNull
    private final RiftCreature creature;
    @Nullable
    private EntityLivingBase owner;
    private final double startDistanceSq;
    private final double stopDistanceSq;
    private int recalculatePath;

    public RiftFollowBoxOwner(@NotNull RiftCreature creature, @NotNull CreatureDomesticationBuilder domestication) {
        this.creature = creature;
        double start = domestication.getOwnerFollowStartDistance();
        double stop = domestication.getOwnerFollowDistance();
        this.startDistanceSq = start * start;
        this.stopDistanceSq = stop * stop;
        this.setMutexBits(3);
    }

    private boolean canFollow() {
        this.owner = this.creature.getOwner();
        CreatureBoxRange range = this.creature.getDeploymentRange();
        return this.creature.getDeploymentType() == CreatureDeployment.BASE
                && this.creature.getBaseDeploymentBehavior() == BaseDeploymentBehavior.FOLLOW
                && !this.creature.getIsSleeping() && !this.creature.isStaggered() && !this.creature.isBeingRidden()
                && this.creature.getAttackTarget() == null && this.owner != null && this.owner.isEntityAlive()
                && this.owner.world == this.creature.world && range != null
                && (!(this.owner instanceof EntityPlayer player) || !player.isSpectator());
    }

    @Override
    public boolean shouldExecute() {
        return this.canFollow() && this.creature.getDistanceSq(this.owner) >= this.startDistanceSq;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.canFollow() && this.creature.getDistanceSq(this.owner) > this.stopDistanceSq;
    }

    @Override
    public void startExecuting() {
        this.recalculatePath = 0;
    }

    @Override
    public void resetTask() {
        this.owner = null;
        this.creature.getNavigator().clearPath();
    }

    @Override
    public void updateTask() {
        if (this.owner == null) return;
        this.creature.getLookHelper().setLookPositionWithEntity(this.owner, 10f, this.creature.getVerticalFaceSpeed());
        if (--this.recalculatePath <= 0) {
            this.recalculatePath = 10;
            CreatureBoxRange range = this.creature.getDeploymentRange();
            if (range != null && !this.creature.isWithinDeploymentRange(this.owner.posX, this.owner.posY, this.owner.posZ)) {
                AxisAlignedBB bounds = range.bounds();
                Vec3d ownerPosition = range.toLocal(this.owner.getPositionVector());
                double margin = this.creature.width * 0.5D + 1.5D;
                Vec3d local = new Vec3d(
                        Math.clamp(ownerPosition.x, Math.ceil(bounds.minX + margin), Math.floor(bounds.maxX - margin - 0.5D)),
                        Math.clamp(ownerPosition.y, Math.ceil(bounds.minY), Math.floor(bounds.maxY - this.creature.height)),
                        Math.clamp(ownerPosition.z, Math.ceil(bounds.minZ + margin), Math.floor(bounds.maxZ - margin - 0.5D))
                );
                BlockPos destination = new BlockPos(range.toWorld(local));
                if (this.creature.isFlying()) {
                    this.creature.getNavigator().tryMoveToXYZ(
                            destination.getX() + 0.5D, destination.getY(), destination.getZ() + 0.5D, 1D
                    );
                }
                else this.creature.getCreaturePathNavigate().tryMoveToPositionUsingWater(destination, 1D);
            }
            else this.creature.getNavigator().tryMoveToEntityLiving(this.owner, 1D);
        }
    }
}
