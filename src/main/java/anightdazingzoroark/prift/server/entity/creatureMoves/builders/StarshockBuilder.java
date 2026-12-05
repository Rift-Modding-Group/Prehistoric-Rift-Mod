package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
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
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpinComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.rayShape.motion.RiftLibRayConeMotionShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;

public class StarshockBuilder extends CreatureMoveBuilder {
    public StarshockBuilder() {
        this.setStaminaCost(0.15f)
                .setBasePower(40)
                .setRequireFindTargetToUse()
                .setElement(Element.LIGHT)
                .setMoveType(MoveType.SPECIAL)
                .setOnMoveBeginEffect((creature, target) -> {
                    CreatureLookUtil.captureHeadAttackLook(creature);
                    CreatureLookUtil.initializeRayLook(creature, target, "straightCreatureRaySource");
                })
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("flash.use"), SoundCategory.NEUTRAL, 1f, 1f);
                    RiftLibParticleHelper.createParticle(
                            new ParticleBuilder().setIdentifier("prift:starshock")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(48D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(1D))
                                    .addEmitterComponent(new EmitterShapePointComponent.Builder().setDirection(
                                            RawMolangValue.compileExpression("math.random(-0.15, 0.15)"),
                                            RawMolangValue.compileExpression("math.random(-0.15, 0.15)"),
                                            new Constant(-1D)))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                            .setMaxLifetime("math.random(0.5, 0.6)"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(14D))
                                    .addParticleComponent(new ParticleInitialSpinComponent.Builder()
                                            .setInitialRotation("variable.particle_random_1 * 360").setRotationRate(360D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(
                                                    RawMolangValue.compileExpression("0.2 + 0.08 * math.sin(variable.particle_age * 1440 + variable.particle_random_2 * 360)"),
                                                    RawMolangValue.compileExpression("0.2 + 0.08 * math.sin(variable.particle_age * 1440 + variable.particle_random_2 * 360)"))
                                            .setCameraMode(ParticleCameraMode.LOOKAT_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setUv(8D, 32D).setUvSize(8D, 8D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xE216FC, false)),
                            "straightCreatureRaySource",
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                    );
                    creature.createRay(
                            new RiftLibRayBuilder("prift:starshock")
                                    .setMotionOnly()
                                    .setMovementShape(() -> new RiftLibRayConeMotionShape(0.1D, 0.15D, 0.15D, 3, 12, false, false))
                                    .setMotionSpeed(0.7D)
                                    .setMaxMotionDistance(8D)
                                    .setOnlyOneSegment()
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            if (!(hitEntity instanceof EntityLivingBase living) || source.isRelatedToEntity(living)) continue;
                                            source.attackEntityAsMob(living);
                                            PrehistoricRiftAPI.applyFlashbang(rayCreator, living);
                                        }
                                    }),
                            "straightCreatureRaySource"
                    );
                })
                .setOnMoveEndEffect(creature -> creature.playSound(RiftSounds.getSound("flash.after_noise"), SoundCategory.NEUTRAL, 1f, 1f))
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenAimLocator("straightCreatureRaySource", 8D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT)
                .setCooldown(300);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("starshock", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(8D));
        }
    }
}
