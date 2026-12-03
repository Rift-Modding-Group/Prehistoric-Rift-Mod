package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeLoopingComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeBoxComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class AquaTailBuilder extends CreatureMoveBuilder {
    public AquaTailBuilder() {
        this.setMakesContact()
                .setElement(Element.WATER)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(30)
                .setMovePowerMultiplier((creature, target) -> creature.bodyTouchingLiquid() ? 1.5D : 1D)
                .setRequireFindTargetToUse()
                .setOnMoveBeginEffect((creature, target) -> {
                    CreatureLookUtil.captureHeadAttackLook(creature);

                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            SoundEvents.ENTITY_PLAYER_SPLASH,
                            SoundCategory.NEUTRAL, 1f, 1.4f
                    );

                    float scale = creature.getAnimationData().getScale();
                    RiftLibParticleHelper.createParticleByTag(
                            new ParticleBuilder().setIdentifier("prift:aqua_tail")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                            .setSpawnRate(192D).setMaxParticleCount(384D))
                                    .addEmitterComponent(new EmitterLifetimeLoopingComponent.Builder().setActiveTime(1D))
                                    .addEmitterComponent(new EmitterShapeBoxComponent.Builder()
                                            .setHalfDimensions(0.3D * scale, 0.25D * scale, 0.45D * scale)
                                            .setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                            .setMaxLifetime("math.random(0.1, 0.2)"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0.25D * scale))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder()
                                            .setLinearAcceleration(0D, -0.5D, 0D))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.12D * scale, 0.12D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setUv(24D, 8D).setUvSize(8D, 8D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(0.25D).setGreen(0.65D).setBlue(1D).setAlpha(0.9D)),
                            "tailEffectLocator", (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                    );
                })
                .setOnMoveHitEffect(creature -> {
                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            SoundEvents.ENTITY_GENERIC_SPLASH,
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    RiftLibParticleHelper.killParticleByTag(
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(), "prift:aqua_tail", "tailEffectLocator"
                    );
                })
                .setUseLookBasedFacing()
                .setStaminaCost(0.15f)
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("aqua_tail", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule("tail", CreatureLookUtil::captureHeadAttackLook));
        }
    }
}
