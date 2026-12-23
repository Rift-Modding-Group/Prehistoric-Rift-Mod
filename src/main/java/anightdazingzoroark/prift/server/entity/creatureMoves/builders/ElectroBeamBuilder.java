package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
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
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionCollisionComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.motion.RiftLibRayStraightMotionShape;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class ElectroBeamBuilder extends CreatureMoveBuilder {
    private static final String BEAM = PrehistoricRiftAPI.MODID + ":electro_beam";
    private static final String STREAM = BEAM + "_stream";
    private static final String MUZZLE = "straightCreatureRaySource";

    public ElectroBeamBuilder() {
        this.setStaminaCost(0.08f)
                .setStaminaDrainPerSecond(0.0125f)
                .setBasePower(90)
                .setRequireFindTargetToUse()
                .setMoveType(MoveType.SPECIAL)
                .setElement(Element.ELECTRIC)
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().initializeRayLook(target, MUZZLE))
                .setWhileMoveUseEffect((creature, target) -> {
                    if (creature.getControllingPassenger() == null && (target == null || !target.isEntityAlive())) return;
                    creature.getCreatureLookHelper().updateRayLook(target, MUZZLE);
                })
                .setOnMoveEndEffect(ElectroBeamBuilder::stopBeam)
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotate()
                        .setCanLookWhileUsing()
                        .setMaxChargeUp(100)
                        .setCooldownMultiplier(6D)
                        .setPrereleaseEndEffect(creature -> {
                            RiftLibParticleHelper.createParticle(
                                    new ParticleBuilder().setIdentifier(STREAM)
                                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                            .setMaterial(ParticleMaterial.BLEND)
                                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                    .setSpawnRate(96D).setMaxParticleCount(220D))
                                            .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                                    .setActivationExpression(1D).setExpirationExpression(0D))
                                            .addEmitterComponent(new EmitterShapePointComponent.Builder().setDirection(0D, 0D, -1D))
                                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                                    .setMaxLifetime(0.8D))
                                            .addParticleComponent(new AppearanceTintingComponent.Builder()
                                                    .setColor(0xFFE000, false))
                                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(20D))
                                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                            .addParticleComponent(new ParticleMotionCollisionComponent.Builder()
                                                    .setEnabled(true).setCollisionRadius(0.05f).setExpireOnContact(true))
                                            .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                    .setSize(0.5D, 0.5D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                                    .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                                    .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                                    .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true)),
                                    MUZZLE,
                                    (Entity & IAnimatable<?>) creature.asEntityLivingBase()
                            );

                            creature.createRay(
                                    new RiftLibRayBuilder(BEAM)
                                            .setMotionOnly()
                                            .setMovementShape(() -> new RiftLibRayStraightMotionShape(0.1D, 0.5D))
                                            .setMotionSpeed(1D)
                                            .setMaxMotionDistance(16D)
                                            .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                                if (rayCreator instanceof ICreature source) {
                                                    for (Entity hitEntity : rayHitResult.hitEntities()) {
                                                        Entity victim = hitEntity instanceof MultiPartEntityPart part ? (Entity) part.parent : hitEntity;
                                                        if (victim instanceof EntityLivingBase && victim != rayCreator && !source.isRelatedToEntity(victim)) {
                                                            source.attackEntityAsMob(hitEntity);
                                                        }
                                                    }
                                                }
                                            }),
                                    MUZZLE
                            );

                            RiftLibSoundHelper.playLoopingSound(
                                    creature.asEntityLivingBase(),
                                    RiftSounds.getSound("generic_move.electric_move_loop"),
                                    SoundCategory.NEUTRAL
                            );
                        })
                        .setReleaseEndEffect(ElectroBeamBuilder::stopBeam)
                )
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenAimLocator(MUZZLE, 16D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT);
    }

    private static void stopBeam(@NotNull ICreature creature) {
        RiftLibSoundHelper.stopLoopingSound(
                creature.asEntityLivingBase(),
                RiftSounds.getSound("generic_move.electric_move_loop"),
                SoundCategory.NEUTRAL
        );
        RiftLibParticleHelper.killParticle(
                (Entity & IAnimatable<?>) creature.asEntityLivingBase(),
                STREAM, MUZZLE
        );
        RiftLibRayHelper.killRay(creature.asEntityLivingBase(), BEAM);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("electro_beam", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D, 16D));
        }
    }
}
