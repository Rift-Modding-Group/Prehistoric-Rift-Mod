package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.api.swirler.RiftSwirlerBuilder;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterInitializationComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class TornadoBuilder extends CreatureMoveBuilder {
    public TornadoBuilder() {
        RiftSwirlerBuilder swirler = new RiftSwirlerBuilder();
        swirler.setParticles(
                new ParticleBuilder().setIdentifier("prift:tornado_wind")
                        .setTexture(new ResourceLocation("textures/particle/particles.png"))
                        .setMaterial(ParticleMaterial.ALPHA)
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
                                        + "return 0.6 + variable.storm_dissipating * (1 + variable.particle_random_3 * 0.6)")
                                .setExpirationExpression("variable.storm_dissipation_age >= 1 + variable.particle_random_3 * 0.6"))
                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(4D))
                        .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(
                                RawMolangValue.compileExpression("math.cos(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12"),
                                RawMolangValue.compileExpression("math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 4"),
                                RawMolangValue.compileExpression("math.sin(variable.particle_random_2 * 360) * math.max(math.max(0, (variable.storm_active_age - 0.3) / 0.3), math.min(1, variable.storm_dissipation_age * 2)) * 12")))
                        .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFFFFF, false))
                        .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy()
                                .setSize(RawMolangValue.compileExpression("0.7 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (1 + variable.particle_random_3 * 0.6)), 0.75)"),
                                        RawMolangValue.compileExpression("0.7 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (1 + variable.particle_random_3 * 0.6)), 0.75)")))
        );
        this.setStaminaCost(0.25f)
                .setBasePower(100)
                .setRequireFindTargetToUse()
                .setElement(Element.WIND)
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature))
                .setOnMoveHitEffect(creature -> {
                    creature.createSwirler(swirler);

                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            RiftSounds.getSound("generic_move.blow"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );
                })
                .setUseLookBasedFacing()
                .setCooldown(600);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("tornado", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
