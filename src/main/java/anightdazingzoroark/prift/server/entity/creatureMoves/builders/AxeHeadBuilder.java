package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.CreatureMoveGraphic;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.effect.RiftEffects;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class AxeHeadBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final HitboxTagAttackGeometry HEAD_ATTACK = new HitboxTagAttackGeometry(
            "headHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );

    public AxeHeadBuilder() {
        this.setElement(Element.GUARD)
                .setMoveType(MoveType.PHYSICAL)
                .setMakesContact()
                .setRequireFindTargetToUse()
                .setBasePower(70)
                .setStaminaCost(0.1f)
                .setCooldown(300)
                .setOnMoveBeginEffect((creature, target) -> {
                    HEAD_ATTACK.preparePose().accept(creature, target);
                    creature.createMoveGraphic(new CreatureMoveGraphic("axe", "animation.move_graphic.axe_head"), target);
                })
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.head"), SoundCategory.NEUTRAL, 1f, 1f);
                    CreatureMoveUtil.attackWithGeometry(creature, HEAD_ATTACK, 4);
                })
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if (target instanceof EntityLivingBase living) {
                        living.addPotionEffect(new PotionEffect(RiftEffects.DEFENSE_DOWN, 300, 2));
                    }
                })
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("axe_head", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(HEAD_ATTACK));
        }
    }
}
