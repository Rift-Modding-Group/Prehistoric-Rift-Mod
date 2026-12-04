package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.molang.math.Constant;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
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
import org.jetbrains.annotations.NotNull;

public class UmbralRayBuilder extends CreatureMoveBuilder {
    public UmbralRayBuilder() {
        this.setStaminaCost(0.08f)
                .setStaminaDrainPerSecond(0.0125f)
                .setBasePower(90)
                .setRequireFindTargetToUse()
                .setMoveType(MoveType.SPECIAL)
                .setElement(Element.DARK)
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.initializeRayLook(creature, target, "straightCreatureRaySource"))
                .setWhileMoveUseEffect((creature, target) -> {
                    if (creature.getControllingPassenger() == null && (target == null || !target.isEntityAlive())) return;
                    CreatureLookUtil.updateRayLook(creature, target, "straightCreatureRaySource");
                })
                .setOnMoveEndEffect(UmbralRayBuilder::stopRay)
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotate()
                        .setCanLookWhileUsing()
                        .setMaxChargeUp(100)
                        .setCooldownMultiplier(6D)
                        .setPrereleaseEndEffect(creature -> {
                            RiftLibParticleHelper.createParticle(
                                    new ParticleBuilder().setIdentifier("prift:umbral_ray_stream")
                                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                            .setMaterial(ParticleMaterial.ALPHA)
                                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                    .setSpawnRate(96D).setMaxParticleCount(220D))
                                            .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                                    .setActivationExpression(1D).setExpirationExpression(0D))
                                            .addEmitterComponent(new EmitterShapePointComponent.Builder().setDirection(
                                                    new Constant(0D), new Constant(0D), new Constant(-1D)))
                                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                                    .setMaxLifetime("math.random(0.95, 1.15)"))
                                            .addParticleComponent(new AppearanceTintingComponent.Builder()
                                                    .setRed(RawMolangValue.compileExpression("variable.particle_random_1 < 0.5 ? 0.0157 : 0.85"))
                                                    .setGreen(0.0157D).setBlue(0.0157D).setAlpha(1D))
                                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(14D))
                                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                            .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                    .setSize(0.5D, 0.5D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                                    .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                                    .setUv(56D, 0D).setUvSize(8D, 8D).setFramesPerSecond(8)
                                                    .setMaxFrame(8).setStretchToLifetime(true).setLoop(false)),
                                    "straightCreatureRaySource",
                                    (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                            );

                            creature.createRay(
                                    new RiftLibRayBuilder("prift:umbral_ray")
                                            .setMotionOnly()
                                            .setCanPhaseThroughSolids()
                                            .setMovementShape(() -> new RiftLibRayStraightMotionShape(0.1D, 0.5D))
                                            .setMotionSpeed(1D)
                                            .setMaxMotionDistance(16D)
                                            .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                                if (rayCreator instanceof ICreature source) {
                                                    for (Entity hitEntity : rayHitResult.hitEntities()) {
                                                        if (source.isRelatedToEntity(hitEntity)) continue;
                                                        if (hitEntity instanceof EntityLivingBase) source.attackEntityAsMob(hitEntity);
                                                    }
                                                }
                                            }),
                                    "straightCreatureRaySource"
                            );

                            RiftLibSoundHelper.playLoopingSound(
                                    creature.getAnimationData().getHolder(),
                                    RiftSounds.getSound("generic_move.energy_release"),
                                    SoundCategory.NEUTRAL
                            );
                        })
                        .setReleaseEndEffect(UmbralRayBuilder::stopRay))
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenAimLocator("straightCreatureRaySource", 16D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT);
    }

    private static void stopRay(@NotNull ICreature creature) {
        RiftLibSoundHelper.stopLoopingSound(
                creature.getAnimationData().getHolder(),
                RiftSounds.getSound("generic_move.energy_release"),
                SoundCategory.NEUTRAL
        );
        RiftLibParticleHelper.killParticle(
                (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                "prift:umbral_ray_stream", "straightCreatureRaySource"
        );
        RiftLibRayHelper.killRay(creature.getAnimationData().getHolder(), "prift:umbral_ray");
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("umbral_ray", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D));
        }
    }
}
