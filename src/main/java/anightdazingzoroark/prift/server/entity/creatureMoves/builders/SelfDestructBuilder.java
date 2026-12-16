package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.entity.RiftMoveExplosion;
import anightdazingzoroark.prift.server.entity.RiftDamage;

public class SelfDestructBuilder extends CreatureMoveBuilder {
    public SelfDestructBuilder() {
        this.setElement(Element.NEUTRAL)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(180)
                .setPreventMovement()
                .setCooldown(1200)
                .setOnMoveHitEffect(creature -> {
                    if (RiftMoveExplosion.create(creature, creature.getLocatorWorldPos("bodyCenter"), 4f)) {
                        creature.getAnimationData().getHolder().attackEntityFrom(RiftDamage.RIFT_SELF_DESTRUCT, Float.MAX_VALUE);
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("self_destruct", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && !creature.isTamed() && creature.getHealth() <= creature.getMaxHealth() * 0.1f
                            && creature.getRNG().nextInt(100) == 0)
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(0D, 6D))
                    .setDontPathToTarget();
        }
    }
}
