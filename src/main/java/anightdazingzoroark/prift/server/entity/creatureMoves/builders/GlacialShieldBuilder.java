package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;

public class GlacialShieldBuilder extends CreatureMoveBuilder {
    public GlacialShieldBuilder() {
        this.setElement(Element.ICE)
                .setMoveType(MoveType.STATUS)
                .setStaminaCost(0.2f)
                .setCooldown(600)
                .setCanUse(creature -> {
                    OtherEntityProperties properties = OtherEntityProperties.get(creature.getAnimationData().getHolder());
                    return properties != null && !properties.hasGlacialShield()
                            && !creature.getAnimationData().getHolder().isBurning();
                })
                .setOnMoveHitEffect(creature -> {
                    OtherEntityProperties properties = OtherEntityProperties.get(creature.getAnimationData().getHolder());
                    if (properties != null) properties.setGlacialShield(300);
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("glacial_shield", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && creature.getHealth() <= creature.getMaxHealth() * 0.5f)
                    .setDontPathToTarget();
        }
    }
}
