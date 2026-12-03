package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry;
import anightdazingzoroark.prift.api.creature.CreatureMoveGraphic;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import net.minecraft.client.resources.I18n;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.server.entity.creatureMoves.ScratchLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

public class BackstabBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final AttackGeometry.HitboxTagAttackGeometry CLAW_ATTACK = new AttackGeometry.HitboxTagAttackGeometry(
            "clawHitZone", ScratchLookUtil::captureScratchLook
    );

    @NotNull
    private static final AttackGeometry.HitboxTagAttackGeometry JAW_ATTACK = new AttackGeometry.HitboxTagAttackGeometry(
            "jawHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );

    public BackstabBuilder() {
        this.setElement(Element.DARK)
                .setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.2f)
                .setBasePower(120)
                .setCooldown(900)
                .setCanUse(creature -> !creature.isInAnyEntityLineOfSight(), I18n.format("move.creature.backstab.cannot_use"))
                .setOnMoveBeginEffect((creature, target) -> {
                    AttackGeometry.HitboxTagAttackGeometry geometry = creature.hasAttackGeometry(CLAW_ATTACK) ? CLAW_ATTACK : JAW_ATTACK;
                    geometry.preparePose().accept(creature, target);
                    creature.createMoveGraphic(new CreatureMoveGraphic("knife", "animation.move_graphic.backstab"), target);
                    RiftLibSoundHelper.playLoopingSound(
                            creature.getAnimationData().getHolder(),
                            RiftSounds.getSound("generic_move.weakness_exploiter_1"),
                            SoundCategory.NEUTRAL
                    );
                })
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    RiftLibSoundHelper.stopLoopingSound(
                            creature.getAnimationData().getHolder(),
                            RiftSounds.getSound("generic_move.weakness_exploiter_1"),
                            SoundCategory.NEUTRAL
                    );

                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            RiftSounds.getSound("generic_move.weakness_exploiter_2"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    AttackGeometry.HitboxTagAttackGeometry geometry = creature.hasAttackGeometry(CLAW_ATTACK) ? CLAW_ATTACK : JAW_ATTACK;
                    creature.createOffenseHitboxesByTag(geometry.hitboxTag(), 4);
                })
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("backstab", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(CLAW_ATTACK.hitboxTag(), CLAW_ATTACK.preparePose()))
                    .addDetectionRule(new AnimatedHitboxDetectionRule(JAW_ATTACK.hitboxTag(), JAW_ATTACK.preparePose()));
        }
    }
}
