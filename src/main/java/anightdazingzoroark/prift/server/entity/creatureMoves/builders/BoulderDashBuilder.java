package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.CreatureMoveGraphic;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class BoulderDashBuilder extends CreatureMoveBuilder {
    public BoulderDashBuilder() {
        this.setMakesContact()
                .setElement(Element.EARTH)
                .setElement(PrehistoricRiftAPI::getTerrainElement)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(80)
                .setStaminaCost(0.2f)
                .setStaminaDrainPerSecond(0.0125f)
                .setRequireFindTargetToUse()
                .setCanUse(creature -> creature.isOnGround() && !creature.bodyTouchingLiquid())
                .setRiddenAimingType(RiddenAimingType.CHARGE)
                .setRiddenPitchBounds(0f, 0f)
                .setOnMoveEndEffect(creature -> RiftLibSoundHelper.stopLoopingSound(
                        creature.asEntityLivingBase(), RiftSounds.getSound("boulder_dash.loop"), SoundCategory.NEUTRAL
                ))
                .setOnHitTargetEffect((creature, target, damage) -> {
                    PrehistoricRiftAPI.applyTerrainRockHitEffect(PrehistoricRiftAPI.getTerrainElement(creature), creature, target);
                })
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotateWhileCharging()
                        .setMaxChargeUp(60)
                        .setCooldownMultiplier(10D)
                        .setPrereleaseEndEffect(creature -> {
                            creature.prepareRush(2D, 100, true, false, null);
                            RiftLibSoundHelper.playLoopingSound(
                                    creature.asEntityLivingBase(), RiftSounds.getSound("boulder_dash.loop"), SoundCategory.NEUTRAL
                            );
                            Element terrain = PrehistoricRiftAPI.getTerrainElement(creature);
                            creature.setProperty("BoulderDashTerrain", terrain.ordinal());
                            creature.createMoveGraphic(createGraphic(terrain), null);
                        })
                        .setReleaseEndEffect(creature -> RiftLibSoundHelper.stopLoopingSound(
                                creature.asEntityLivingBase(), RiftSounds.getSound("boulder_dash.loop"), SoundCategory.NEUTRAL
                        ))
                        .setReleaseDuringUseEffect((creature, charge, target) -> {
                            if (creature.bodyTouchingLiquid()) {
                                creature.finishMoveUse();
                                return;
                            }
                            Element terrain = PrehistoricRiftAPI.getTerrainElement(creature);
                            if (creature.hasProperty("BoulderDashTerrain")
                                    && terrain.ordinal() == (int) creature.getProperty("BoulderDashTerrain").getValue()
                            ) {
                                return;
                            }
                            creature.setProperty("BoulderDashTerrain", terrain.ordinal());
                            creature.createMoveGraphic(createGraphic(terrain), null);
                        })
                );
    }

    @NotNull
    public static CreatureMoveGraphic createGraphic(@NotNull Element element) {
        String textureName = switch (element) {
            case ICE -> "rock_throw_ice";
            case FIRE -> "rock_throw_fire";
            default -> "rock_throw";
        };
        return new CreatureMoveGraphic(
                "boulder", "animation.move_graphic.boulder_dash", "boulderDash", CreatureMoveGraphic.Placement.USER,
                "entities/projectiles/" + textureName + ".png"
        );
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("boulder_dash", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && creature.isOnGround() && !creature.bodyTouchingLiquid()
                            && creature.hasStraightWalkingPathTo(target))
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(12D))
                    .setDontPathToTarget();
        }
    }
}
