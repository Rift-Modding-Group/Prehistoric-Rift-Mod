package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureConfig;
import anightdazingzoroark.prift.server.config.RiftListsConfig;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.math.AxisAlignedBB;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

public class RiftFindTarget extends EntityAITarget {
    private static final int IDLE_SEARCH_INTERVAL = 9;
    private long nextSearchTick;
    @NotNull
    private final RiftCreature creature;
    @Nullable
    protected EntityLivingBase targetEntity;

    public RiftFindTarget(@NotNull RiftCreature creature, boolean checkSight) {
        super(creature, checkSight);
        this.creature = creature;
        this.setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (this.creature.isInvader()) return false;
        if (this.creature.isBaby() || this.creature.getIsSleeping() || this.creature.isBeingRidden()) return false;
        if (this.creature.isTamed() && this.creature.getTameTargeting() != RiftCreatureEnums.TameTargeting.AGGRESSIVE) {
            return false;
        }

        //for herders, only herd leaders can find targets
        if (!this.creature.canLeadHerdBehavior()) return false;

        EntityLivingBase existingTarget = this.creature.getAttackTarget();
        if (this.creature.isInHerd() && existingTarget != null && existingTarget.isEntityAlive()
                && this.matchesAdditionalTargetPredicate(existingTarget)) {
            this.targetEntity = existingTarget;
            return true;
        }

        long now = this.creature.world.getTotalWorldTime();
        if (now < this.nextSearchTick) return false;
        if (!this.creature.getIdleAiRate().allowsTask(now, this.creature.getEntityId(), IDLE_SEARCH_INTERVAL)) return false;
        // Stagger retries without requiring vanilla's AI scheduler to hit an exact tick.
        this.nextSearchTick = now + IDLE_SEARCH_INTERVAL - Math.floorMod(now + this.creature.getEntityId(), IDLE_SEARCH_INTERVAL);
        if (!this.creature.isTamed()) {
            List<String> whitelist = this.creature.getCreatureConfig().targetWhitelist;
            if ((whitelist == null || whitelist.isEmpty()) && this.creature.getRememberedPlayerTargetUUIDs().isEmpty()) return false;
        }

        this.targetEntity = null;
        double targetDistance = this.getTargetDistance();
        double maxDistanceSq = targetDistance * targetDistance;
        double nearestSq = Double.MAX_VALUE;
        for (EntityLivingBase candidate : this.taskOwner.world.getEntitiesWithinAABB(
                EntityLivingBase.class, this.getTargetableArea(targetDistance), EntitySelectors.NOT_SPECTATING)) {
            if (candidate == this.creature || !candidate.isEntityAlive()) continue;
            double distanceSq = this.creature.getDistanceSq(candidate);
            // Match EntityAITarget's 3D range so it won't drop a new target on the next tick.
            if (distanceSq > maxDistanceSq || distanceSq >= nearestSq || !this.isSuitableTarget(candidate, false)) continue;
            nearestSq = distanceSq;
            this.targetEntity = candidate;
        }
        if (this.targetEntity == null) return false;
        this.nextSearchTick = 0L;
        return true;
    }

    @Override
    public boolean shouldContinueExecuting() {
        if (this.creature.isBeingRidden()) return false;
        if (this.creature.isTamed() && this.creature.getTameTargeting() != RiftCreatureEnums.TameTargeting.AGGRESSIVE) {
            return false;
        }
        if (!this.creature.canLeadHerdBehavior()) return false;
        if (this.creature.shouldFleeFrom(this.targetEntity)) return false;

        EntityLivingBase existingTarget = this.creature.getAttackTarget();
        if (this.creature.isInHerd() && existingTarget != null && existingTarget != this.targetEntity) {
            this.targetEntity = existingTarget;
        }
        if (!this.matchesAdditionalTargetPredicate(this.targetEntity)) return false;
        return super.shouldContinueExecuting();
    }

    @Override
    public void startExecuting() {
        this.creature.setAttackTarget(this.targetEntity);
        super.startExecuting();
    }

    @Override
    public void resetTask() {
        if (this.creature.canLeadHerdBehavior() && this.creature.getAttackTarget() == this.targetEntity) {
            super.resetTask();
        }
        else this.target = null;
        this.targetEntity = null;
    }

    protected AxisAlignedBB getTargetableArea(double targetDistance) {
        return this.creature.getEntityBoundingBox().grow(targetDistance, targetDistance / 4D, targetDistance);
    }

    //will use creature config info and relation to user to determine target suitability then return super of this method
    @Override
    protected boolean isSuitableTarget(@Nullable EntityLivingBase target, boolean includeInvincibles) {
        if (target == null) return false;
        if (!this.creature.isTamed() && !(target instanceof EntityPlayer player && this.creature.isRememberedPlayerTarget(player))) {
            RiftCreatureConfig config = this.creature.getCreatureConfig();
            String id = RiftUtil.targetId(target);
            if (id == null || this.matchesTarget(id, config.targetBlacklist) || !this.matchesTarget(id, config.targetWhitelist)) return false;
        }
        return this.matchesAdditionalTargetPredicate(target) && !this.creature.shouldFleeFrom(target)
                && !this.creature.isEntityOnPlatform(target) && !this.creature.isRelatedToEntity(target)
                && super.isSuitableTarget(target, includeInvincibles);
    }

    private boolean matchesAdditionalTargetPredicate(@Nullable EntityLivingBase target) {
        return target != null && this.creature.getPhaseConfiguration().getAdditionalTargetPredicate().apply(this.creature, target);
    }

    private boolean matchesTarget(@NotNull String id, @Nullable List<String> entries) {
        if (entries == null || entries.isEmpty()) return false;
        RiftListsConfig listsConfig = ServerProxy.jsonConfigParser.getListsConfig();
        for (String entry : entries) {
            List<String> group = listsConfig.targetGroups.get(entry);
            if (group == null ? id.equals(entry) : group.contains(id)) return true;
        }
        return false;
    }
}
