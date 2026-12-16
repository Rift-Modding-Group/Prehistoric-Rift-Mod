package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRay;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.motion.RiftLibRayStraightMotionShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Supplier;

public class SparksBuilder extends CreatureMoveBuilder {
    public SparksBuilder() {
        this.setElement(Element.FIRE)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(40)
                .setStaminaCost(0.04f)
                .setCooldown(200)
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.initializeRayLook(creature, target, "sparksSource"))
                .setWhileMoveUseEffect((creature, target) -> CreatureLookUtil.updateRayLook(creature, target, "sparksSource"))
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.sparks"), SoundCategory.NEUTRAL, 1f, 1f);
                    creature.createRay(
                            createRay(() -> {
                                if (creature.getControllingPassenger() != null) return creature.getRiddenAimPosition();
                                EntityLivingBase target = creature.getAttackTarget();
                                return target == null ? null : target.getEntityBoundingBox().getCenter();
                            }),
                            "sparksSource"
                    );
                    RiftLibParticleHelper.createParticle(
                            new ParticleBuilder().setIdentifier("prift:sparks_club")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(80D).setMaxParticleCount(40D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.3D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder().setRadius(0.15D).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.3D))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(3D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(0D, -9.8D, 0D))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.12D, 0.12D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128)
                                            .setFlipbook(true).setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                            .setFramesPerSecond(20f).setMaxFrame(7D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFF6A00, false)),
                            "tailEffectLocator", (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                    );
                })
                .setOnMoveEndEffect(creature -> {
                    RiftLibRayHelper.killRay(creature.getAnimationData().getHolder(), "prift:sparks");
                    RiftLibParticleHelper.killParticle(
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(), "prift:sparks_club", "clubSparks"
                    );
                })
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenAimLocator("sparksSource", 6D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT);
    }

    /** The endpoint is the crosshair intersection for a rider, or the AI target's position. */
    @NotNull
    public static RiftLibRayBuilder createRay(@NotNull Supplier<Vec3d> aimPosition) {
        return new RiftLibRayBuilder("prift:sparks")
                .setMotionOnly()
                .setOnlyOneSegment()
                .setMovementShape(() -> new RiftLibRayStraightMotionShape(0.15D, 0.4D) {
                    @Override
                    @NotNull
                    public List<SegmentSeed> createSegments(@NotNull RiftLibRay.RayPose pose, @NotNull RiftLibRayBuilder builder) {
                        Vec3d endpoint = aimPosition.get();
                        if (endpoint == null || endpoint.squareDistanceTo(pose.origin()) <= 1E-12D) {
                            return super.createSegments(pose, builder);
                        }
                        return super.createSegments(new RiftLibRay.RayPose(
                                pose.origin(), endpoint.subtract(pose.origin()), new Vec3d(0D, 1D, 0D)
                        ), builder);
                    }
                })
                .setMotionSpeed(1.5D)
                .setMaxMotionDistance(6D)
                .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                    if (!(rayCreator instanceof ICreature source)) return;
                    for (Entity entity : rayHitResult.hitEntities()) {
                        if (entity instanceof EntityLivingBase living && !source.isRelatedToEntity(living)) {
                            source.attackEntityAsMob(living);
                        }
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("sparks", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(0D, 6D));
        }
    }
}
