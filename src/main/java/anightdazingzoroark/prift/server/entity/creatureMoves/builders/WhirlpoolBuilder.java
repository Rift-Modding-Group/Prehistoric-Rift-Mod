package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.swirler.RiftSwirlerBuilder;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleExpireNotInBlockComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.util.ResourceLocation;

public class WhirlpoolBuilder extends CreatureMoveBuilder {
    public WhirlpoolBuilder() {
        RiftSwirlerBuilder swirler = new RiftSwirlerBuilder()
                .setSpeed(0D).setRadius(3D).setHeight(8f)
                .setLifetime(100).setEmissionTicks(100)
                .setBreaksBlocks(false).setVortex(true).setVortexPullRange(16D, 8D).setLoopingSound("");
        swirler.setParticles(new ParticleBuilder().setIdentifier("prift:whirlpool_bubbles")
                .setTexture(new ResourceLocation("textures/particle/particles.png"))
                .setMaterial(ParticleMaterial.BLEND)
                .addEmitterComponent(new EmitterSteadyComponent.Builder().setSpawnRate(320D).setMaxParticleCount(512D))
                .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                        .setActivationExpression("query.actor_owner->variable.storm_emitting")
                        .setExpirationExpression("query.actor_owner->variable.storm_emitting == 0"))
                .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                        .setOffset(RawMolangValue.compileExpression(
                                        "variable.whirlpool_height = math.random(0, " + swirler.getHeight() + "); "
                                                + "variable.whirlpool_angle = variable.emitter_age * 720 + variable.whirlpool_height * 150 + math.random(-10, 10); "
                                                + "variable.whirlpool_radius = 0.5 + variable.whirlpool_height * "
                                                + ((swirler.getRadius() - 0.5D) / swirler.getHeight()) + "; "
                                                + "return math.cos(variable.whirlpool_angle) * variable.whirlpool_radius;"),
                                RawMolangValue.compileExpression("variable.whirlpool_height"),
                                RawMolangValue.compileExpression("math.sin(variable.whirlpool_angle) * variable.whirlpool_radius"))
                        .setDirection(RawMolangValue.compileExpression("-math.sin(variable.whirlpool_angle)"),
                                RawMolangValue.compileExpression("0.1"),
                                RawMolangValue.compileExpression("math.cos(variable.whirlpool_angle)")))
                .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.4D))
                .addParticleComponent(new ParticleExpireNotInBlockComponent.Builder().setBlocks("minecraft:water:-1"))
                .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(
                        "variable.whirlpool_birth_angle = variable.whirlpool_angle; "
                                + "variable.whirlpool_birth_radius = variable.whirlpool_radius; "
                                + "return variable.whirlpool_birth_radius * 6.283185307179586;"))
                .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(
                        RawMolangValue.compileExpression("-math.cos(variable.whirlpool_birth_angle + variable.particle_age * 360) * variable.whirlpool_birth_radius * 39.47841760435743"),
                        RawMolangValue.compileExpression("0"),
                        RawMolangValue.compileExpression("-math.sin(variable.whirlpool_birth_angle + variable.particle_age * 360) * variable.whirlpool_birth_radius * 39.47841760435743")))
                .addParticleComponent(new AppearanceBillboardComponent.Builder()
                        .setSize(0.2D, 0.2D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                        .setTextureWidth(128).setTextureHeight(128).setUv(0D, 16D).setUvSize(8D, 8D))
                .addParticleComponent(new AppearanceTintingComponent.Builder()
                        .setRed(0.6D).setGreen(0.85D).setBlue(1D).setAlpha(0.9D)));

        this.setBasePower(120)
                .setElement(Element.WATER)
                .setMoveType(MoveType.SPECIAL)
                .setStaminaCost(0.3f)
                .setCooldown(600)
                .setCanUse(ICreature::isInWater)
                .setOnMoveHitEffect(creature -> {
                    if (creature.isInWater()) creature.createSwirler(swirler);
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("whirlpool", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && creature.isInWater() && !creature.isRelatedToEntity(target))
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(0D, 16D));
        }
    }
}
