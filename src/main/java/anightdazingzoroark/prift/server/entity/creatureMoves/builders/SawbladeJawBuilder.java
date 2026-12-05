package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.CreatureMoveGraphic;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class SawbladeJawBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final HitboxTagAttackGeometry JAW_ATTACK = new HitboxTagAttackGeometry(
            "jawHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );

    public SawbladeJawBuilder() {
        this.setElement(Element.STEEL)
                .setMoveType(MoveType.PHYSICAL)
                .setMakesContact()
                .setRequireFindTargetToUse()
                .setBasePower(70)
                .setStaminaCost(0.1f)
                .setCooldown(300)
                .setOnMoveBeginEffect((creature, target) -> {
                    JAW_ATTACK.preparePose().accept(creature, target);
                    creature.createMoveGraphic(new CreatureMoveGraphic(
                            "sawblade", "animation.move_graphic.sawblade_jaw",
                            "straightCreatureRaySource", CreatureMoveGraphic.Placement.LOCATOR
                    ), target);
                    RiftLibSoundHelper.playLoopingSound(
                            creature.getAnimationData().getHolder(),
                            RiftSounds.getSound("sawblade_jaw.use_loop"),
                            SoundCategory.NEUTRAL
                    );
                })
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> CreatureMoveUtil.attackWithGeometry(creature, JAW_ATTACK, 4))
                .setOnHitTargetEffect((creature, target, damage) -> PrehistoricRiftAPI.applyBleed(target, 200, 0))
                .setOnMoveEndEffect(creature -> RiftLibSoundHelper.stopLoopingSound(
                        creature.getAnimationData().getHolder(),
                        RiftSounds.getSound("sawblade_jaw.use_loop"),
                        SoundCategory.NEUTRAL
                ))
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("sawblade_jaw", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(JAW_ATTACK));
        }
    }
}
