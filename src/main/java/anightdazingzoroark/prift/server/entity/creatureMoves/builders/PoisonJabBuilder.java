package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.entity.creatureMoves.ScratchLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class PoisonJabBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final AttackGeometry.HitboxTagAttackGeometry CLAW_ATTACK = new AttackGeometry.HitboxTagAttackGeometry(
            "clawHitZone", ScratchLookUtil::captureScratchLook
    );

    public PoisonJabBuilder() {
        this.setBasePower(20)
                .setElement(Element.POISON)
                .setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.1f)
                .setCooldown(600)
                .setOnMoveBeginEffect(CLAW_ATTACK.preparePose())
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(
                            RiftSounds.getSound("generic_move.scratch"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    CreatureMoveUtil.attackWithGeometry(creature, CLAW_ATTACK, 4);
                })
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if (target instanceof EntityLivingBase living) {
                        living.addPotionEffect(new PotionEffect(MobEffects.POISON, 600, 0));
                    }
                })
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("poison_jab", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(CLAW_ATTACK));
        }
    }
}
