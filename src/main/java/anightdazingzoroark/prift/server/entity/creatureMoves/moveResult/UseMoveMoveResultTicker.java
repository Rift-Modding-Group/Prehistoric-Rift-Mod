package anightdazingzoroark.prift.server.entity.creatureMoves.moveResult;

import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import anightdazingzoroark.prift.server.entity.ai.pathfinding.AttackApproachPath;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DetectionRule;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.Path;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

public class UseMoveMoveResultTicker extends AbstractMoveResultTicker {
    @NotNull
    private final String selectedMoveName;
    @NotNull
    private final CreatureMoveBuilder selectedMoveBuilder;
    @NotNull
    private final List<DetectionRule> detectionRules;
    private boolean wasRotatingWhileCharging;
    private boolean hasExecutedMove; //flag to set to true when a move is currently being used by a creature

    //---pathing related stuff---
    private int repathCooldown;
    private int lastTargetId = -1;
    private int failedPathCooldown;
    private double lastTargetX;
    private double lastTargetY;
    private double lastTargetZ;
    private int pathingFrustrationTicks;

    //---frustration related stuff---
    private int attackTargetHitCountAtMoveStart;
    private final boolean selectedMoveUsedDueToFrustration;

    public UseMoveMoveResultTicker(@NotNull RiftCreature creature, @NotNull MoveRuleBuilder moveRuleBuilder) {
        super(creature, moveRuleBuilder);
        this.selectedMoveName = moveRuleBuilder.getMoveName();
        this.detectionRules = moveRuleBuilder.getDetectionRules();
        this.selectedMoveBuilder = Objects.requireNonNull(this.creature.getCreatureMoves().getUsableMoveBuilder(moveRuleBuilder.getMoveName()));
        this.selectedMoveUsedDueToFrustration = this.moveRuleBuilder.getUseWhenFrustrated() && this.creature.atFrustrationThreshold();
    }

    @Override
    public boolean canContinueTicking() {
        EntityLivingBase target = this.creature.getAttackTarget();

        boolean targetAvailability = target != null && target.isEntityAlive();
        boolean moveBuilderTargetCondition = !this.selectedMoveBuilder.getRequireFindTargetToUse() || targetAvailability;

        //move execution depends on if current move hasnt been reset
        if (this.hasExecutedMove) return !this.creature.getCurrentMove().isEmpty();
        else if (!this.selectedMoveBuilder.getCanUse().apply(this.creature)) return false;
        //when move should not path to its target, stop if target is not already in range
        else if (this.moveRuleBuilder.getDontPathToTarget()
                && this.selectedMoveBuilder.getRequireFindTargetToUse()
                && targetAvailability
                && !CreatureMoveHelper.targetMatchesAnyDetectionRule(this.detectionRules, this.creature, target)
        ) {
            return false;
        }
        //if creature hasnt executed move yet, keep it true to keep it running
        //only thing stopping it is if target is gone (if said move requires it)
        else return moveBuilderTargetCondition;
    }

    @Override
    public void onUpdate() {
        EntityLivingBase target = this.creature.getAttackTarget();
        float requiredStamina = MoveResult.USE_MOVE.staminaConsumption(this.selectedMoveBuilder);
        if (!this.hasExecutedMove
                && requiredStamina > 0f && this.creature.getStamina() <= 0f) {
            this.creature.getCreaturePathNavigate().clearPath();
            return;
        }

        //---when move is already being used, stop pathing---
        if (this.hasExecutedMove && !this.creature.getCurrentMove().isEmpty()) {
            CreatureMoveChargeupBuilder charge = this.selectedMoveBuilder.getMoveChargeupBuilder();
            boolean rotatingWhileCharging = this.creature.canRotateWhileCharging();
            if (this.wasRotatingWhileCharging && !rotatingWhileCharging) {
                this.hasLastLookDirection = true;
                this.lastRotationYawHead = this.creature.renderYawOffset;
                this.lastPrevRotationYawHead = this.creature.prevRenderYawOffset;
                this.lastRotationPitch = this.creature.rotationPitch;
                this.lastPrevRotationPitch = this.creature.prevRotationPitch;
            }
            this.wasRotatingWhileCharging = rotatingWhileCharging;
            // Release stale pitch history after target loss while the animation finishes its strike.
            if (target == null || !target.isEntityAlive()) this.hasLastLookDirection = false;
            if (charge != null && charge.getCanLookWhileUsing()) {
                // Live head tracking replaces the heading frozen at move start.
                this.hasLastLookDirection = false;
                if (target != null && target.isEntityAlive()) {
                    this.creature.getLookHelper().setLookPositionWithEntity(target, 30f, this.creature.getVerticalFaceSpeed());
                    if (charge.getCanRotate()
                            && this.creature.getCreatureMoves().currentMoveMatches(this.selectedMoveName, ChargeupPhase.RELEASING)) {
                        double targetX = target.posX - this.creature.posX;
                        double targetZ = target.posZ - this.creature.posZ;
                        if (targetX * targetX + targetZ * targetZ >= 1E-4D) {
                            this.setLookDirection((float) Math.toDegrees(Math.atan2(-targetX, targetZ)));
                        }
                    }
                }
            }
            else if (target != null && target.isEntityAlive() && rotatingWhileCharging) {
                this.creature.getLookHelper().setLookPositionWithEntity(target, 30f, this.creature.getVerticalFaceSpeed());
                this.hasLastLookDirection = true;
                this.lastRotationYawHead = this.creature.getModelYaw();
                this.lastPrevRotationYawHead = this.creature.prevRenderYawOffset;
                this.lastRotationPitch = this.creature.rotationPitch;
                this.lastPrevRotationPitch = this.creature.prevRotationPitch;
            }
            else if (target != null && target.isEntityAlive() && this.moveRuleBuilder.getDontPathToTarget()
                    && (charge == null || !charge.getCanRotateWhileCharging())) {
                this.creature.getLookHelper().setLookPositionWithEntity(target, 30f, this.creature.getVerticalFaceSpeed());
            }
            else if (target != null && target.isEntityAlive()
                    && this.selectedMoveBuilder.getMoveChargeupBuilder() != null
                    && this.selectedMoveBuilder.getMoveChargeupBuilder().getCanRotate()
                    && this.creature.getCreatureMoves().currentMoveMatches(this.selectedMoveName, ChargeupPhase.RELEASING)
            ) {
                double targetX = target.posX - this.creature.posX;
                double targetZ = target.posZ - this.creature.posZ;
                if (targetX * targetX + targetZ * targetZ >= 1E-4D) {
                    float targetYaw = (float)(Math.atan2(targetZ, targetX) * 180f / (float) Math.PI) - 90f;
                    this.setLookDirection(targetYaw);
                }
            }
            else this.preserveLastLookDirection();
            this.pathingFrustrationTicks = 0;
            this.creature.getCreaturePathNavigate().clearPath();
        }
        //---pathing to go to target is all dealt with here, if said move requires target---
        else if (this.selectedMoveBuilder.getRequireFindTargetToUse() && target != null && target.isEntityAlive()) {
            boolean dontPathToTarget = this.moveRuleBuilder.getDontPathToTarget();

            //moves without pathing can look at the target without competing with navigation
            if (dontPathToTarget) {
                this.creature.getLookHelper().setLookPositionWithEntity(target, 30f, this.creature.getVerticalFaceSpeed());
            }
            else {
                this.hasLastLookDirection = true;
                this.lastRotationYawHead = this.creature.rotationYawHead;
                this.lastPrevRotationYawHead = this.creature.prevRotationYawHead;
                this.lastRotationPitch = this.creature.rotationPitch;
                this.lastPrevRotationPitch = this.creature.prevRotationPitch;
            }

            boolean targetWithinRange = CreatureMoveHelper.targetMatchesAnyDetectionRule(this.detectionRules, this.creature, target);
            //execute move when target is in range
            if (targetWithinRange) {
                // Use the same target-facing heading as prediction, without adding saved neck yaw twice.
                if (this.selectedMoveBuilder.getUseLookBasedFacing()) {
                    float moveYaw = this.creature.getCreatureLookHelper().getLookBasedAttackYaw(target);
                    this.setLookDirection(moveYaw);
                }
                else if (!dontPathToTarget) {
                    double targetX = target.posX - this.creature.posX;
                    double targetZ = target.posZ - this.creature.posZ;
                    //only rotate if target direction is usable
                    if (targetX * targetX + targetZ * targetZ >= 1E-4D) {
                        float targetYaw = (float)(Math.atan2(targetZ, targetX) * 180f / (float) Math.PI) - 90f;
                        this.setLookDirection(targetYaw);
                    }
                }

                //execute move
                this.creature.setCurrentMove(this.selectedMoveName);
                if (!this.creature.getCurrentMove().equals(this.selectedMoveName)) {
                    return;
                }
                if (!this.creature.useStamina(this.selectedMoveBuilder.getStaminaCost())) {
                    this.creature.setCurrentMove("");
                    return;
                }

                this.hasExecutedMove = true;
                this.creature.getCreatureMoves().recordAiMoveUse(this.moveRuleBuilder);
                this.attackTargetHitCountAtMoveStart = this.creature.getAttackTargetHitCount();
                if (this.selectedMoveUsedDueToFrustration) this.creature.resetFrustration();
                if (this.selectedMoveBuilder.getOnMoveBeginEffect() != null) {
                    this.selectedMoveBuilder.getOnMoveBeginEffect().accept(this.creature, target);
                }

                //stop pathing
                this.pathingFrustrationTicks = 0;
                this.creature.getCreaturePathNavigate().clearPath();
            }
            //---when move should not path to target, stop moving and wait for another move selection---
            else if (dontPathToTarget) {
                this.repathCooldown = 0;
                this.pathingFrustrationTicks = 0;
                this.creature.getCreaturePathNavigate().clearPath();
            }
            //pathing to ensure target can be found by creature
            else {
                //add frustration when pathing to the target takes too long
                this.pathingFrustrationTicks++;
                if (this.creature.atPathingFrustrationInterval(this.pathingFrustrationTicks)) {
                    this.pathingFrustrationTicks = 0;
                    this.creature.addFrustration(20);
                }

                //tick down repath cooldown
                if (this.repathCooldown > 0) this.repathCooldown--;
                PathNavigate creatureNavigation = this.creature.getCreaturePathNavigate();

                boolean targetChanged = target.getEntityId() != this.lastTargetId;
                boolean targetMoved = targetChanged || target.getDistanceSq(this.lastTargetX, this.lastTargetY, this.lastTargetZ) > 1D;
                if (targetMoved) this.failedPathCooldown = 0;
                else if (this.failedPathCooldown > 0) this.failedPathCooldown--;
                boolean staleAttackApproach = creatureNavigation.getPath() instanceof AttackApproachPath attackPath
                        && !AttackApproachPath.isTargetPositionCurrent(attackPath, target.getPositionVector());
                boolean shouldRepath = targetChanged || staleAttackApproach
                        || this.repathCooldown <= 0 && this.failedPathCooldown <= 0 && (creatureNavigation.noPath() || targetMoved);

                //---when target moved or path ended, try to repath---
                if (shouldRepath) {
                    this.lastTargetId = target.getEntityId();
                    this.lastTargetX = target.posX;
                    this.lastTargetY = target.posY;
                    this.lastTargetZ = target.posZ;
                    this.repathCooldown = 4 + this.creature.getRNG().nextInt(7);
                    Path approachPath = null;
                    if (staleAttackApproach) creatureNavigation.clearPath();
                    // Moving prey needs a chase route, rather than a fixed attack position left behind it.
                    if (!staleAttackApproach && !targetMoved) {
                        for (DetectionRule detection : this.detectionRules) {
                            if (!(detection instanceof AnimatedHitboxDetectionRule animated)) continue;
                            approachPath = AttackApproachPath.findPath(this.creature, target, animated);
                            if (approachPath != null) break;
                        }
                    }
                    if (approachPath != null) {
                        // Ensure setPath retains the attack-position path even if its nodes match the old path.
                        creatureNavigation.clearPath();
                    }
                    if (approachPath == null || !creatureNavigation.setPath(approachPath, 1D)) {
                        // Allow the first normal retry to plan an attack position. Back off only
                        // when that also fails, keeping direct movement and range checks live.
                        if (!creatureNavigation.tryMoveToEntityLiving(target, 1D) && !targetMoved && !staleAttackApproach) {
                            this.failedPathCooldown = this.repathCooldown + 8;
                        }
                    }
                    else this.creature.setUnableToPathToTarget(false);
                }

                //---when navigator has no path, keep directly moving to target---
                if (creatureNavigation.noPath()) {
                    if (creatureNavigation.getPath() instanceof AttackApproachPath) {
                        // Let the look pose settle at the chosen attack position before replanning.
                        this.creature.getCreatureMoveHelper().stopMovement();
                    }
                    else this.creature.getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1D);
                }
            }
        }
        else if (!this.selectedMoveBuilder.getRequireFindTargetToUse()) {
            this.creature.setCurrentMove(this.selectedMoveName);
            if (!this.creature.getCurrentMove().equals(this.selectedMoveName)) return;
            if (!this.creature.useStamina(this.selectedMoveBuilder.getStaminaCost())) {
                this.creature.setCurrentMove("");
                return;
            }
            this.hasExecutedMove = true;
            this.creature.getCreatureMoves().recordAiMoveUse(this.moveRuleBuilder);
            this.creature.getCreaturePathNavigate().clearPath();
            if (this.selectedMoveBuilder.getOnMoveBeginEffect() != null) {
                this.selectedMoveBuilder.getOnMoveBeginEffect().accept(this.creature, target);
            }
        }
    }

    @Override
    public void onEndTicker() {
        if (this.hasExecutedMove && this.selectedMoveBuilder.getRequireFindTargetToUse()
                && this.selectedMoveBuilder.getMoveType() == CreatureMoveBuilder.MoveType.PHYSICAL
        ) {
            boolean moveHitTarget = this.creature.getAttackTargetHitCount() > this.attackTargetHitCountAtMoveStart;
            if (moveHitTarget) this.creature.resetFrustration();
            else this.creature.addFrustration(35);
        }
        this.creature.getCreaturePathNavigate().clearPath();

        //preserve last look direction after target is gone
        EntityLivingBase target = this.creature.getAttackTarget();
        CreatureMoveChargeupBuilder charge = this.selectedMoveBuilder.getMoveChargeupBuilder();
        boolean canLookWhileUsing = charge != null && charge.getCanLookWhileUsing();
        if (!canLookWhileUsing && (target == null || !target.isEntityAlive())) {
            this.preserveLastLookDirection();
        }
    }

    @Override
    public boolean isOverridableWhileUsed() {
        return !this.hasExecutedMove;
    }
}
