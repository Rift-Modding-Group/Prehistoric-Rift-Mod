package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.AttackGeometry.LocatorAttackGeometry;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.server.entity.creatureMoves.ScratchLookUtil;
import anightdazingzoroark.prift.server.entity.creatureMoves.TailAttackLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.molang.math.Constant;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeLoopingComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.entity.Entity;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SuperpowerBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final HitboxTagAttackGeometry CLAW_ATTACK = new HitboxTagAttackGeometry(
            "clawHitZone", ScratchLookUtil::captureScratchLook
    );
    @NotNull
    private static final LocatorAttackGeometry CLAW_LOCATORS = new LocatorAttackGeometry(
            List.of("leftClawAim", "rightClawAim"), CLAW_ATTACK.preparePose()
    );
    @NotNull
    private static final HitboxTagAttackGeometry TAIL_ATTACK = new HitboxTagAttackGeometry(
            "tailHitZone", TailAttackLookUtil::captureTailStabLook
    );

    public SuperpowerBuilder() {
        this.setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setElement(Element.GUARD)
                .setRequireFindTargetToUse()
                .setOnMoveBeginEffect((creature, target) -> {
                    HitboxTagAttackGeometry attack = creature.hasAttackGeometry(CLAW_ATTACK) ? CLAW_ATTACK : TAIL_ATTACK;
                    attack.preparePose().accept(creature, target);
                    RiftLibSoundHelper.playLoopingSound(
                            creature.getAnimationData().getHolder(),
                            RiftSounds.getSound("generic_move.energy_chargeup"),
                            SoundCategory.NEUTRAL
                    );

                    ParticleBuilder particles = new ParticleBuilder().setIdentifier("prift:superpower")
                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                            .setMaterial(ParticleMaterial.BLEND)
                            .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                    .setSpawnRate(192D).setMaxParticleCount(256D))
                            .addEmitterComponent(new EmitterLifetimeLoopingComponent.Builder().setActiveTime(1D))
                            .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                    .setOffset(
                                            RawMolangValue.compileExpression("variable.emission_angle = math.random(0, 360); "
                                                    + "variable.emission_height = math.random(-1, 1); "
                                                    + "variable.emission_radius = 1.5 - 1.2 / (1 + variable.emitter_age); "
                                                    + "variable.emission_orbit_radius = variable.emission_radius * math.sqrt(1 - variable.emission_height * variable.emission_height); "
                                                    + "return math.cos(variable.emission_angle) * variable.emission_orbit_radius;"),
                                            RawMolangValue.compileExpression("variable.emission_height * variable.emission_radius"),
                                            RawMolangValue.compileExpression("math.sin(variable.emission_angle) * variable.emission_orbit_radius"))
                                    .setDirection(
                                            RawMolangValue.compileExpression("-math.sin(variable.emission_angle + 9)"),
                                            new Constant(0D),
                                            RawMolangValue.compileExpression("math.cos(variable.emission_angle + 9)")))
                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.6D))
                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder()
                                    .setInitialSpeed("variable.orbit_angle = variable.emission_angle; "
                                            + "variable.orbit_acceleration = -1600 * variable.emission_orbit_radius * math.sin(9) * math.sin(9); "
                                            + "return 40 * variable.emission_orbit_radius * math.sin(9);"))
                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder()
                                    .setLinearAcceleration(
                                            RawMolangValue.compileExpression("variable.orbit_acceleration * math.cos(variable.orbit_angle + variable.particle_age * 360)"),
                                            new Constant(0D),
                                            RawMolangValue.compileExpression("variable.orbit_acceleration * math.sin(variable.orbit_angle + variable.particle_age * 360)")
                                    ))
                            .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                    .setSize(0.3D, 0.3D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                    .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                    .setUv(0D, 64D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                    .setFramesPerSecond(20).setMaxFrame(8D)
                                    .setStretchToLifetime(true).setLoop(false))
                            .addParticleComponent(new AppearanceTintingComponent.Builder()
                                    .setRed(1D).setGreen("math.clamp(variable.particle_random_1, 0.25, 0.65)")
                                    .setBlue(0.03D).setAlpha(0.85D));
                    if (attack == CLAW_ATTACK) {
                        RiftLibParticleHelper.createParticle(
                                particles, LocatorAttackGeometry.getActiveLocator(CLAW_LOCATORS, creature),
                                (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                        );
                    }
                    else {
                        RiftLibParticleHelper.createParticleByTag(
                                particles, "tailEffectLocator",
                                (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                        );
                    }
                })
                .setOnMoveHitEffect(creature -> {
                    HitboxTagAttackGeometry attack = creature.hasAttackGeometry(CLAW_ATTACK) ? CLAW_ATTACK : TAIL_ATTACK;
                    stopChargeEffects(creature);
                    creature.createOffenseHitboxesByTag(attack.hitboxTag(), 4);

                    creature.playSound(
                            SoundEvents.ENTITY_GENERIC_EXPLODE,
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    //apply effect
                    PotionEffect weaknessEffect = creature.getActivePotionEffect(MobEffects.WEAKNESS);
                    int amplifier = weaknessEffect != null ? weaknessEffect.getAmplifier() + 3 : 2;
                    creature.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60 * 20, amplifier));
                })
                .setOnMoveEndEffect(SuperpowerBuilder::stopChargeEffects)
                .setUseLookBasedFacing()
                .setStaminaCost(0.15f)
                .setBasePower(110)
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE)
                .setCooldown(600);
    }

    private static void stopChargeEffects(@NotNull ICreature creature) {
        if (creature.hasAttackGeometry(CLAW_ATTACK)) {
            RiftLibParticleHelper.killParticle(
                    (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                    "prift:superpower", LocatorAttackGeometry.getActiveLocator(CLAW_LOCATORS, creature)
            );
        }
        else {
            RiftLibParticleHelper.killParticleByTag(
                    (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                    "prift:superpower", "tailEffectLocator"
            );
        }
        RiftLibSoundHelper.stopLoopingSound(
                creature.getAnimationData().getHolder(),
                RiftSounds.getSound("generic_move.energy_chargeup"),
                SoundCategory.NEUTRAL
        );
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("superpower", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(CLAW_ATTACK))
                    .addDetectionRule(new AnimatedHitboxDetectionRule(TAIL_ATTACK));
        }
    }
}
