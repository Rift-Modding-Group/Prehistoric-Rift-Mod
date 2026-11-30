package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityLiving;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class BlowBuilder extends CreatureMoveBuilder {
    public BlowBuilder() {
        this.setStaminaCost(0.08f)
                .setElement(Element.WIND)
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setBasePower(30)
                .setRequireFindTargetToUse()
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.RANGED)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.POINT)
                .setOnMoveBeginEffect((creature, target) -> {
                    AnimationDataEntityLiving data = creature.getAnimationData();
                    data.setVariable("blow_pitch", 0D);
                    data.setVariable("blow_shot", 0D);
                })
                .setWhileMoveUseEffect((creature, target) -> {
                    AnimationDataEntityLiving data = creature.getAnimationData();
                    if (data.getVariable("blow_shot") != 0D) return;

                    Vec3d aim = creature.getRiddenAimPosition();
                    if (creature.getControllingPassenger() == null && target != null && target.isEntityAlive()) {
                        aim = target.getPositionVector().add(0D, target.height / 2D, 0D);
                    }
                    double pitch = 0D;
                    if (aim != null) {
                        Vec3d direction = aim.subtract(creature.getPositionVector().add(0D, data.getHolder().height / 2D, 0D));
                        pitch = Math.toDegrees(Math.atan2(-direction.y, Math.hypot(direction.x, direction.z)));
                    }
                    data.setVariable("blow_pitch", Math.clamp(pitch, -75D, 35D));
                })
                .setOnMoveHitEffect(creature -> {
                    creature.getAnimationData().setVariable("blow_shot", 1D);

                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            RiftSounds.getSound("generic_move.blow"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    //when ridden, shoot forward
                    ProjectileBuilder projectileBuilder = new ProjectileBuilder().setName("blow")
                            .setStraightFlight().setProjectileModel(ProjectileBuilder.ProjectileModel.NONE)
                            .setProjectileTrail(new ParticleBuilder()
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ALPHA)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(96D).setMaxParticleCount(192D))
                                    .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder().setActivationExpression(1D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder().setRadius(0.15D).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.35D))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0.5D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy().setSize(0.5D, 0.5D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFFFFF, false))
                            );
                    if (creature.getControllingPassenger() != null) {
                        creature.launchProjectile(projectileBuilder, 3f, 0f);
                    }
                    //otherwise, hit target
                    else {
                        EntityLivingBase target = creature.getAttackTarget();
                        if (target == null || !target.isEntityAlive()) return;

                        creature.launchProjectile(projectileBuilder, target, 3f, 0f);
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("blow", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .setDontPathToTarget()
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D));
        }
    }
}
