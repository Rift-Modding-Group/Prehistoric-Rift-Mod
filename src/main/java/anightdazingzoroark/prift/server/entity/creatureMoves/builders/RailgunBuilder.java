package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class RailgunBuilder extends CreatureMoveBuilder {
    private static final String CHARGE = PrehistoricRiftAPI.MODID + ":railgun_charge";
    private static final String MUZZLE = "straightCreatureRaySource";
    private static final float SPEED = 5f;

    public RailgunBuilder() {
        this.setBasePower(100)
                .setElement(Element.ELECTRIC)
                .setMoveType(MoveType.SPECIAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.2f)
                .setCooldown(400)
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().initializeRayLook(target, MUZZLE))
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_THEN_RELEASE)
                        .setMaxChargeUp(40)
                        .setRequireFullCharge()
                        .setCanRotateWhileCharging()
                        .setWindupStartEffect(creature -> {
                            RiftLibSoundHelper.playLoopingSound(creature.asEntityLivingBase(),
                                    RiftSounds.getSound("generic_move.electric_move_loop"), SoundCategory.NEUTRAL);
                            RiftLibParticleHelper.createParticle(
                                    new ParticleBuilder().setIdentifier(CHARGE)
                                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                            .setMaterial(ParticleMaterial.ADD)
                                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                    .setSpawnRate(100D).setMaxParticleCount(48D))
                                            .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                                    .setActivationExpression(1D).setExpirationExpression(0D))
                                            .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                                            .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                                    .setRadius(0.8D).setSurfaceOnly(true).setDirection("inwards"))
                                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.25D))
                                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(3.2D))
                                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                            .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                    .setSize(0.14D, 0.14D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                                    .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                                    .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                                    .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true))
                                            .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFDF47, false)),
                                    MUZZLE, (Entity & IAnimatable<?>) creature.asEntityLivingBase()
                            );
                        })
                        .setWindupEffect((creature, charge) -> creature.getCreatureLookHelper().updateRayLook(creature.getAttackTarget(), MUZZLE))
                )
                .setOnMoveHitEffect(creature -> {
                    stopCharge(creature);
                    AnimatedLocator muzzle = creature.getAnimatedLocator(MUZZLE);
                    if (muzzle == null) return;
                    ProjectileBuilder projectile = new ProjectileBuilder().setName("railgun")
                            .setSpawnPosition(shooter -> shooter.getCreatureLookHelper().getRayPose(muzzle, Map.of()).origin())
                            .setStraightFlight()
                            .setIgnoreWaterDrag()
                            .setProjectileModel(ProjectileBuilder.ProjectileModel.NONE)
                            .setImpactSoundEvent(RiftSounds.getSound("generic_move.electric_dissipate"))
                            .setProjectileTrail(new ParticleBuilder()
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(160D).setMaxParticleCount(32D))
                                    .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                            .setActivationExpression(1D).setExpirationExpression(0D))
                                    .addEmitterComponent(new EmitterShapePointComponent.Builder())
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.15D))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.35D, 0.35D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                            .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                            .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(1D).setGreen(0.88D).setBlue("variable.particle_random_1 * 0.7")
                                            .setAlpha("1 - variable.particle_age / variable.particle_lifetime")));
                    if (creature.getControllingPassenger() != null) {
                        creature.launchProjectile(projectile, SPEED, 0f);
                    }
                    else {
                        EntityLivingBase target = creature.getAttackTarget();
                        if (target == null || !target.isEntityAlive()) return;
                        creature.launchProjectile(projectile, target, SPEED, 0f);
                    }
                    creature.playSound(RiftSounds.getSound("generic_move.electric_release"), SoundCategory.NEUTRAL, 1.5f, 1.25f);
                })
                .setOnMoveEndEffect(RailgunBuilder::stopCharge)
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenAimLocator(MUZZLE, 48D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT);
    }

    private static void stopCharge(@NotNull ICreature creature) {
        RiftLibSoundHelper.stopLoopingSound(creature.asEntityLivingBase(),
                RiftSounds.getSound("generic_move.electric_move_loop"), SoundCategory.NEUTRAL);
        RiftLibParticleHelper.killParticle((Entity & IAnimatable<?>) creature.asEntityLivingBase(), CHARGE, MUZZLE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("railgun", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D, 48D))
                    .setDontPathToTarget();
        }
    }
}
