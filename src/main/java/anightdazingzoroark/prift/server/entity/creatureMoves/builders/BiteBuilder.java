package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;

public class BiteBuilder extends CreatureMoveBuilder {
    private static final HitboxTagAttackGeometry JAW_ATTACK = new HitboxTagAttackGeometry(
            "jawHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );

    public BiteBuilder() {
        this.setBasePower(50)
                .setMakesContact()
                .setMoveType(CreatureMoveBuilder.MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.02f)
                .setOnMoveBeginEffect(JAW_ATTACK.preparePose())
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> CreatureMoveUtil.attackWithGeometry(creature, JAW_ATTACK, 4))
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("bite", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(JAW_ATTACK));
        }
    }
}
