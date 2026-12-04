package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRaySphereImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class NightDazeBuilder extends CreatureMoveBuilder {
    public NightDazeBuilder() {
        this.setBasePower(80)
                .setMoveType(MoveType.SPECIAL)
                .setElement(Element.DARK)
                .setStaminaCost(0.2f)
                .setCooldown(600)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.energy_release"), SoundCategory.NEUTRAL, 1f, 0.7f);
                    creature.createRay(
                            new RiftLibRayBuilder("prift:night_daze")
                                    .setImpactOnly()
                                    .setCanPhaseThroughSolids()
                                    .setOnlyOneSegment()
                                    .setImpactShape(RiftLibRaySphereImpactShape::new)
                                    .setMaxMotionDistance(16D)
                                    .setMotionSpeed(1.5D)
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            if (!(hitEntity instanceof EntityLivingBase living) || source.isRelatedToEntity(living)) continue;
                                            source.attackEntityAsMob(living);
                                            living.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 600, 0));
                                        }
                                    }),
                            "centerPos"
                    );

                    Vec3d center = creature.getLocatorWorldPos("centerPos");
                    RiftLibParticleHelper.createParticle(
                            creature.getEntityWorld(),
                            new ParticleBuilder().setIdentifier("prift:night_daze_swirl")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ALPHA)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                            .setSpawnRate(640D).setMaxParticleCount(128D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.25D))
                                    .addEmitterComponent(new EmitterShapePointComponent.Builder()
                                            .setDirection(RawMolangValue.compileExpression(
                                                            "variable.daze_angle = math.random(0, 360); "
                                                                    + "variable.daze_height = math.random(-1, 1); "
                                                                    + "variable.daze_horizontal = math.sqrt(1 - variable.daze_height * variable.daze_height); "
                                                                    + "return math.cos(variable.daze_angle) * variable.daze_horizontal;"),
                                                    RawMolangValue.compileExpression("variable.daze_height"),
                                                    RawMolangValue.compileExpression("math.sin(variable.daze_angle) * variable.daze_horizontal")))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                            .setMaxLifetime(0.5D))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(32D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed("variable.particle_random_1 < 0.5 ? 0.0157 : 0.85")
                                            .setGreen(0.0157D).setBlue(0.0157D))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.35D, 0.35D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                            .setUv(56D, 64D).setUvSize(8D, 8D).setUvStepSize(-8D, 0D)
                                            .setFramesPerSecond(8)
                                            .setMaxFrame(8).setStretchToLifetime(true).setLoop(false)),
                            center.x, center.y, center.z
                    );
                })
                .setOnMoveEndEffect(creature -> RiftLibRayHelper.killRay(
                        creature.getAnimationData().getHolder(), "prift:night_daze"
                ));
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("night_daze", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(6D));
        }
    }
}
