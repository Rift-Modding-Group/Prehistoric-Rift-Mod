package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class MudballBuilder extends CreatureMoveBuilder {
    public MudballBuilder() {
        this.setBasePower(40)
                .setElement(Element.EARTH)
                .setMoveType(MoveType.PHYSICAL)
                .setStaminaCost(0.08f)
                .setCooldown(100)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT)
                .setOnMoveHitEffect(creature -> {
                    ProjectileBuilder projectile = new ProjectileBuilder().setName("mudball")
                            .setProjectileModel(ProjectileBuilder.ProjectileModel.FLAT)
                            .setImpactSoundEvent(SoundEvents.BLOCK_SLIME_HIT)
                            .setOnImpactFromCreatureEffect((shooter, mudball, hitEntity, hitPos) -> {
                                if (hitEntity == null || shooter != null && shooter.isRelatedToEntity(hitEntity)) return;
                                if (hitEntity.getRNG().nextInt(3) == 0) {
                                    hitEntity.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 200));
                                }
                            });
                    EntityLivingBase target = creature.getAttackTarget();
                    if (creature.getControllingPassenger() == null && (target == null || !target.isEntityAlive())) return;
                    creature.playSound(RiftSounds.getSound("generic_move.projectile"), SoundCategory.NEUTRAL, 1f, 1f);

                    if (creature.getControllingPassenger() != null) creature.launchProjectile(projectile, 1.5f, 0f);
                    else creature.launchProjectile(projectile, target, 1.5f, 0f);
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("mudball", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
