package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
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
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class HypnosisPowderBuilder extends CreatureMoveBuilder {
    public HypnosisPowderBuilder() {
        this.setMoveType(MoveType.STATUS)
                .setElement(Element.POISON)
                .setStaminaCost(0.1f)
                .setCooldown(300)
                .setOnMoveHitEffect(user -> {
                    if (user.getEntityWorld().isRemote) return;
                    user.playSound(RiftSounds.getSound("generic_move.powder_release"), SoundCategory.NEUTRAL, 1f, 1f);
                    float scale = user.getAnimationScale();
                    RiftLibParticleHelper.createParticleByTag(
                            new ParticleBuilder().setIdentifier("prift:hypnosis_powder")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.BLEND)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(140D).setMaxParticleCount(320D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(1.2D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder().setRadius(0.3D * scale).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime("math.random(0.6, 1.2)"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(1.6D * scale))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(0D, -1.8D, 0D))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.09D * scale, 0.09D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setUv(16D, 0D).setUvSize(8D, 8D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFF2820, false)
                                            .setAlpha("1 - variable.particle_age / variable.particle_lifetime")),
                            "tailEffectLocator", (Entity & IAnimatable<?>) user.asEntityLivingBase()
                    );

                    for (EntityLiving mob : nearbyTargets(user)) {
                        PrehistoricRiftAPI.applyHypnosis(user, mob);
                    }
                });
    }

    @NotNull
    private static List<EntityLiving> nearbyTargets(@NotNull ICreature user) {
        AxisAlignedBB bounds = user.getEntityBoundingBox();
        double volume = hitboxVolume(bounds);
        return user.getEntityWorld().getEntitiesWithinAABB(EntityLiving.class, bounds.grow(3D), mob ->
                mob != null && mob != user && mob.isEntityAlive() && mob.isNonBoss()
                        && hitboxVolume(mob.getEntityBoundingBox()) <= volume
                        && !(mob instanceof ICreature creature && "tyrannosaurus".equals(creature.getCreatureName()))
                        && !PrehistoricRiftAPI.entityInTargetGroup(mob, "human")
                        && !user.isRelatedToEntity(mob) && !PrehistoricRiftAPI.isHypnotized(mob));
    }

    private static double hitboxVolume(@NotNull AxisAlignedBB bounds) {
        return (bounds.maxX - bounds.minX) * (bounds.maxY - bounds.minY) * (bounds.maxZ - bounds.minZ);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("hypnosis_powder", MoveCategory.STATUS);
            this.setPriorityPredicate((user, target) -> target != null && target.isEntityAlive()
                            && !PrehistoricRiftAPI.hasHypnotizedMobs(user) && !nearbyTargets(user).isEmpty())
                    .setDontPathToTarget();
        }
    }
}
