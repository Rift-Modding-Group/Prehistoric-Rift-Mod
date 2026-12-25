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
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeDiscComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.motion.RiftLibRayStraightMotionShape;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

public class IceBeamBuilder extends CreatureMoveBuilder {
    public IceBeamBuilder() {
        this.setStaminaCost(0.08f)
                .setStaminaDrainPerSecond(0.0125f)
                .setBasePower(90)
                .setRequireFindTargetToUse()
                .setMoveType(MoveType.SPECIAL)
                .setElement(Element.ICE)
                .setOnMoveBeginEffect((creature, target) -> creature.getCreatureLookHelper().initializeRayLook(target, "straightCreatureRaySource"))
                .setWhileMoveUseEffect((creature, target) -> {
                    if (creature.getControllingPassenger() == null && (target == null || !target.isEntityAlive())) return;
                    creature.getCreatureLookHelper().updateRayLook(target, "straightCreatureRaySource");
                })
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotate()
                        .setCanLookWhileUsing()
                        .setMaxChargeUp(100)
                        .setCooldownMultiplier(6D)
                        .setPrereleaseEndEffect(creature -> {
                            RiftLibParticleHelper.createParticle(
                                    new ParticleBuilder().setIdentifier("prift:ice_beam_stream")
                                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                            .setMaterial(ParticleMaterial.BLEND)
                                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                    .setSpawnRate(96D).setMaxParticleCount(220D))
                                            .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                                    .setActivationExpression(1D).setExpirationExpression(0D))
                                            .addEmitterComponent(new EmitterShapeDiscComponent.Builder()
                                                    .setRadius(0.32D).setPlaneNormal(0D, 0D, 1D).setDirection(0D, 0D, -1D))
                                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.8D))
                                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(20D))
                                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                            .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                    .setSize(0.18D, 0.18D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                                    .setTextureWidth(128).setTextureHeight(128)
                                                    .setUv(16D, 32D).setUvSize(8D, 8D))
                                            .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xB8EEFF, false)),
                                    "straightCreatureRaySource",
                                    (Entity & IAnimatable<?>) creature.asEntityLivingBase()
                            );

                            creature.createRay(
                                    new RiftLibRayBuilder("prift:ice_beam")
                                            .setMotionOnly()
                                            .setMovementShape(() -> new RiftLibRayStraightMotionShape(0.1D, 1D))
                                            .setMotionSpeed(1D)
                                            .setMaxMotionDistance(16D)
                                            .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                                if (rayCreator instanceof ICreature source) {
                                                    for (Entity hitEntity : rayHitResult.hitEntities()) {
                                                        Entity target = hitEntity;
                                                        if (hitEntity instanceof MultiPartEntityPart part && part.parent instanceof Entity parent) {
                                                            target = parent;
                                                        }
                                                        if (target == rayCreator || source.isRelatedToEntity(target)) continue;
                                                        if (target instanceof EntityLivingBase && source.attackEntityAsMob(hitEntity)
                                                                && source.getRNG().nextInt(10) == 0) {
                                                            PrehistoricRiftAPI.applyFreeze(target, 60);
                                                        }
                                                    }
                                                }
                                                World world = rayCreator.world;
                                                if (!ForgeEventFactory.getMobGriefingEvent(world, rayCreator)) return;
                                                for (BlockPos position : rayHitResult.hitBlockPositions()) {
                                                    if (world.getBlockState(position).getMaterial() == Material.WATER) {
                                                        world.setBlockState(position, Blocks.ICE.getDefaultState(), 3);
                                                    }
                                                }
                                            }),
                                    "straightCreatureRaySource"
                            );

                            RiftLibSoundHelper.playLoopingSound(
                                    creature.asEntityLivingBase(),
                                    RiftSounds.getSound("generic_move.energy_release"),
                                    SoundCategory.NEUTRAL
                            );
                        })
                        .setReleaseEndEffect(creature -> {
                            RiftLibSoundHelper.stopLoopingSound(
                                    creature.asEntityLivingBase(),
                                    RiftSounds.getSound("generic_move.energy_release"),
                                    SoundCategory.NEUTRAL
                            );
                            RiftLibParticleHelper.killParticle(
                                    (Entity & IAnimatable<?>) creature.asEntityLivingBase(),
                                    "prift:ice_beam_stream", "straightCreatureRaySource"
                            );
                            RiftLibRayHelper.killRay(creature.asEntityLivingBase(), "prift:ice_beam");
                        })
                )
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenAimLocator("straightCreatureRaySource", 16D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("ice_beam", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(6D));
        }
    }
}
