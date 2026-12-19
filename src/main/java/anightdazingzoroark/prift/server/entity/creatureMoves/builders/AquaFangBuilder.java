package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;

public class AquaFangBuilder extends StandardMeleeBuilder {
    public AquaFangBuilder() {
        this.setBasePower(50)
                .setElement(Element.ELECTRIC)
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().captureHeadAttackLook())
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> creature.createOffenseHitboxesByTag("jawHitZone", 4))
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("aqua_fang", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null)
                    .addDetectionRule(new AnimatedHitboxDetectionRule("jawHitZone", creature -> creature.getCreatureLookHelper().captureHeadAttackLook()));
        }
    }
}
