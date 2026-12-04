package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.entity.creatureMoves.ScratchLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class ScratchBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final HitboxTagAttackGeometry CLAW_ATTACK = new HitboxTagAttackGeometry(
            "clawHitZone", ScratchLookUtil::captureScratchLook
    );

    public ScratchBuilder() {
        this.setBasePower(50)
                .setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.02f)
                .setOnMoveBeginEffect(CLAW_ATTACK.preparePose())
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(
                            RiftSounds.getSound("generic_move.scratch"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    CreatureMoveUtil.attackWithGeometry(creature, CLAW_ATTACK, 4);
                })
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("scratch", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(CLAW_ATTACK));
        }
    }
}
