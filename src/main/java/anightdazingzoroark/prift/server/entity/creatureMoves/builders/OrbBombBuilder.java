package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.entity.RiftMoveExplosion;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.IntegerPropertyValue;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.SoundCategory;

public class OrbBombBuilder extends CreatureMoveBuilder {
    public OrbBombBuilder() {
        this.setStaminaCost(0.1f)
                .setBasePower(50)
                .setRequireFindTargetToUse()
                .setElement(Element.LIGHT)
                .setMoveType(MoveType.SPECIAL)
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature))
                .setOnMoveHitEffect(creature -> {
                    EntityLivingBase target = creature.getAttackTarget();
                    if (creature.getControllingPassenger() == null && (target == null || !target.isEntityAlive())) return;

                    ProjectileBuilder orbBombProjectile = new ProjectileBuilder().setName("orb_bomb")
                            .setScale(2f)
                            .setTranslucencyGlow()
                            .setStraightFlight()
                            .setStopAfterImpact()
                            .setProjectileModel(ProjectileBuilder.ProjectileModel.FLAT)
                            .registerIntegerValue("fuse", 60)
                            .setUpdateEffect(projectile -> {
                                int fuse = (int) projectile.getProperty("fuse").getValue() - 1;
                                projectile.setProperty("fuse", fuse);
                                if (fuse != 0) return;

                                projectile.stop();
                                RiftMoveExplosion.create(projectile, null, projectile.getPositionVector(), 3f, false);
                                projectile.setDead();
                            });

                    creature.playSound(
                            RiftSounds.getSound("generic_move.fire"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );
                    if (creature.getControllingPassenger() != null) {
                        creature.launchProjectile(orbBombProjectile, 0.25f, 0f);
                    }
                    else creature.launchProjectile(orbBombProjectile, target, 0.25f, 0f);
                })
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT)
                .setCooldown(400);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("orb_bomb", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
