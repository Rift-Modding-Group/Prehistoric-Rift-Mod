package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.BoundingBoxDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.util.SoundCategory;

public class ShellSpinBuilder extends CreatureMoveBuilder {
    public ShellSpinBuilder() {
        this.setElement(Element.GUARD)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(60)
                .setMakesContact()
                .setPreventMovement()
                .setRequireFindTargetToUse()
                .setStaminaCost(0.04f)
                .setStaminaDrainPerSecond(0.02f)
                .setCooldown(100)
                .setOnMoveEndEffect(creature -> RiftLibSoundHelper.stopLoopingSound(
                        creature.getAnimationData().getHolder(), RiftSounds.getSound("ankylosaurus.shell_spin"), SoundCategory.NEUTRAL
                ))
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setMaxChargeUp(100)
                        .setReleaseEndEffect(creature -> {
                            if (creature.getAnimationData().getBoneSnapshotCollection().containsKey("body")) {
                                double yaw = -Math.toDegrees(creature.getAnimationData().getBoneSnapshotCollection()
                                        .get("body").getRight().getRotation().y);
                                creature.getAnimationData().setVariable("shell_spin_finish_yaw", net.minecraft.util.math.MathHelper.wrapDegrees(yaw));
                            }
                        })
                        .setPrereleaseEndEffect(creature -> RiftLibSoundHelper.playLoopingSound(
                                creature.getAnimationData().getHolder(), RiftSounds.getSound("ankylosaurus.shell_spin"), SoundCategory.NEUTRAL
                        ))
                        .setReleaseDuringUseEffect((creature, charge, target) -> {
                            if (charge % 4 == 0) creature.createOffenseHitboxesByTag("shellSpinZone", 4);
                        })
                );
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("shell_spin", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new BoundingBoxDetectionRule("shellSpinZone"))
                    .setDontPathToTarget();
        }
    }
}
