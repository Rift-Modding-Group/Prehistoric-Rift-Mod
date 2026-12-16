package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.effect.RiftEffects;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class VenomFangBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final HitboxTagAttackGeometry JAW_ATTACK = new HitboxTagAttackGeometry(
            "jawHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );

    public VenomFangBuilder() {
        this.setBasePower(20)
                .setMoveType(MoveType.PHYSICAL)
                .setElement(Element.POISON)
                .setMakesContact()
                .setRequireFindTargetToUse()
                .setStaminaCost(0.02f)
                .setCooldown(600)
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE)
                .setOnMoveBeginEffect((creature, target) -> {
                    JAW_ATTACK.preparePose().accept(creature, target);
                    RiftLibParticleHelper.createParticle(
                            new ParticleBuilder().setIdentifier("prift:venom_fang")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.BLEND)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(80D).setMaxParticleCount(24D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.3D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder().setRadius(0.2D).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime("math.random(0.1, 0.2)"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(1.2D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(0D, -3D, 0D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(1D).setGreen(0.92D).setBlue(0D)
                                            .setAlpha("1 - variable.particle_age / variable.particle_lifetime"))
                                    .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy().setSize(0.1D, 0.1D)),
                            "mouth", (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                    );
                })
                .setOnMoveHitEffect(creature -> CreatureMoveUtil.attackWithGeometry(creature, JAW_ATTACK, 4))
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if (target instanceof EntityLivingBase living) {
                        living.addPotionEffect(new PotionEffect(RiftEffects.PARALYSIS, 100));
                    }
                })
                .setOnMoveEndEffect(creature -> RiftLibParticleHelper.killParticle(
                        (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                        "prift:venom_fang", "mouth"
                ));
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("venom_fang", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(JAW_ATTACK));
        }
    }
}
