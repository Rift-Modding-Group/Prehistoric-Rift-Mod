package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import org.jetbrains.annotations.NotNull;

public class StickyGooBuilder extends CreatureMoveBuilder {
    public StickyGooBuilder() {
        this.setBasePower(20)
                .setElement(Element.POISON)
                .setMoveType(MoveType.SPECIAL)
                .setStaminaCost(0.08f)
                .setCooldown(60)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT)
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature))
                .setOnMoveHitEffect(creature -> {
                    if (creature.getControllingPassenger() != null) {
                        creature.launchProjectile(createProjectile(), 1.5f, 0f);
                        return;
                    }
                    EntityLivingBase target = creature.getAttackTarget();
                    if (target != null && target.isEntityAlive()) {
                        creature.launchProjectile(createProjectile(), target, 1.5f, 0f);
                    }
                });
    }

    @NotNull
    public static ProjectileBuilder createProjectile() {
        return new ProjectileBuilder().setName("poison_spit")
                .setProjectileModel(ProjectileBuilder.ProjectileModel.FLAT)
                .setSpawnPosition(creature -> creature.getLocatorWorldPos("straightCreatureRaySource"))
                .setImpactSoundEvent(SoundEvents.BLOCK_SLIME_HIT)
                .setOnImpactFromCreatureEffect((shooter, projectile, hitEntity, hitPos) -> {
                    if (hitEntity == null || shooter != null && shooter.isRelatedToEntity(hitEntity)) return;
                    hitEntity.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1));
                    hitEntity.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 100, 0));
                    hitEntity.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100, 0));
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("sticky_goo", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
