package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.entity.RiftTornado;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class TornadoBuilder extends CreatureMoveBuilder {
    public TornadoBuilder() {
        this.setStaminaCost(0.25f)
                .setBasePower(100)
                .setRequireFindTargetToUse()
                .setElement(Element.WIND)
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature))
                .setOnMoveHitEffect(creature -> {
                    RiftTornado.spawn(creature);

                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            RiftSounds.getSound("generic_move.blow"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );
                })
                .setUseLookBasedFacing()
                .setCooldown(600);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("tornado", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
