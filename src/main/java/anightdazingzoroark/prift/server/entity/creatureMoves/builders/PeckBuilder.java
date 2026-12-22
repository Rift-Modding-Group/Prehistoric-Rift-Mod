package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;

public class PeckBuilder extends CreatureMoveBuilder {
    public PeckBuilder() {
        this.setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.02f)
                .setBasePower(40)
                .setUseLookBasedFacing()
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().captureHeadAttackLook())
                .setOnMoveHitEffect(creature -> {
                    creature.createOffenseHitboxesByTag("peckHitZone", 4);
                    creature.playSound(RiftSounds.getSound("generic_move.peck"), SoundCategory.NEUTRAL, 1f, 1f);
                })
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
