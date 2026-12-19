package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import net.minecraft.entity.EntityLivingBase;

public class PlateFlingBuilder extends CreatureMoveBuilder {
    public PlateFlingBuilder() {
        this.setStaminaCost(0.08f)
                .setElement(Element.GUARD)
                .setMoveType(CreatureMoveBuilder.MoveType.PHYSICAL)
                .setBasePower(30)
                .setRequireFindTargetToUse()
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.RANGED)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.POINT)
                .setOnMoveBeginEffect((creature, target) -> creature.setAnimationVariable("plate_fling_shot", 0D))
                .setOnMoveHitEffect(creature -> {
                    ICreature data = creature;
                    data.setAnimationVariable("plate_fling_pitch", Math.clamp(data.getAnimationHeadPitch(1f), -15f, 15f));
                    data.setAnimationVariable("plate_fling_yaw", Math.clamp(data.getAnimationHeadYaw(1f), -15f, 15f));
                    data.setAnimationVariable("plate_fling_shot", 1D);

                    //when ridden, shoot forward
                    ProjectileBuilder projectileBuilder = new ProjectileBuilder().setName("thrown_stegosaurus_plate")
                            .setRotateAlongPitch().setProjectileModel(ProjectileBuilder.ProjectileModel.CUSTOM);
                    if (creature.getControllingPassenger() != null) {
                        creature.launchProjectile(projectileBuilder, 3f, 0f);
                    }
                    //otherwise, hit target
                    else {
                        EntityLivingBase target = creature.getAttackTarget();
                        if (target == null || !target.isEntityAlive()) return;

                        creature.launchProjectile(projectileBuilder, target, 3f, 0f);
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("plate_fling", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .setDontPathToTarget()
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D));
        }
    }
}
