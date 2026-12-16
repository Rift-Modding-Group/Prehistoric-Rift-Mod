package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.server.entity.RiftMoveExplosion;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeDiscComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

public class PoisonTrapBuilder extends CreatureMoveBuilder {
    private static final double TRIGGER_RADIUS = 3D;

    public PoisonTrapBuilder() {
        this.setElement(Element.POISON)
                .setMoveType(MoveType.STATUS)
                .setStaminaCost(0.1f)
                .setCooldown(200)
                .setPreventMovement()
                .setCanUse(creature -> creature.getControllingPassenger() != null && creature.isOnGround())
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(SoundEvents.BLOCK_SLIME_PLACE, SoundCategory.NEUTRAL, 1f, 0.8f);
                    creature.launchProjectile(
                            new ProjectileBuilder().setName("poison_trap")
                            .setProjectileModel(ProjectileBuilder.ProjectileModel.NONE)
                            .setSpawnPosition(creatureSource -> creatureSource.getPositionVector().add(0D, 0.05D, 0D))
                            .setStraightFlight()
                            .setStopAfterImpact()
                            .setEntityHitPredicate((projectile, entity) -> false)
                            .setProjectileTrail(new ParticleBuilder().setIdentifier("prift:poison_trap")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.BLEND)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(48D).setMaxParticleCount(48D))
                                    .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder().setActivationExpression(1D))
                                    .addEmitterComponent(new EmitterShapeDiscComponent.Builder()
                                            .setPlaneNormal(0D, 1D, 0D).setRadius(TRIGGER_RADIUS).setDirection(0D, 1D, 0D))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.8D))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0.3D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0x87A363, false))
                                    .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy()))
                            .registerIntegerValue("lifetime", 1200)
                            .setUpdateEffect(trap -> {
                                ICreature source = trap.getCreatureShooter();
                                int remaining = (int) trap.getProperty("lifetime").getValue() - 1;
                                if (source == null || remaining <= 0) {
                                    trap.setDead();
                                    return;
                                }
                                trap.setProperty("lifetime", remaining);
                                Vec3d pos = trap.getPositionVector();
                                AxisAlignedBB area = new AxisAlignedBB(pos, pos).grow(TRIGGER_RADIUS, 0D, TRIGGER_RADIUS).expand(0D, 1D, 0D);
                                if (trap.getEntityWorld().getEntitiesWithinAABB(EntityLivingBase.class, area, target -> {
                                    if (!RiftMoveExplosion.isBurstTarget(source, target)) return false;
                                    double dx = target.posX - pos.x;
                                    double dz = target.posZ - pos.z;
                                    return dx * dx + dz * dz <= TRIGGER_RADIUS * TRIGGER_RADIUS;
                                }).isEmpty()) return;
                                RiftMoveExplosion.burst(trap, 3f, living -> living.addPotionEffect(new PotionEffect(MobEffects.POISON, 600, 2)));
                                trap.setDead();
                            }),
                            0f, 0f
                    );
                });
    }
}
