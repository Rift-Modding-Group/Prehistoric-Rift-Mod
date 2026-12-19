package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.SoundCategory;

public class TailClubBuilder extends CreatureMoveBuilder {
    public TailClubBuilder() {
        this.setMakesContact()
                .setElement(Element.GUARD)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(60)
                .setStaminaCost(0.04f)
                .setCooldown(100)
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().captureTailAttackLook(target))
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.tail"), SoundCategory.NEUTRAL, 1f, 1f);
                    creature.createOffenseHitboxesByTag("tailHitZone", 4);
                })
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if (target instanceof EntityLivingBase living && creature.getRNG().nextInt(5) == 0) {
                        PrehistoricRiftAPI.applyStun(living, 100);
                    }
                })
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("tail_club", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule("tailHitZone", (creature, target) -> creature.getCreatureLookHelper().captureTailAttackLook(target)));
        }
    }
}
