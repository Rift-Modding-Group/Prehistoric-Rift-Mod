package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxRange;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxTileEntity;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.RiftCreaturePathNavigate;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3dc;
import valkyrienwarfare.api.RiftedValkyriumAPI;
import valkyrienwarfare.api.TransformType;

import java.util.UUID;

public class RiftFollowBoxShip extends EntityAIBase {
    private static final double TRAVEL_THRESHOLD_SQ = 1D;
    private static final double TURN_THRESHOLD_DEGREES = 5D;
    @NotNull
    private final RiftCreature creature;
    @Nullable
    private MotionSample baseline;
    @Nullable
    private Vec3d directTarget;
    private long followUntil;
    private int recalculatePath;

    public RiftFollowBoxShip(@NotNull RiftCreature creature) {
        this.creature = creature;
        this.setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        CreatureBoxRange range = this.creature.getDeploymentRange();
        BlockPos home = this.creature.getCreatureBoxHome();
        if (range == null || range.ship() == null || home == null || this.creature.isBoxSitting()
                || this.creature.isBeingRidden() || this.creature.getIsSleeping() || this.creature.isStaggered()
                || this.creature.getAttackTarget() != null || RiftedValkyriumAPI.getActiveShipOfEntity(this.creature)
                .filter(ship -> ship.getUuid().equals(range.ship().getShipData().getUuid())).isPresent()) {
            this.baseline = null;
            this.followUntil = 0L;
            return false;
        }

        // Keep the same hull point near the rotation axis even when cargo shifts the center of mass.
        UUID shipId = range.ship().getShipData().getUuid();
        Vec3d pivot;
        if (this.baseline == null || !shipId.equals(this.baseline.shipId())) {
            Vector3dc center = range.ship().getShipData().getCenterOfMass();
            pivot = new Vec3d(center.x(), center.y(), center.z());
        }
        else pivot = this.baseline.pivot();
        Vec3d position = range.toWorld(pivot);
        // Extract yaw from both horizontal axes so pitch and roll alone do not count as steering.
        Vec3d x = range.ship().rotateVector(new Vec3d(1D, 0D, 0D), TransformType.SUBSPACE_TO_GLOBAL);
        Vec3d z = range.ship().rotateVector(new Vec3d(0D, 0D, 1D), TransformType.SUBSPACE_TO_GLOBAL);
        double yaw = Math.toDegrees(Math.atan2(z.x - x.z, x.x + z.z));
        long now = this.creature.world.getTotalWorldTime();
        if (this.baseline == null || !shipId.equals(this.baseline.shipId())) {
            this.baseline = new MotionSample(shipId, pivot, position, yaw);
            this.followUntil = 0L;
        }
        else if (this.baseline.position().squareDistanceTo(position) >= TRAVEL_THRESHOLD_SQ
                || Math.abs(MathHelper.wrapDegrees(yaw - this.baseline.yaw())) >= TURN_THRESHOLD_DEGREES) {
            this.baseline = new MotionSample(shipId, pivot, position, yaw);
            this.followUntil = now + 40L;
        }
        return now < this.followUntil;
    }

    @Override
    public void startExecuting() {
        this.creature.getNavigator().clearPath();
        this.recalculatePath = 0;
    }

    @Override
    public void updateTask() {
        CreatureBoxRange range = this.creature.getDeploymentRange();
        BlockPos home = this.creature.getCreatureBoxHome();
        if (range == null || range.ship() == null || home == null) return;
        CreatureNavigationBuilder navigation = this.creature.getNavigationBuilder();
        boolean flying = navigation.getCanFly();
        if (flying && (!this.creature.isFlying() || this.creature.isAiLandingRequested())) this.creature.setFlying(true);

        if (--this.recalculatePath <= 0) {
            this.recalculatePath = 5;
            this.directTarget = null;
            Vec3d target = null;
            if (flying || navigation.getCanSwim()) {
                Material medium = flying ? Material.AIR : Material.WATER;
                target = range.findWorldPosition(this.creature, home, medium, true);
            }
            if (target == null && !flying && navigation.getCanWalk()) {
                target = CreatureBoxTileEntity.findStandingPosition(this.creature, range, home);
            }
            if (target == null || this.creature.getPositionVector().squareDistanceTo(target) < 1D) {
                this.creature.getNavigator().clearPath();
                return;
            }

            // Valkyrium's deck navigator needs a solid starting surface. Steer through
            // unobstructed water and air directly, and route around terrain when needed.
            boolean direct = false;
            if (flying) {
                direct = RiftCreaturePathNavigate.canFlyDirectly(this.creature.world, this.creature.getEntityBoundingBox(), target);
            }
            else if (this.creature.isInSwimmableBlock()) {
                direct = RiftCreaturePathNavigate.canSwimDirectly(this.creature.world, this.creature.getEntityBoundingBox(),
                        target, navigation.getSwimmingBlockWhitelist());
            }
            if (direct) {
                this.creature.getNavigator().clearPath();
                this.directTarget = target;
            }
            else if (flying) this.creature.getNavigator().tryMoveToXYZ(target.x, target.y, target.z, 1D);
            else this.creature.getCreaturePathNavigate().tryMoveToPositionUsingWater(new BlockPos(target), 1D);
        }
        if (this.directTarget != null) {
            this.creature.getMoveHelper().setMoveTo(this.directTarget.x, this.directTarget.y, this.directTarget.z, 1D);
        }
    }

    @Override
    public void resetTask() {
        this.directTarget = null;
        this.creature.getNavigator().clearPath();
    }

    private record MotionSample(@NotNull UUID shipId, @NotNull Vec3d pivot, @NotNull Vec3d position, double yaw) {}
}
