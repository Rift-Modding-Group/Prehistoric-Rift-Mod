package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreaturePathNavigate;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.builders.CryodrakonBuilder;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import anightdazingzoroark.prift.server.spawning.RiftInvasion;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RiftAvoidStinkBomb extends EntityAIBase {
    public static final String INVASION_ORIGIN = "InvasionFleeOrigin";
    public static final String INVASION_FLEE_AT = "InvasionFleeAt";
    private static final double FLEE_DISTANCE = 24D;
    private static final double CRYODRAKON_FLEE_DISTANCE = 64D; //teehee
    private static final int PATH_RETRY_INTERVAL = 10;
    @NotNull
    private final EntityLiving entity;
    @NotNull
    private final PathNavigate navigation;
    private Vec3d posToAvoid;
    @Nullable
    private Vec3d escapeDirection;
    private int pathRetryTicks;

    public RiftAvoidStinkBomb(@NotNull EntityLiving entity) {
        this.entity = entity;
        this.navigation = entity.getNavigator();
        this.setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        OtherEntityProperties otherEntityProperties = OtherEntityProperties.get(this.entity);
        if (otherEntityProperties == null || !otherEntityProperties.isStinkBombed()) return false;
        this.posToAvoid = this.entity.getPositionVector();
        if (this.entity instanceof RiftCreature creature && creature.isInvader()) {
            NBTTagCompound origin = creature.getEntityData().getCompoundTag(INVASION_ORIGIN);
            this.posToAvoid = new Vec3d(origin.getDouble("X"), origin.getDouble("Y"), origin.getDouble("Z"));
            creature.interruptMoveUse();
            creature.getSprintHelper().endSprint(false);
        }

        this.clearTargets();
        return true;
    }

    @Override
    public boolean shouldContinueExecuting() {
        OtherEntityProperties otherEntityProperties = OtherEntityProperties.get(this.entity);
        if (otherEntityProperties == null || !otherEntityProperties.isStinkBombed()) return false;

        double fleeDistance = FLEE_DISTANCE;
        if (this.entity instanceof RiftCreature creature && shouldSprintAway(creature)) fleeDistance = CRYODRAKON_FLEE_DISTANCE;
        if (this.entity.getDistanceSq(this.posToAvoid.x, this.posToAvoid.y, this.posToAvoid.z) < fleeDistance * fleeDistance) return true;
        otherEntityProperties.setStinkBombed(false);
        if (this.entity instanceof RiftCreature creature) RiftInvasion.depart(creature);
        return false;
    }

    @Override
    public void startExecuting() {
        if (this.entity instanceof RiftCreature creature && shouldSprintAway(creature)) {
            this.navigation.clearPath();
            this.escapeDirection = Vec3d.fromPitchYaw(0f, creature.rotationYaw).scale(3D);
        }
        else this.followPathAway(this.posToAvoid);
    }

    @Override
    public void resetTask() {
        if (this.entity instanceof RiftCreature creature && shouldSprintAway(creature)) creature.getSprintHelper().endSprint(false);
        this.navigation.clearPath();
        this.escapeDirection = null;
        this.pathRetryTicks = 0;
    }

    @Override
    public void updateTask() {
        this.clearTargets();
        if (this.entity instanceof RiftCreature creature && this.escapeDirection != null) {
            if (this.navigation.noPath() && creature.isFlying() && !creature.isMoveUseBlocked()
                    && !creature.getIsSleeping() && !creature.isStaggered()) {
                // Keep the sprint aim ahead so passing a waypoint cannot turn the creature back.
                Vec3d position = creature.getPositionVector();
                Vec3d forward = position.add(this.escapeDirection);
                for (Vec3d target : List.of(forward.add(0D, 1.5D, 0D), forward, position.add(0D, 3D, 0D))) {
                    if (!RiftCreaturePathNavigate.canFlyDirectly(creature.world, creature.getEntityBoundingBox(), target)) continue;
                    if (!creature.isSprinting()) creature.getSprintHelper().beginSprint(true, false);
                    creature.getCreatureMoveHelper().setChargeTo(target.x, target.y, target.z, 1.75D);
                    return;
                }
            }
            if (creature.isSprinting()) creature.getSprintHelper().endSprint(false);
        }
        if (this.navigation.noPath()) {
            if (this.pathRetryTicks > 0) this.pathRetryTicks--;
            else this.followPathAway(this.posToAvoid);
        }
    }

    private void clearTargets() {
        this.entity.setAttackTarget(null);
        this.entity.setRevengeTarget(null);
    }

    private void followPathAway(@NotNull Vec3d origin) {
        this.pathRetryTicks = PATH_RETRY_INTERVAL;
        if (this.entity instanceof EntityCreature entityCreature
                && !(entityCreature instanceof RiftCreature creature && creature.isInvader() && creature.isFlying())) {
            Vec3d target = RandomPositionGenerator.findRandomTargetBlockAwayFrom(entityCreature, 16, 7, origin);
            if (target == null || target.squareDistanceTo(origin) <= this.entity.getDistanceSq(origin.x, origin.y, origin.z)) return;
            Path path = this.navigation.getPathToXYZ(target.x, target.y, target.z);
            if (path != null) this.navigation.setPath(path, 1D);
            return;
        }

        double awayX = this.entity.posX - origin.x;
        double awayZ = this.entity.posZ - origin.z;
        double horizontalDistance = Math.sqrt(awayX * awayX + awayZ * awayZ);
        if (horizontalDistance < 0.001D) {
            double angle = this.entity.getRNG().nextDouble() * Math.PI * 2D;
            awayX = Math.cos(angle);
            awayZ = Math.sin(angle);
        }
        else {
            awayX /= horizontalDistance;
            awayZ /= horizontalDistance;
        }

        for (int attempt = 0; attempt < 10; attempt++) {
            double lateralOffset = (this.entity.getRNG().nextDouble() - 0.5D) * 8D;
            double targetX = this.entity.posX + awayX * FLEE_DISTANCE - awayZ * lateralOffset;
            double targetY = this.entity.posY + this.entity.getRNG().nextInt(7) - 3;
            double targetZ = this.entity.posZ + awayZ * FLEE_DISTANCE + awayX * lateralOffset;
            Path possiblePath = this.navigation.getPathToXYZ(targetX, targetY, targetZ);
            if (possiblePath != null && this.navigation.setPath(possiblePath, 1D)) return;
        }
    }

    public static boolean shouldSprintAway(@NotNull RiftCreature creature) {
        return creature.isInvader() && creature.getCreatureType() instanceof CryodrakonBuilder
                && creature.getEntityData().hasKey(INVASION_ORIGIN);
    }
}
