package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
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
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class ElectroSpitBuilder extends CreatureMoveBuilder {
    private static final String SPIT = PrehistoricRiftAPI.MODID + ":electro_spit";
    private static final String MUZZLE = "straightCreatureRaySource";
    private static final double RANGE = 8D;

    public ElectroSpitBuilder() {
        this.setStaminaCost(0.15f)
                .setBasePower(40)
                .setRequireFindTargetToUse()
                .setElement(Element.ELECTRIC)
                .setMoveType(MoveType.SPECIAL)
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().initializeRayLook(target, MUZZLE))
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.electric_release"), SoundCategory.NEUTRAL, 1f, 1f);
                    RiftLibParticleHelper.createParticle(
                            new ParticleBuilder().setIdentifier(SPIT)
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
                                            .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                            .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                            .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFDF47, false)),
                            MUZZLE,
                            (Entity & IAnimatable<?>) creature.asEntityLivingBase()
                    );
                    creature.createRay(
                            new RiftLibRayBuilder(SPIT)
                                    .setMotionOnly()
                                    .setMovementShape(() -> new RiftLibRayConeMotionShape(0.1D, 0.15D, 0.15D, 3, 12, false, false))
                                    .setMotionSpeed(0.7D)
                                    .setMaxMotionDistance(RANGE)
                                    .setOnlyOneSegment()
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            Entity victim = hitEntity instanceof MultiPartEntityPart part ? (Entity) part.parent : hitEntity;
                                            if (!(victim instanceof EntityLivingBase living) || victim == rayCreator || source.isRelatedToEntity(living)) continue;
                                            source.attackEntityAsMob(hitEntity);
                                            PrehistoricRiftAPI.applyParalysis(living, 300);
                                        }
                                    }),
                            MUZZLE
                    );
                })
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenAimLocator(MUZZLE, RANGE)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT)
                .setCooldown(300);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("electro_spit", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> {
                if (target == null || !target.isEntityAlive()) return false;
                AnimatedLocator locator = creature.getAnimatedLocator(MUZZLE);
                if (locator == null) return false;

                // The creature turns toward its target before firing. Measure reach from its snout.
                Vec3d mouth = locator.getModelSpacePosition().scale(creature.getAnimationScale() / 16D);
                Vec3d offset = target.getEntityBoundingBox().getCenter().subtract(creature.getPositionVector());
                double forward = Math.hypot(offset.x, offset.z) - Math.hypot(mouth.x, mouth.z);
                return forward >= 0D && Math.hypot(forward, offset.y - mouth.y) <= RANGE;
            });
        }
    }
}
