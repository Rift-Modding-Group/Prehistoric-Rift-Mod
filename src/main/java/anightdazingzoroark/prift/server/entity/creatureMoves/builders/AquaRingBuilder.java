package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;

public class AquaRingBuilder extends CreatureMoveBuilder {
    public AquaRingBuilder() {
        this.setElement(Element.WATER)
                .setMoveType(MoveType.STATUS)
                .setStaminaCost(0.3f)
                .setCanUse(ICreature::isInWater)
                .setOnMoveHitEffect(creature -> {
                    OtherEntityProperties properties = OtherEntityProperties.get(creature.getAnimationData().getHolder());
                    if (properties != null) properties.setAquaRing(600);
                })
                .setCooldown(900);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("aqua_ring", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> {
                OtherEntityProperties properties = OtherEntityProperties.get(creature.getAnimationData().getHolder());
                return properties != null && !properties.hasAquaRing()
                        && creature.isInWater()
                        && creature.getHealth() <= creature.getMaxHealth() * 0.33f;
            });
        }
    }
}
