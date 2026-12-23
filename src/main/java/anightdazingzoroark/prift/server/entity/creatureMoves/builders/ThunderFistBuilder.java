package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.AttackGeometry.LocatorAttackGeometry;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeLoopingComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ThunderFistBuilder extends CreatureMoveBuilder {
    private static final String SPARKS = PrehistoricRiftAPI.MODID + ":thunder_fist";
    @NotNull
    private static final HitboxTagAttackGeometry CLAW_ATTACK = new HitboxTagAttackGeometry(
            "clawHitZone", (creature, target) -> creature.getCreatureLookHelper().captureClawAttackLook(target)
    );
    @NotNull
    private static final LocatorAttackGeometry CLAW_LOCATORS = new LocatorAttackGeometry(
            List.of("leftClawAim", "rightClawAim"), CLAW_ATTACK.preparePose()
    );

    public ThunderFistBuilder() {
        this.setBasePower(50)
                .setMoveType(MoveType.PHYSICAL)
                .setElement(Element.ELECTRIC)
                .setMakesContact()
                .setRequireFindTargetToUse()
                .setStaminaCost(0.02f)
                .setCooldown(100)
                .setUseLookBasedFacing()
                .setOnMoveBeginEffect((creature, target) -> {
                    CLAW_ATTACK.preparePose().accept(creature, target);
                    if (!creature.hasAttackGeometry(CLAW_LOCATORS)) return;
                    float scale = creature.getAnimationScale();
                    RiftLibParticleHelper.createParticle(
                            new ParticleBuilder().setIdentifier(SPARKS)
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.08D * scale, 0.08D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                            .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                            .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(1D).setGreen(0.88D).setBlue("variable.particle_random_1 * 0.7").setAlpha(1D))
                                    .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(64D).setMaxParticleCount(24D))
                                    .addEmitterComponent(new EmitterLifetimeLoopingComponent.Builder().setActiveTime(1D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                            .setRadius(0.15D * scale).setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime("math.random(0.1, 0.25)"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0.8D * scale)),
                            LocatorAttackGeometry.getActiveLocator(CLAW_LOCATORS, creature),
                            (Entity & IAnimatable<?>) creature.asEntityLivingBase()
                    );
                })
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.electric_release"), SoundCategory.NEUTRAL, 1f, 1f);
                    CreatureMoveUtil.attackWithGeometry(creature, CLAW_ATTACK, 4);
                })
                .setOnMoveEndEffect(creature -> RiftLibParticleHelper.killParticle(
                        (Entity & IAnimatable<?>) creature.asEntityLivingBase(),
                        SPARKS, LocatorAttackGeometry.getActiveLocator(CLAW_LOCATORS, creature)
                ))
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("thunder_fist", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(CLAW_ATTACK));
        }
    }
}
