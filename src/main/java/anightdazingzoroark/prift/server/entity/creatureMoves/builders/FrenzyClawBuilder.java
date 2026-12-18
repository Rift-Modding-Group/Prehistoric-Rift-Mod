package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.BoundingBoxDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;

public class FrenzyClawBuilder extends CreatureMoveBuilder {
    public FrenzyClawBuilder() {
        this.setElement(Element.GUARD)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(70)
                .setMakesContact()
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setStaminaCost(0.04f)
                .setStaminaDrainPerSecond(0.02f)
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setMaxChargeUp(100)
                        .setCooldownMultiplier(6D)
                        .setReleaseDuringUseEffect((creature, charge, target) -> {
                            // The release loop alternates paws every five ticks.
                            if (charge % 5 != 2) return;
                            creature.createOffenseHitboxesByTag("clawHitZone", 3);
                            creature.playSound(RiftSounds.getSound("generic_move.scratch"), SoundCategory.NEUTRAL, 1f, 1f);
                        })
                );
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("frenzy_claw", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new BoundingBoxDetectionRule("clawHitZone", true));
        }
    }
}
