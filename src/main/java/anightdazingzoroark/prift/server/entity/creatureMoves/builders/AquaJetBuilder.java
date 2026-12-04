package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeLoopingComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeBoxComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;

import java.util.List;

public class AquaJetBuilder extends CreatureMoveBuilder {
    public AquaJetBuilder() {
        this.setMakesContact()
                .setElement(Element.WATER)
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.08f)
                .setStaminaDrainPerSecond(0.025f)
                .setBasePower(60)
                .setRiddenAimingType(RiddenAimingType.CHARGE)
                .setRiddenPitchBounds(creature -> {
                    boolean startedInWater = creature.isInWater();
                    if (creature.getCurrentMove().equals("aqua_jet") && creature.hasProperty("AquaJetStartedInWater")) {
                        startedInWater = (boolean) creature.getProperty("AquaJetStartedInWater").getValue();
                    }
                    return startedInWater ? new float[]{-30f, 30f} : new float[]{0f, 0f};
                })
                .setOnMoveBeginEffect((creature, target) -> creature.setProperty(
                        "AquaJetStartedInWater", creature.isInWater(), true
                ))
                .setWhileMoveUseEffect((creature, target) -> {
                    if ((boolean) creature.getProperty("AquaJetStartedInWater").getValue() && !creature.isInWater()) {
                        creature.finishMoveUse();
                    }
                })
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotateWhileCharging()
                        .setMaxChargeUp(60)
                        .setPrereleaseEndEffect(creature -> {
                            creature.prepareRush(4D, 60, false, true, null);

                            creature.playSound(
                                    SoundEvents.ENTITY_PLAYER_SPLASH,
                                    SoundCategory.NEUTRAL, 1f, 1.4f
                            );

                            RiftLibSoundHelper.playLoopingSound(
                                    creature.getAnimationData().getHolder(),
                                    RiftSounds.getSound("hydro_pump.use_loop"),
                                    SoundCategory.NEUTRAL
                            );

                            double width = creature.getSize()[0];
                            double height = creature.getSize()[1];
                            float scale = creature.getAnimationData().getScale();
                            for (String particle : List.of("water", "bubbles")) {
                                boolean bubbles = particle.equals("bubbles");
                                RiftLibParticleHelper.createParticle(
                                        new ParticleBuilder().setIdentifier("prift:aqua_jet_" + particle)
                                                .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                                .setMaterial(ParticleMaterial.ADD)
                                                .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                        .setSpawnRate(192D).setMaxParticleCount(192D))
                                                .addEmitterComponent(new EmitterLifetimeLoopingComponent.Builder().setActiveTime(1D))
                                                .addEmitterComponent(new EmitterShapeBoxComponent.Builder()
                                                        .setHalfDimensions(width * 0.65D, height * 0.5D, width * 3D)
                                                        .setSurfaceOnly(true).setDirection(0D, 0D, 1D))
                                                .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                                        .setMaxLifetime("math.random(0.15, 0.3)"))
                                                .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(5D * scale))
                                                .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                                .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                        .setSize(0.15D * scale, 0.15D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                                        .setTextureWidth(128).setTextureHeight(128)
                                                        .setUv(bubbles ? 0D : 24D, bubbles ? 16D : 8D).setUvSize(8D, 8D))
                                                .addParticleComponent(new AppearanceTintingComponent.Builder()
                                                        .setRed(bubbles ? 1D : 0.25D).setGreen(bubbles ? 1D : 0.65D)
                                                        .setBlue(1D).setAlpha(0.9D)),
                                        "bodyCenter", (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                                );
                            }
                        })
                )
                .setOnMoveEndEffect(creature -> {
                    RiftLibSoundHelper.stopLoopingSound(
                            creature.getAnimationData().getHolder(),
                            RiftSounds.getSound("hydro_pump.use_loop"),
                            SoundCategory.NEUTRAL
                    );

                    for (String particle : List.of("water", "bubbles")) {
                        RiftLibParticleHelper.killParticle(
                                (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                                "prift:aqua_jet_" + particle, "bodyCenter"
                        );
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("aqua_jet", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> {
                        return target != null && target.isEntityAlive() && (creature.bodyTouchingLiquid() || creature.isOnGround());
                    })
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
