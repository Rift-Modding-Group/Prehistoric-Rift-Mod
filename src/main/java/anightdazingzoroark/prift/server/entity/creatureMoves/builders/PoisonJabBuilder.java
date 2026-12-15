package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry;
import anightdazingzoroark.prift.api.creature.AttackGeometry.LocatorAttackGeometry;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.entity.creatureMoves.ScratchLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class PoisonJabBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final AttackGeometry.HitboxTagAttackGeometry CLAW_ATTACK = new AttackGeometry.HitboxTagAttackGeometry(
            "clawHitZone", ScratchLookUtil::captureScratchLook
    );
    @NotNull
    private static final LocatorAttackGeometry CLAW_LOCATORS = new LocatorAttackGeometry(
            List.of("leftClawAim", "rightClawAim"), CLAW_ATTACK.preparePose()
    );

    public PoisonJabBuilder() {
        this.setBasePower(20)
                .setElement(Element.POISON)
                .setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.1f)
                .setCooldown(600)
                .setOnMoveBeginEffect((creature, target) -> {
                    CLAW_LOCATORS.preparePose().accept(creature, target);
                    if (!creature.hasAttackGeometry(CLAW_LOCATORS)
                            && !creature.getAnimationData().getAnimatedLocatorsByTag().containsKey("appendageEffectLocator")) return;
                    float scale = creature.getAnimationData().getScale();
                    ParticleBuilder particles = new ParticleBuilder().setIdentifier("prift:poison_jab_appendages")
                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                            .setMaterial(ParticleMaterial.ALPHA)
                            .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                    .setSpawnRate(64D).setMaxParticleCount(32D))
                            .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                    .setActivationExpression(1D).setExpirationExpression(0D))
                            .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                    .setRadius(0.14D * scale).setSurfaceOnly(true).setDirection("outwards"))
                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0.15D * scale))
                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.2D))
                            .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(MobEffects.POISON.getLiquidColor(), false))
                            .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                    .setSize(0.06D * scale, 0.06D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                    .setTextureWidth(128).setTextureHeight(128).setUv(56D, 0D).setUvSize(8D, 8D));
                    if (creature.hasAttackGeometry(CLAW_LOCATORS)) {
                        RiftLibParticleHelper.createParticle(
                                particles, LocatorAttackGeometry.getActiveLocator(CLAW_LOCATORS, creature),
                                (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                        );
                    }
                    else {
                        RiftLibParticleHelper.createParticleByTag(
                                particles, "appendageEffectLocator",
                                (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                        );
                    }
                })
                .setOnMoveEndEffect(creature -> {
                    if (creature.hasAttackGeometry(CLAW_LOCATORS)) {
                        RiftLibParticleHelper.killParticle(
                                (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                                "prift:poison_jab_appendages", LocatorAttackGeometry.getActiveLocator(CLAW_LOCATORS, creature)
                        );
                        return;
                    }
                    if (!creature.getAnimationData().getAnimatedLocatorsByTag().containsKey("appendageEffectLocator")) return;
                    RiftLibParticleHelper.killParticleByTag(
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(), "prift:poison_jab_appendages", "appendageEffectLocator"
                    );
                })
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(
                            RiftSounds.getSound("generic_move.scratch"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    CreatureMoveUtil.attackWithGeometry(creature, CLAW_ATTACK, 4);
                })
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if (target instanceof EntityLivingBase living) {
                        living.addPotionEffect(new PotionEffect(MobEffects.POISON, 600, 0));
                    }
                })
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("poison_jab", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(CLAW_ATTACK));
        }
    }
}
