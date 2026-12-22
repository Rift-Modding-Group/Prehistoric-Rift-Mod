package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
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
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.ResourceLocation;

import java.util.List;

public class PoisonPowderBuilder extends CreatureMoveBuilder {
    public PoisonPowderBuilder() {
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
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0x87A363, false)
                                            .setAlpha("1 - variable.particle_age / variable.particle_lifetime")),
                            "tailEffectLocator", (Entity & IAnimatable<?>) user.asEntityLivingBase()
                    );

                    List<EntityLiving> affectedTargets = user.getEntityWorld().getEntitiesWithinAABB(
                            EntityLiving.class, user.getAreaAroundCreature(3D),
                            mob -> mob != null && mob != user && mob.isEntityAlive() && !user.isRelatedToEntity(mob)
                    );
                    for (EntityLiving mob : affectedTargets) {
                        mob.addPotionEffect(new PotionEffect(MobEffects.POISON, 200));
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("poison_powder", MoveCategory.STATUS);
            this.setPriorityPredicate((user, target) -> target != null && target.isEntityAlive())
                    .setDontPathToTarget();
        }
    }
}
