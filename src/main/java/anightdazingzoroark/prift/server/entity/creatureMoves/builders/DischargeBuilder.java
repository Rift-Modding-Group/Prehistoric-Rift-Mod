package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeLoopingComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterInstantComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRaySphereImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class DischargeBuilder extends CreatureMoveBuilder {
    private static final String DISCHARGE = PrehistoricRiftAPI.MODID + ":discharge";
    private static final String CHARGE = PrehistoricRiftAPI.MODID + ":discharge_charge";
    private static final double RADIUS = 12D;
    private static final double SPEED = 1.5D;

    public DischargeBuilder() {
        this.setBasePower(120)
                .setMoveType(MoveType.SPECIAL)
                .setElement(Element.ELECTRIC)
                .setStaminaCost(0.2f)
                .setCooldown(600)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setOnMoveBeginEffect((creature, target) -> {
                    float scale = creature.getAnimationScale();
                    RiftLibParticleHelper.createParticleByTag(
                            new ParticleBuilder().setIdentifier(CHARGE)
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.08D * scale, 0.08D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                            .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                            .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(1D).setGreen(0.88D).setBlue("variable.particle_random_1 * 0.7").setAlpha(1D))
                                    .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(64D).setMaxParticleCount(24D))
                                    .addEmitterComponent(new EmitterLifetimeLoopingComponent.Builder().setActiveTime(1D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                            .setRadius(0.15D * scale).setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime("math.random(0.1, 0.25)"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0.8D * scale)),
                            "electricSpine", (Entity & IAnimatable<?>) creature.asEntityLivingBase()
                    );
                })
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.electric_release"), SoundCategory.NEUTRAL, 1.5f, 0.7f);
                    creature.createRay(
                            new RiftLibRayBuilder(DISCHARGE)
                                    .setImpactOnly()
                                    .setOnlyOneSegment()
                                    .setImpactShape(RiftLibRaySphereImpactShape::new)
                                    .setMaxMotionDistance(RADIUS)
                                    .setMotionSpeed(SPEED)
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity entity : rayHitResult.hitEntities()) {
                                            if (entity instanceof EntityLivingBase living && living != rayCreator && !source.isRelatedToEntity(living)) {
                                                source.attackEntityAsMob(living);
                                            }
                                        }
                                    }),
                            "bodyCenter"
                    );

                    Vec3d center = creature.getLocatorWorldPos("bodyCenter");
                    RiftLibParticleHelper.createParticle(
                            creature.getEntityWorld(),
                            new ParticleBuilder().setIdentifier(DISCHARGE)
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.35D, 0.35D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                            .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                            .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(1D).setGreen(0.88D).setBlue("variable.particle_random_1 * 0.7").setAlpha(1D))
                                    .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(256D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.1D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                            .setRadius(0.1D).setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(SPEED * 20D))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(RADIUS / (SPEED * 20D))),
                            center.x, center.y, center.z
                    );
                })
                .setOnMoveEndEffect(creature -> {
                    RiftLibParticleHelper.killParticleByTag(
                            (Entity & IAnimatable<?>) creature.asEntityLivingBase(), CHARGE, "electricSpine"
                    );
                    RiftLibRayHelper.killRay(creature.asEntityLivingBase(), DISCHARGE);
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("discharge", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(RADIUS));
        }
    }
}
