package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeDiscComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.motion.RiftLibRayStraightMotionShape;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;

public class AeroblastBuilder extends CreatureMoveBuilder {
    public AeroblastBuilder() {
        this.setElement(Element.WIND)
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setStaminaCost(0.08f)
                .setStaminaDrainPerSecond(0.0125f)
                .setBasePower(60)
                .setMovePowerMultiplier((creature, target) -> {
                    if (creature.getEntityWorld().isRainingAt(creature.getPosition())) return 1.5D;
                    return 1D;
                })
                .setOnMoveBeginEffect((creature, target) -> {
                    creature.getAnimationData().setVariable("aeroblast_charge", 0D);
                    CreatureLookUtil.initializeRayLook(creature, target, "straightCreatureRaySource");
                })
                .setOnMoveEndEffect(creature -> {
                    creature.getAnimationData().setVariable("aeroblast_windup", 0D);
                    RiftLibParticleHelper.killParticle(
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                            "prift:aeroblast_prepare", "straightCreatureRaySource"
                    );
                })
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_THEN_RELEASE)
                        .setMaxChargeUp(100)
                        .setReleaseDuration(100)
                        .setCooldownMultiplier(6D)
                        .setCanRotateWhileCharging()
                        .setWindupStartEffect(creature -> {
                            creature.getAnimationData().setVariable("aeroblast_windup", 1D);
                            RiftLibParticleHelper.createParticle(
                                    new ParticleBuilder().setIdentifier("prift:aeroblast_prepare")
                                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                            .setMaterial(ParticleMaterial.ALPHA)
                                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                    .setSpawnRate(96D).setMaxParticleCount(192D))
                                            .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                                    .setActivationExpression(1D).setExpirationExpression(0D))
                                            .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                                            .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                                    .setRadius(1.5D).setSurfaceOnly(true).setDirection("inwards"))
                                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                                    .setMaxLifetime(0.5D)
                                                    .setExpirationExpression("(query.actor_owner -> query.actor_owner -> aeroblast_windup) == 0"))
                                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(3D))
                                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                            .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy().setSize(0.5D, 0.5D))
                                            .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFFFFF, false)),
                                    "straightCreatureRaySource",
                                    (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                            );
                            RiftLibSoundHelper.playLoopingSound(
                                    creature.getAnimationData().getHolder(),
                                    RiftSounds.getSound("generic_wind.chargeup_loop"),
                                    SoundCategory.NEUTRAL
                            );
                        })
                        .setWindupEffect((creature, charge) -> {
                            creature.getAnimationData().setVariable("aeroblast_charge",
                                    MathUtil.slopeResult(charge, true, 0, 100, 0D, 1D));
                            CreatureLookUtil.updateRayLook(creature, creature.getAttackTarget(), "straightCreatureRaySource");
                        })
                        .setWindupEndEffect((creature, charge) -> {
                            creature.getAnimationData().setVariable("aeroblast_charge",
                                    MathUtil.slopeResult(charge, true, 0, 100, 0D, 1D));
                            CreatureLookUtil.updateRayLook(creature, creature.getAttackTarget(), "straightCreatureRaySource");
                            creature.getAnimationData().setVariable("aeroblast_windup", 0D);
                            RiftLibParticleHelper.killParticle(
                                    (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                                    "prift:aeroblast_prepare", "straightCreatureRaySource"
                            );
                            RiftLibSoundHelper.stopLoopingSound(
                                    creature.getAnimationData().getHolder(),
                                    RiftSounds.getSound("generic_wind.chargeup_loop"),
                                    SoundCategory.NEUTRAL
                            );
                        })
                        .setBasePowerMultiplier((creature, basePower, chargeUp) -> {
                            return MathUtil.slopeResult(chargeUp, true, 0, 100, 1D, 2D);
                        })
                        .setPrereleaseEndEffect(creature -> {
                            //create the particles
                            RiftLibParticleHelper.createParticle(
                                    new ParticleBuilder().setIdentifier("prift:aeroblast_ray")
                                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                            .setMaterial(ParticleMaterial.ALPHA)
                                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                    .setSpawnRate(96D).setMaxParticleCount(192D))
                                            .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                                    .setActivationExpression(1D).setExpirationExpression(0D))
                                            .addEmitterComponent(new EmitterShapeDiscComponent.Builder().setRadius(0.75D).setPlaneNormal(0D, 0D, 1D).setDirection(0D, 0D, -1D))
                                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.8D))
                                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(20D))
                                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                            .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy().setSize(0.5D, 0.5D))
                                            .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFFFFF, false)),
                                    "straightCreatureRaySource",
                                    (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                            );

                            //create the ray
                            creature.createRay(
                                    new RiftLibRayBuilder("prift:aeroblast")
                                            .setMotionOnly()
                                            .setMovementShape(() -> new RiftLibRayStraightMotionShape(0.1D, 0.5D))
                                            .setMotionSpeed(1D)
                                            .setMaxMotionDistance(16D)
                                            .setBlockBreakCheck((rayCreator, pos) -> {
                                                float hardness = rayCreator.world.getBlockState(pos).getBlockHardness(rayCreator.world, pos);
                                                return hardness > 0f && hardness <= 1f;
                                            })
                                            .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                                for (Entity hitEntity : rayHitResult.hitEntities()) {
                                                    if (creature.isRelatedToEntity(hitEntity)) continue;
                                                    if (hitEntity instanceof EntityLivingBase) creature.attackEntityAsMob(hitEntity);
                                                }
                                            }),
                                    "straightCreatureRaySource"
                            );

                            RiftLibSoundHelper.playLoopingSound(
                                    creature.getAnimationData().getHolder(),
                                    RiftSounds.getSound("generic_wind.use_loop"),
                                    SoundCategory.NEUTRAL
                            );
                        })
                        .setReleaseEndEffect(creature -> {
                            RiftLibSoundHelper.stopLoopingSound(
                                    creature.getAnimationData().getHolder(),
                                    RiftSounds.getSound("generic_wind.use_loop"),
                                    SoundCategory.NEUTRAL
                            );
                            RiftLibParticleHelper.killParticle(
                                    (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                                    "prift:aeroblast_ray", "straightCreatureRaySource"
                            );
                            RiftLibRayHelper.killRay(creature.getAnimationData().getHolder(), "prift:aeroblast");
                        })
                )
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.RANGED)
                .setRiddenAimLocator("straightCreatureRaySource", 16D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.POINT);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("aeroblast", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D));
        }
    }
}
