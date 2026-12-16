package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.entity.RiftMoveExplosion;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class VenomBombBuilder extends CreatureMoveBuilder {
    public VenomBombBuilder() {
        this.setElement(Element.POISON)
                .setMoveType(MoveType.SPECIAL)
                .setBasePower(80)
                .setStaminaCost(0.1f)
                .setCooldown(100)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT)
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature))
                .setOnMoveHitEffect(creature -> {
                    ProjectileBuilder venomBomb = new ProjectileBuilder().setName("venom_bomb")
                            .setProjectileModel(ProjectileBuilder.ProjectileModel.CUBE)
                            .setSpawnPosition(creatureUser -> creatureUser.getLocatorWorldPos("straightCreatureRaySource"))
                            .setStopAfterImpact()
                            .setProjectileTrail(ProjectileTrail.makeBuilderForParticleTrail()
                                    .setIdentifier("prift:venom_bomb")
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0x87A363, false))
                                    .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy()))
                            .registerIntegerValue("fuse", 100)
                            .setUpdateEffect(bomb -> {
                                if (!bomb.isStopped()) return;
                                int remaining = (int) bomb.getProperty("fuse").getValue();
                                if (remaining == 100) bomb.playSound(SoundEvents.BLOCK_SLIME_HIT, SoundCategory.NEUTRAL, 1f, 1f);
                                else if (remaining % 20 == 0 || remaining <= 20 && remaining % 5 == 0) {
                                    bomb.playSound(SoundEvents.BLOCK_SLIME_STEP, SoundCategory.NEUTRAL, 0.8f, 1.5f);
                                }
                                if (remaining > 1) {
                                    bomb.setProperty("fuse", remaining - 1);
                                    return;
                                }
                                RiftMoveExplosion.burst(bomb, 2f, living -> living.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 4)));
                                bomb.setDead();
                            });

                    if (creature.getControllingPassenger() != null) {
                        creature.launchProjectile(venomBomb, 1.5f, 0f);
                        return;
                    }
                    EntityLivingBase target = creature.getAttackTarget();
                    if (target != null && target.isEntityAlive()) {
                        creature.launchProjectile(venomBomb, target, 1.5f, 0f);
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("venom_bomb", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
