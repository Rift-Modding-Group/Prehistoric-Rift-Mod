package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;

public class TailStabBuilder extends StandardMeleeBuilder {
    public TailStabBuilder() {
        this.setBasePower(50)
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().captureTailAttackLook(target))
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(
                            RiftSounds.getSound("generic_move.tail"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );
                    creature.createOffenseHitboxesByTag("tailHitZone", 4);
                })
                .setUseLookBasedFacing()
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("tail_stab", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule("tailHitZone", (creature, target) -> creature.getCreatureLookHelper().captureTailAttackLook(target)));
        }
    }
}