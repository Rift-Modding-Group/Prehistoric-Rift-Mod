package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.molang.math.Constant;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterInstantComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.rayShape.motion.RiftLibRayConeMotionShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;

public class FlameSpitBuilder extends CreatureMoveBuilder {
    public FlameSpitBuilder() {
        this.setStaminaCost(0.15f)
                .setBasePower(40)
                .setRequireFindTargetToUse()
                .setElement(Element.FIRE)
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setOnMoveBeginEffect((creature, target) -> {
                    creature.getCreatureLookHelper().captureHeadAttackLook();
                    creature.getCreatureLookHelper().initializeRayLook(target, "straightCreatureRaySource");
                })
                .setOnMoveHitEffect(creature -> {
                    //particles
                    RiftLibParticleHelper.createParticle(
                            new ParticleBuilder().setIdentifier("prift:flame_spit")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ALPHA)
                                    .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(48D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(1D))
                                    .addEmitterComponent(new EmitterShapePointComponent.Builder().setDirection(
                                            RawMolangValue.compileExpression("math.random(-0.15, 0.15)"),
                                            RawMolangValue.compileExpression("math.random(-0.15, 0.15)"),
                                            new Constant(-1D)))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                            .setMaxLifetime("math.random(0.5, 0.6)"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(14D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.2D, 0.2D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128)
                                            .setUv(0D, 24D).setUvSize(8D, 8D)),
                            "straightCreatureRaySource",
                            (Entity & IAnimatable<?>) creature.asEntityLivingBase()
                    );

                    creature.createRay(
                            new RiftLibRayBuilder("prift:flame_spit")
                                    .setMotionOnly()
                                    .setMovementShape(() -> new RiftLibRayConeMotionShape(0.1D, 0.15D, 0.15D, 3, 12, false, false))
                                    .setMotionSpeed(0.7D)
                                    .setMaxMotionDistance(8D)
                                    .setOnlyOneSegment()
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            if (!(hitEntity instanceof EntityLivingBase) || creature.isRelatedToEntity(hitEntity)) continue;
                                            creature.attackEntityAsMob(hitEntity);
                                            hitEntity.setFire(5);
                                        }
                                    }),
                            "straightCreatureRaySource"
                    );

                    creature.playSound(RiftSounds.getSound("generic_move.fire"), SoundCategory.NEUTRAL, 1f, 1f);
                })
                .setUseLookBasedFacing()
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.RANGED)
                .setRiddenAimLocator("straightCreatureRaySource", 8D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.POINT)
                .setCooldown(300);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("flame_spit", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(8D));
        }
    }
}
