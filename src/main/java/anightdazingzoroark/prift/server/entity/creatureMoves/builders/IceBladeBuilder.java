package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry.LocatorAttackGeometry;
import anightdazingzoroark.prift.api.creature.CreatureMoveGraphic;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.SoundCategory;

import java.util.List;

public class IceBladeBuilder extends CreatureMoveBuilder {
    private static final LocatorAttackGeometry BLADES = new LocatorAttackGeometry(
            List.of("leftIceBlade", "rightIceBlade"),
            (creature, target) -> creature.getCreatureLookHelper().captureHeadAttackLook()
    );

    public IceBladeBuilder() {
        this.setElement(Element.ICE)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(50)
                .setStaminaCost(0.02f)
                .setMakesContact()
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setOnMoveBeginEffect((creature, target) -> {
                    BLADES.preparePose().accept(creature, target);
                    String locator = LocatorAttackGeometry.getActiveLocator(BLADES, creature);
                    if (creature.getAnimatedLocator(locator) == null) return;
                    String animation = creature.getCurrentMoveAnimationIndex() == 0 ? "ice_blade_left" : "ice_blade_right";
                    creature.createMoveGraphic(new CreatureMoveGraphic(
                            "ice_blade", "animation.move_graphic." + animation, locator, CreatureMoveGraphic.Placement.LOCATOR
                    ), target);
                    creature.playSound(RiftSounds.getSound("generic_ice.hit"), SoundCategory.NEUTRAL, 0.7f, 1.4f);
                })
                .setOnMoveHitEffect(creature -> {
                    // Both swings cross the same reach zone, but only the selected wing can deal damage.
                    creature.createOffenseHitboxesByTag(LocatorAttackGeometry.getActiveLocator(BLADES, creature), 4);
                    creature.playSound(RiftSounds.getSound("generic_move.slash"), SoundCategory.NEUTRAL, 1f, 0.85f);
                })
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("ice_blade", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule("iceBladeHitZone", BLADES.preparePose()));
        }
    }
}
