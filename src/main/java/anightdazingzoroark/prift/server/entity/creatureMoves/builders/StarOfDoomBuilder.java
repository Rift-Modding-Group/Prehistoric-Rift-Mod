package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterInstantComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpinComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import java.util.List;

public class StarOfDoomBuilder extends CreatureMoveBuilder {
    public StarOfDoomBuilder() {
        this.setStaminaCost(0.3f)
                .setBasePower(150)
                .setRequireFindTargetToUse()
                .setElement(Element.LIGHT)
                .setMoveType(MoveType.SPECIAL)
                .setOnMoveHitEffect(creature -> {
                    Vec3d origin = creature.getPositionVector();
                    double userHeight = creature.getSize()[1];
                    Entity user = creature.getAnimationData().getHolder();
                    creature.playSound(SoundEvents.ENTITY_FIREWORK_LAUNCH, SoundCategory.NEUTRAL, 1f, 1f);
                    creature.launchProjectile(new ProjectileBuilder().setName("star_of_doom")
                            .setSpawnPosition(ICreature::getPositionVector)
                            .setProjectileModel(ProjectileBuilder.ProjectileModel.NONE)
                            .setStraightFlight()
                            .setStopAfterImpact()
                            .setProjectileTrail(new ParticleBuilder()
                                    .setTexture(new ResourceLocation(PrehistoricRiftAPI.MODID, "textures/particles/white_orb.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(1D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(4D))
                                    .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                                    .addEmitterComponent(new EmitterShapePointComponent.Builder())
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(4D))
                                    .addParticleComponent(new ParticleInitialSpinComponent.Builder().setRotationRate(90D))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(
                                                    RawMolangValue.compileExpression("1.75 + 0.25 * math.sin(variable.particle_age * 360)"),
                                                    RawMolangValue.compileExpression("1.75 + 0.25 * math.sin(variable.particle_age * 360)")
                                            )
                                            .setCameraMode(ParticleCameraMode.LOOKAT_XYZ)
                                            .setTextureWidth(16).setTextureHeight(16).setUv(0D, 0D).setUvSize(16D, 16D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xE216FC, false)))
                            .registerIntegerValue("hover_ticks", 60)
                            .setUpdateEffect(projectile -> {
                                if (!(projectile instanceof Entity star)) return;
                                ICreature source = projectile.getCreatureShooter();
                                if (source == null || !source.isEntityAlive()) {
                                    projectile.setDead();
                                    return;
                                }
                                int remaining = (int) projectile.getProperty("hover_ticks").getValue();
                                if (remaining == 60) projectile.stop();
                                double height = MathUtil.slopeResult(60 - remaining, true, 0D, 30D, origin.y, origin.y + userHeight + 12D);
                                star.setPosition(origin.x, height, origin.z);
                                projectile.setProperty("hover_ticks", --remaining);
                                if (remaining > 0) return;

                                List<EntityLivingBase> targets = projectile.getEntityWorld()
                                        .getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(origin, origin).grow(16D), null).stream()
                                        .filter(entity -> entity != user && entity.isEntityAlive() && !source.isRelatedToEntity(entity))
                                        .toList();
                                int targetCount = Math.min(3, targets.size());

                                for (int hit = 0; hit < targetCount; hit++) {
                                    Entity target = targets.get(hit);
                                    source.playSound(SoundEvents.ENTITY_FIREWORK_LAUNCH, SoundCategory.NEUTRAL, 2f, 1f);
                                    projectile.launchProjectile(new ProjectileBuilder().setName("star_of_doom_shot")
                                            .setProjectileModel(ProjectileBuilder.ProjectileModel.NONE)
                                            .setStraightFlight()
                                            .setEntityHitPredicate((shot, entity) -> {
                                                Entity hitEntity = entity instanceof MultiPartEntityPart part ? (Entity) part.parent : entity;
                                                return hitEntity == target && !source.isRelatedToEntity(hitEntity);
                                            })
                                            .setImpactSoundEvent(SoundEvents.ENTITY_GENERIC_EXPLODE)
                                            .setOnImpactFromCreatureEffect((shooter, shot, hitEntity, hitPos) -> {
                                                if (hitEntity == null || !(shot.getEntityWorld() instanceof WorldServer world)) return;
                                                Vec3d impact = hitEntity.getEntityBoundingBox().getCenter();
                                                world.spawnParticle(
                                                        EnumParticleTypes.EXPLOSION_LARGE, impact.x, impact.y, impact.z,
                                                        1, 0D, 0D, 0D, 0D
                                                );
                                            })
                                            .setProjectileTrail(new ParticleBuilder()
                                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                                    .setMaterial(ParticleMaterial.ADD)
                                                    .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                            .setSpawnRate(20D).setMaxParticleCount(16D))
                                                    .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                                            .setActivationExpression(1D)
                                                            .setExpirationExpression("query.actor_owner->variable.projectile_dead"))
                                                    .addEmitterComponent(new EmitterShapePointComponent.Builder())
                                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                                            .setMaxLifetime(0.4D)
                                                            .setExpirationExpression("query.actor_owner->query.actor_owner->variable.projectile_dead"))
                                                    .addParticleComponent(new ParticleInitialSpinComponent.Builder()
                                                            .setInitialRotation("variable.particle_random_1 * 360").setRotationRate(360D))
                                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                            .setSize(
                                                                    RawMolangValue.compileExpression("0.45 + 0.15 * math.sin(variable.particle_age * 1440 + variable.particle_random_2 * 360)"),
                                                                    RawMolangValue.compileExpression("0.45 + 0.15 * math.sin(variable.particle_age * 1440 + variable.particle_random_2 * 360)")
                                                            )
                                                            .setCameraMode(ParticleCameraMode.LOOKAT_XYZ)
                                                            .setTextureWidth(128).setTextureHeight(128).setUv(8D, 32D).setUvSize(8D, 8D))
                                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xE216FC, false)))
                                            .registerIntegerValue("lifetime", 200)
                                            .setUpdateEffect(shot -> {
                                                int lifetime = (int) shot.getProperty("lifetime").getValue() - 1;
                                                shot.setProperty("lifetime", lifetime);
                                                if (lifetime <= 0) shot.setDead();
                                            }), target, 1.25f, 0f);
                                }
                                projectile.setDead();
                            }), 0f, 0f);
                })
                .setCooldown(600);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("star_of_doom", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(16D))
                    .setDontPathToTarget();
        }
    }
}
