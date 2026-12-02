package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.swirler.RiftSwirlerBuilder;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterInitializationComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.util.ResourceLocation;

public class MagmaStormBuilder extends CreatureMoveBuilder {
    public MagmaStormBuilder() {
        RiftSwirlerBuilder swirler = new RiftSwirlerBuilder()
                .setCollisionWidth(6f).setCollisionHeight(16f)
                .setFireEffects(true).setCount(2)
                .setLoopingSound("flamethrower.breathe_loop");
        swirler.setParticles(
                new ParticleBuilder().setIdentifier("prift:magma_storm_smoke")
                        .setTexture(new ResourceLocation("textures/particle/particles.png"))
                        .setMaterial(ParticleMaterial.BLEND)
                        .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                        .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                .setSpawnRate("640 * math.max(0, 1 - variable.storm_dissipation_age / 0.8)").setMaxParticleCount(512D))
                        .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                .setActivationExpression(1D).setExpirationExpression(0D))
                        .addEmitterComponent(new EmitterInitializationComponent.Builder().setPerUpdateExpression(
                                "variable.storm_phase = variable.emitter_age * 1120; "
                                        + "variable.storm_dissipating = query.actor_owner->variable.storm_dissipating || variable.emitter_age >= "
                                        + (swirler.getEmissionTicks() / 20D) + "; "
                                        + "variable.storm_dissipation_age = variable.storm_dissipating ? variable.storm_dissipation_age + 0.05 : 0;"))
                        .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                .setOffset(RawMolangValue.compileExpression(
                                                "variable.storm_height = math.random(0, " + swirler.getHeight() + "); "
                                                        + "variable.storm_angle = variable.storm_phase + variable.storm_height * 300 + math.random(-20, 20); "
                                                        + "variable.storm_radius = 0.4 + variable.storm_height * " + ((swirler.getRadius() - 0.4D) / swirler.getHeight()) + "; "
                                                        + "return math.cos(variable.storm_angle) * variable.storm_radius;"
                                        ),
                                        RawMolangValue.compileExpression("variable.storm_height"),
                                        RawMolangValue.compileExpression("math.sin(variable.storm_angle) * variable.storm_radius"))
                                .setDirection(RawMolangValue.compileExpression("-math.sin(variable.storm_angle)"),
                                        RawMolangValue.compileExpression("0.3"),
                                        RawMolangValue.compileExpression("math.cos(variable.storm_angle)")))
                        .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                .setMaxLifetime("variable.storm_active_age = variable.storm_dissipating ? variable.storm_active_age : variable.particle_age + 0.05; "
                                        + "return 0.6 + variable.storm_dissipating * (1 + variable.particle_random_3 * 0.6)")
                                .setExpirationExpression("variable.storm_dissipation_age >= 1 + variable.particle_random_3 * 0.6"))
                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(4D))
                        .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(
                                RawMolangValue.compileExpression("math.cos(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12"),
                                RawMolangValue.compileExpression("math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 4"),
                                RawMolangValue.compileExpression("math.sin(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12")))
                        .addParticleComponent(new AppearanceTintingComponent.Builder()
                                .setRed(0.25D).setGreen(0.25D).setBlue(0.25D))
                        .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                .setSize(RawMolangValue.compileExpression("0.7 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (1 + variable.particle_random_3 * 0.6)), 0.75)"),
                                        RawMolangValue.compileExpression("0.7 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (1 + variable.particle_random_3 * 0.6)), 0.75)"))
                                .setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                .setTextureWidth(128).setTextureHeight(128)
                                .setUv(56D, 0D).setUvSize(8D, 8D)),
                new ParticleBuilder().setIdentifier("prift:magma_storm_magma")
                        .setTexture(new ResourceLocation("textures/particle/particles.png"))
                        .setMaterial(ParticleMaterial.BLEND)
                        .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                        .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                .setSpawnRate("960 * math.max(0, 1 - variable.storm_dissipation_age / 0.8)").setMaxParticleCount(768D))
                        .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                .setActivationExpression(1D).setExpirationExpression(0D))
                        .addEmitterComponent(new EmitterInitializationComponent.Builder().setPerUpdateExpression(
                                "variable.storm_phase = variable.emitter_age * 1120; "
                                        + "variable.storm_dissipating = query.actor_owner->variable.storm_dissipating || variable.emitter_age >= "
                                        + (swirler.getEmissionTicks() / 20D) + "; "
                                        + "variable.storm_dissipation_age = variable.storm_dissipating ? variable.storm_dissipation_age + 0.05 : 0;"))
                        .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                .setOffset(RawMolangValue.compileExpression(
                                                "variable.storm_height = math.random(0, " + swirler.getHeight() + "); "
                                                        + "variable.storm_angle = variable.storm_phase + variable.storm_height * 300 + math.random(-20, 20); "
                                                        + "variable.storm_radius = 0.4 + variable.storm_height * " + ((swirler.getRadius() - 0.4D) / swirler.getHeight()) + "; "
                                                        + "return math.cos(variable.storm_angle) * variable.storm_radius;"),
                                        RawMolangValue.compileExpression("variable.storm_height"),
                                        RawMolangValue.compileExpression("math.sin(variable.storm_angle) * variable.storm_radius"))
                                .setDirection(RawMolangValue.compileExpression("-math.sin(variable.storm_angle)"),
                                        RawMolangValue.compileExpression("0.3"),
                                        RawMolangValue.compileExpression("math.cos(variable.storm_angle)")))
                        .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                .setMaxLifetime("variable.storm_active_age = variable.storm_dissipating ? variable.storm_active_age : variable.particle_age + 0.05; "
                                        + "return 0.6 + variable.storm_dissipating * (0.65 + variable.particle_random_3 * 0.4)")
                                .setExpirationExpression("variable.storm_dissipation_age >= 0.65 + variable.particle_random_3 * 0.4"))
                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(4D))
                        .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(
                                RawMolangValue.compileExpression("math.cos(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12"),
                                RawMolangValue.compileExpression("math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * -4"),
                                RawMolangValue.compileExpression("math.sin(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12")))
                        .addParticleComponent(new AppearanceTintingComponent.Builder()
                                .setRed("variable.particle_random_1 < 0.35 ? 0.22 : 1")
                                .setGreen("variable.particle_random_1 < 0.35 ? 0.2 : (variable.particle_random_1 < 0.8 ? 0.65 : 1)")
                                .setBlue("variable.particle_random_1 < 0.35 ? 0.18 : (variable.particle_random_1 < 0.8 ? 0.18 : 0.65)"))
                        .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                .setSize(RawMolangValue.compileExpression("0.5 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (0.65 + variable.particle_random_3 * 0.4)), 0.75)"),
                                        RawMolangValue.compileExpression("0.5 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (0.65 + variable.particle_random_3 * 0.4)), 0.75)"))
                                .setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                .setTextureWidth(128).setTextureHeight(128)
                                .setUv(8D, 24D).setUvSize(8D, 8D)),
                new ParticleBuilder().setIdentifier("prift:magma_storm_fire")
                        .setTexture(new ResourceLocation("textures/particle/particles.png"))
                        .setMaterial(ParticleMaterial.BLEND)
                        .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                        .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                .setSpawnRate("640 * math.max(0, 1 - variable.storm_dissipation_age / 0.8)").setMaxParticleCount(512D))
                        .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                .setActivationExpression(1D).setExpirationExpression(0D))
                        .addEmitterComponent(new EmitterInitializationComponent.Builder().setPerUpdateExpression(
                                "variable.storm_phase = variable.emitter_age * 1120; "
                                        + "variable.storm_dissipating = query.actor_owner->variable.storm_dissipating || variable.emitter_age >= "
                                        + (swirler.getEmissionTicks() / 20D) + "; "
                                        + "variable.storm_dissipation_age = variable.storm_dissipating ? variable.storm_dissipation_age + 0.05 : 0;"))
                        .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                .setOffset(RawMolangValue.compileExpression(
                                                "variable.storm_height = math.random(0, " + swirler.getHeight() + "); "
                                                        + "variable.storm_angle = variable.storm_phase + variable.storm_height * 300 + math.random(-20, 20); "
                                                        + "variable.storm_radius = 0.4 + variable.storm_height * " + ((swirler.getRadius() - 0.4D) / swirler.getHeight()) + "; "
                                                        + "return math.cos(variable.storm_angle) * variable.storm_radius;"),
                                        RawMolangValue.compileExpression("variable.storm_height"),
                                        RawMolangValue.compileExpression("math.sin(variable.storm_angle) * variable.storm_radius"))
                                .setDirection(RawMolangValue.compileExpression("-math.sin(variable.storm_angle)"),
                                        RawMolangValue.compileExpression("0.3"),
                                        RawMolangValue.compileExpression("math.cos(variable.storm_angle)")))
                        .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                .setMaxLifetime("variable.storm_active_age = variable.storm_dissipating ? variable.storm_active_age : variable.particle_age + 0.05; "
                                        + "return 0.6 + variable.storm_dissipating * (0.4 + variable.particle_random_3 * 0.3)")
                                .setExpirationExpression("variable.storm_dissipation_age >= 0.4 + variable.particle_random_3 * 0.3"))
                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(4D))
                        .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(
                                RawMolangValue.compileExpression("math.cos(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12"),
                                RawMolangValue.compileExpression("math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 2"),
                                RawMolangValue.compileExpression("math.sin(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12")))
                        .addParticleComponent(new AppearanceTintingComponent.Builder()
                                .setRed(1D).setGreen("variable.particle_random_1 < 0.5 ? 0.8 : 1").setBlue(0.6D))
                        .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                .setSize(RawMolangValue.compileExpression("0.35 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (0.4 + variable.particle_random_3 * 0.3)), 0.75)"),
                                        RawMolangValue.compileExpression("0.35 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (0.4 + variable.particle_random_3 * 0.3)), 0.75)"))
                                .setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                .setTextureWidth(128).setTextureHeight(128)
                                .setUv(0D, 24D).setUvSize(8D, 8D))
        );

        this.setStaminaCost(0.3f)
                .setBasePower(120)
                .setRequireFindTargetToUse()
                .setElement(Element.FIRE)
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setOnMoveHitEffect(creature -> creature.createSwirler(swirler))
                .setUseLookBasedFacing()
                .setCooldown(600);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("magma_storm", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
