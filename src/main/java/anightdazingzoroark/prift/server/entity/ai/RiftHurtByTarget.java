package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RiftHurtByTarget extends EntityAIHurtByTarget {
    @NotNull
    private final RiftCreature creature;

    public RiftHurtByTarget(@NotNull RiftCreature creature) {
        super(creature, false);
        this.creature = creature;
    }

    @Override
    public boolean shouldExecute() {
        if (this.creature.isInvader()) return false;
        if (this.creature.isBaby() || this.creature.isTamed() || this.creature.getIsSleeping() || this.creature.isBeingRidden()) return false;

        EntityLivingBase revengeTarget = this.creature.getRevengeTarget();
        if (revengeTarget == null) return false;
        if (this.creature.shouldFleeFrom(revengeTarget)) return false;
        if (revengeTarget == this.creature.getAttackTarget()) return false;

        //block if related to creature
        if (revengeTarget instanceof RiftCreature revengeCreature && this.creature.isRelatedToEntity(revengeCreature)) {
            return false;
        }

        //getRetaliateWhenAttacked check
        if (this.creature.getPhaseConfiguration().getRetaliateWhenAttacked() == null || !this.creature.getPhaseConfiguration().getRetaliateWhenAttacked().apply(this.creature, revengeTarget)
        ) {
            return false;
        }

        return super.shouldExecute();
    }

    @Override
    public void startExecuting() {
        super.startExecuting();

        //remember target if its a player
        if (this.creature.getPhaseConfiguration().getRememberPlayerAttacker()
                && this.creature.getRevengeTarget() instanceof EntityPlayer player
        ) this.creature.rememberPlayerTarget(player);

        //broadcast revenge target to herdmates
        if (this.creature.getHerd() != null) this.creature.getHerd().retaliate(this.creature, this.creature.getRevengeTarget());
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (this.creature.isBeingRidden()) return false;
        //eeeeeeeee
        if (this.creature.getAttackTarget() == null || this.creature.getAttackTarget() != this.target) return false;
        if (this.creature.shouldFleeFrom(this.target)) return false;

        //herder checks (if herder is not leader it cannot target)
        if (this.creature.isInHerd() && !this.creature.isHerdLeader()) {
            RiftCreature herdLeader = this.creature.getHerdLeader();
            if (herdLeader == null || herdLeader.getAttackTarget() == null || this.creature.getAttackTarget() != herdLeader.getAttackTarget()) {
                return false;
            }
        }
        return super.shouldContinueExecuting();
    }

    @Override
    public void resetTask() {
        if (this.creature.isInHerd() && !this.creature.isHerdLeader()) this.target = null;
        else if (this.creature.getAttackTarget() != this.target) this.target = null;
        else super.resetTask();
    }

    @Override
    protected boolean isSuitableTarget(@Nullable EntityLivingBase target, boolean includeInvincibles) {
        if (target == null) return false;
        if (this.creature.isEntityOnPlatform(target)) return false;
        return EntityAITarget.isSuitableTarget(this.taskOwner, target, includeInvincibles, !this.creature.isInHerd())
                && this.taskOwner.isWithinHomeDistanceFromPosition(new BlockPos(target));
    }
}
