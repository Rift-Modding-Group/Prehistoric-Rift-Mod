package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;

public class PeckBuilder extends CreatureMoveBuilder {
    public PeckBuilder() {
        this.setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.02f)
                .setBasePower(40)
                .setUseLookBasedFacing()
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().captureHeadAttackLook())
                .setOnMoveHitEffect(creature -> creature.createOffenseHitboxesByTag("peckHitZone", 4))
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("peck", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule("peckHitZone", creature -> creature.getCreatureLookHelper().captureHeadAttackLook()));
        }
    }
}
