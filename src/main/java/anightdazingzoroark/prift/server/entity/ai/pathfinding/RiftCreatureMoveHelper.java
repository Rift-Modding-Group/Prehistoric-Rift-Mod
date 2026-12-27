package anightdazingzoroark.prift.server.entity.ai.pathfinding;

import anightdazingzoroark.prift.server.entity.creature.CreatureBlockQuery;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.util.MathUtil;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class RiftCreatureMoveHelper extends RiftCreatureMoveHelperBase {
    public static final double STANDARD_JUMP_HEIGHT = 1D;
    public static final double STANDARD_JUMP_CLEARANCE = STANDARD_JUMP_HEIGHT + 0.125D;
    private static final int WATER_LAND_PATH_RETRY_TICKS = 10;

    private int waterLandPathRetryTicks;
    private boolean continuePathMovementThroughControlGap;

    public RiftCreatureMoveHelper(RiftCreature creature) {
        super(creature);
    }

    @Override
    protected void onWait() {
        EntityLivingBase attackTarget = this.creature.getAttackTarget();
        if (this.creature.getCurrentMove().isEmpty() && attackTarget != null && attackTarget.isEntityAlive()
                && this.continuePathMovementThroughControlGap
        ) {
            this.continuePathMovementThroughControlGap = false;
            this.leapHelper.resetDelay();
            return;
        }
        this.leapHelper.resetDelay();
        this.stopWalkingControls();
    }

    @Override
    protected void onMoveTo() {
        this.updateMoveTo(CreatureAction.MOVE_TO);
    }

    @Override
    protected void onStrafe() {
        float creatureSpeed = (float)this.creature.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue();
        float finalSpeed = (float)this.speed * creatureSpeed;

        this.creature.setAIMoveSpeed(finalSpeed);
        this.creature.setMoveForward(this.moveForward);
        this.creature.setMoveStrafing(this.moveStrafe);
        this.continuePathMovementThroughControlGap = false;
        this.creatureAction = CreatureAction.WAIT;
        this.leapHelper.resetDelay();
    }

    @Override
    protected void onJumping() {
        this.continuePathMovementThroughControlGap = false;
        if (this.creature.bodyTouchingLiquid() || this.creature.isFlying()) {
            this.creatureAction = CreatureAction.WAIT;
            this.leapHelper.resetDelay();
        }
        else {
            this.creature.setAIMoveSpeed((float)(this.speed * this.creature.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue()));
            if (this.creature.onGround) this.creatureAction = CreatureAction.WAIT;
        }
    }

    @Override
    protected void onCharge() {
        this.updateMoveTo(CreatureAction.CHARGE);
    }

    @Override
    protected void onLeap() {
        this.continuePathMovementThroughControlGap = false;
        this.stopWalkingControls();
        if (!this.leapHelper.isLeapActive()) this.leapHelper.tryStartLeap();
    }

    /**
     * charging and moving have the same necessary code
     * so we got this here
     * */
    private void updateMoveTo(CreatureAction requestedAction) {
        this.creatureAction = CreatureAction.WAIT;

        if (requestedAction == CreatureAction.MOVE_TO
                && !this.creature.getCreaturePathNavigate().canStayAwakeBetween(this.creature.getPositionVector(),
                new Vec3d(this.posX, this.posY, this.posZ))) {
            this.continuePathMovementThroughControlGap = false;
            this.stopWalkingControls();
            return;
        }

        if (this.creature.isInSwimmableBlock() || this.creature.isFlying()) {
            double x = this.posX - this.creature.posX;
            double y = this.posY - this.creature.posY;
            double z = this.posZ - this.creature.posZ;
            double horizontalDistance = Math.hypot(x, z);
            this.leapHelper.resetDelay();
            this.continuePathMovementThroughControlGap = false;
            if (this.creature.isFlying() && !this.creature.isInSwimmableBlock() && this.creature.isAiLandingRequested()) {
                if (this.creature.onGround || this.creature.collidedVertically && y <= 0D && horizontalDistance < 1.25D) {
                    this.stopWalkingControls();
                    this.creature.setFlying(false);
                    return;
                }
                if (horizontalDistance < 0.75D) y = Math.min(y, -0.35D);
            }
            double distance = Math.sqrt(x * x + y * y + z * z);
            if (distance < 0.1D) {
                this.stopWalkingControls();
                return;
            }
            if (horizontalDistance > 1E-4D) {
                float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90f;
                this.creature.rotationYaw = this.limitAngle(this.creature.rotationYaw, yaw, 90f);
                this.creature.renderYawOffset = this.creature.rotationYaw;
            }
            float speed = (float) (this.speed * this.creature.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue());
            float moveScale = this.creature.isInSwimmableBlock() ? 1f : speed;
            this.creature.setAIMoveSpeed(speed);
            this.creature.setMoveForward((float) (horizontalDistance / distance) * moveScale);
            this.creature.moveVertical = (float) (y / distance) * moveScale;
            this.creature.setMoveStrafing(0f);
            return;
        }
        CreatureNavigationBuilder navigation = this.creature.getNavigationBuilder();
        if (!navigation.getCanWalk() && !navigation.getCanClimb()) {
            this.stopWalkingControls();
            return;
        }
        EntityLivingBase attackTarget = this.creature.getAttackTarget();
        Path currentPath = this.creature.getCreaturePathNavigate().getPath();
        boolean climbingTransition = this.creature.getCreaturePathNavigate().getNodeProcessor().isFollowingClimbPath(currentPath);
        boolean onShip = CreatureBlockQuery.isOnShip(this.creature);
        boolean directlyApproachingAttackTarget = false;
        if (requestedAction == CreatureAction.MOVE_TO && !this.creature.getUseBlockBreak()
                && attackTarget != null && attackTarget.isEntityAlive()
                && this.creature.isWithinDeploymentRange(attackTarget.posX, attackTarget.posY, attackTarget.posZ)
                && this.creature.getCreaturePathNavigate().canStayAwakeBetween(this.creature.getPositionVector(), attackTarget.getPositionVector())
                && !(this.creature.getCreaturePathNavigate().getPath() instanceof AttackApproachPath)
                && !climbingTransition
        ) {
            boolean finalPathApproach = currentPath != null
                    && currentPath.getCurrentPathIndex() >= currentPath.getCurrentPathLength() - 1;
            boolean moveTargetIsAttackTarget = Math.abs(this.posX - attackTarget.posX) < 1E-4D
                    && Math.abs(this.posY - attackTarget.posY) < 1E-4D
                    && Math.abs(this.posZ - attackTarget.posZ) < 1E-4D;
            directlyApproachingAttackTarget = finalPathApproach && !onShip || moveTargetIsAttackTarget;
        }

        double displacementX = this.posX - this.entity.posX;
        double displacementZ = this.posZ - this.entity.posZ;
        double displacementY = this.posY - this.entity.posY;
        if (directlyApproachingAttackTarget) {
            displacementX = attackTarget.posX - this.entity.posX;
            displacementZ = attackTarget.posZ - this.entity.posZ;
        }
        double horizontalDisplacementSq = displacementX * displacementX + displacementZ * displacementZ;
        double totalDisplacementSq = horizontalDisplacementSq + displacementY * displacementY;
        if (requestedAction == CreatureAction.CHARGE) {
            double stoppingDistance = Math.max(0.5D, this.creature.width * 0.5D);
            if (horizontalDisplacementSq <= stoppingDistance * stoppingDistance) {
                this.stopWalkingControls();
                this.leapHelper.resetDelay();
                return;
            }
        }
        boolean inLiquid = this.creature.bodyTouchingLiquid();
        boolean followingWaterPath = this.creature.getCreaturePathNavigate().isFollowingWaterPath();
        if (!inLiquid) this.waterLandPathRetryTicks = 0;
        else if (this.waterLandPathRetryTicks > 0) this.waterLandPathRetryTicks--;

        if (inLiquid && requestedAction == CreatureAction.MOVE_TO && this.creature.getCreaturePathNavigate().noPath()
                && this.waterLandPathRetryTicks <= 0
        ) {
            BlockPos requestedBlock = new BlockPos(this.posX, this.posY, this.posZ);
            if (this.creature.world.getBlockState(requestedBlock).getMaterial() == Material.AIR
                    && this.creature.world.getBlockState(requestedBlock.down()).getMaterial().isSolid()
            ) {
                this.waterLandPathRetryTicks = WATER_LAND_PATH_RETRY_TICKS;
                if (this.creature.getCreaturePathNavigate().tryMoveToPositionUsingWater(requestedBlock, this.speed)) {
                    this.stopWalkingControls();
                    this.leapHelper.resetDelay();
                    return;
                }
            }
        }

        double relevantDisplacementSq = inLiquid || followingWaterPath ? horizontalDisplacementSq : totalDisplacementSq;

        if (relevantDisplacementSq >= 2.5E-7D) {
            if (horizontalDisplacementSq >= 2.5E-7D) {
                float targetYaw = (float)(MathHelper.atan2(displacementZ, displacementX) * 180D / Math.PI) - 90f;
                this.creature.rotationYaw = this.limitAngle(this.creature.rotationYaw, targetYaw, 90f);
                if (requestedAction == CreatureAction.CHARGE) this.creature.renderYawOffset = this.creature.rotationYaw;
                if (directlyApproachingAttackTarget) {
                    this.creature.getLookHelper().setLookPositionWithEntity(attackTarget, 90f, this.creature.getVerticalFaceSpeed());
                }
            }
            this.creature.setMoveStrafing(0f);
            this.creature.setAIMoveSpeed(
                    (float)(this.speed * this.creature.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue())
            );
            this.continuePathMovementThroughControlGap = requestedAction == CreatureAction.MOVE_TO;

            // Valkyrium schedules jumps on the moving route. A terrain-only gap scan
            // would see empty space under the deck and cancel forward movement.
            if (onShip && (currentPath != null && !currentPath.isFinished()
                    || this.creature.getUseBlockBreak() || requestedAction == CreatureAction.CHARGE)) {
                this.leapHelper.resetDelay();
                return;
            }

            double maximumClearance = navigation.getCanLeap() ?
                    navigation.getLeapHeight() : STANDARD_JUMP_CLEARANCE;
            double obstacleClearance = this.leapHelper.getObstacleClearance(this.posX, this.posZ, maximumClearance);
            boolean approachingSafeDownwardTransition = requestedAction == CreatureAction.MOVE_TO
                    && this.creature.getCreaturePathNavigate().isApproachingSafeDownwardPathTransition();
            boolean approachingPlannedBlockBreak = this.creature.getUseBlockBreak()
                    && this.creature.hasBreakableBlocksInFront();
            // A wide creature can safely approach a lip while part of its body
            // remains supported. Check the whole walk before a center-only gap scan.
            Path walkingPath = this.creature.getCreaturePathNavigate().getPath();
            boolean supportedWalkingApproach = requestedAction == CreatureAction.MOVE_TO
                    && !inLiquid && !followingWaterPath && !approachingPlannedBlockBreak
                    && this.creature.onGround && walkingPath != null && !walkingPath.isFinished()
                    && walkingPath.getPathPointFromIndex(walkingPath.getCurrentPathIndex()).nodeType == PathNodeType.WALKABLE
                    && Math.abs(displacementY) < 1E-3D;
            if (supportedWalkingApproach) {
                AxisAlignedBB body = this.creature.getEntityBoundingBox();
                int samples = Math.max(1, (int) Math.ceil(Math.sqrt(horizontalDisplacementSq) / 0.25D));
                for (int sample = 0; sample <= samples; sample++) {
                    AxisAlignedBB nextBody = body.offset(
                            MathUtil.slopeResult(sample, false, 0, samples, 0D, displacementX),
                            0D,
                            MathUtil.slopeResult(sample, false, 0, samples, 0D, displacementZ)
                    );
                    if (this.creature.world.collidesWithAnyBlock(nextBody)
                            || !this.creature.world.collidesWithAnyBlock(nextBody.offset(0D, -0.125D, 0D))) {
                        supportedWalkingApproach = false;
                        break;
                    }
                }
            }
            boolean leapHandled = !approachingPlannedBlockBreak
                    && !climbingTransition
                    && !inLiquid && !followingWaterPath && !approachingSafeDownwardTransition
                    && !supportedWalkingApproach
                    && this.leapHelper.tryHandleLeap(this.posX, this.posY, this.posZ, obstacleClearance, requestedAction);

            if (!leapHandled) {
                this.leapHelper.resetDelay();
                boolean standardJumpTransition = obstacleClearance > this.creature.stepHeight
                        && obstacleClearance <= STANDARD_JUMP_CLEARANCE;
                if (!inLiquid && !followingWaterPath && !climbingTransition
                        && navigation.getCanWalk() && this.creature.onGround && standardJumpTransition) {
                    this.creature.getJumpHelper().setJumping();
                    this.creatureAction = CreatureAction.JUMPING;
                }
            }
        }
        else {
            this.stopWalkingControls();
            this.leapHelper.resetDelay();
        }
    }

    @Override
    protected void stopWalkingControls() {
        this.continuePathMovementThroughControlGap = false;
        super.stopWalkingControls();
    }
}
