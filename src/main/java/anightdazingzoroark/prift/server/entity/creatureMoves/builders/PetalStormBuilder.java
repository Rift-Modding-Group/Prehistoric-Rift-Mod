package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.swirler.RiftSwirlerBuilder;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.molang.math.Constant;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;

public class PetalStormBuilder extends CreatureMoveBuilder {
    public PetalStormBuilder() {
        RiftSwirlerBuilder swirler = new RiftSwirlerBuilder()
                .setSpeed(0D).setCollisionWidth(0.5f).setCollisionHeight(0.5f)
                .setLifetime(36).setEmissionTicks(24)
                .setBreaksBlocks(false).setSpawnAtTarget(true)
                .setLoopingSound("petal_storm.use_loop");
        swirler.setParticles(
                new ParticleBuilder().setIdentifier("prift:petal_storm")
                        .setTexture(new ResourceLocation("prift", "textures/particles/petal_storm.png"))
                        .setMaterial(ParticleMaterial.BLEND)
                        .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                .setSpawnRate(960D).setMaxParticleCount(7680D))
                        .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                .setActivationExpression("query.actor_owner->variable.storm_emitting")
                                .setExpirationExpression("query.actor_owner->variable.storm_emitting == 0"))
                        .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                .setOffset(RawMolangValue.compileExpression(
                                                "variable.storm_angle = math.random(0, 360); "
                                                        + "variable.storm_rise_speed = math.random(20, 26.666666666666668); "
                                                        + "variable.storm_next_radius = 0.4 + variable.storm_rise_speed * 0.008125; "
                                                        + "return math.cos(variable.storm_angle) * 0.4;"),
                                        new Constant(0D),
                                        RawMolangValue.compileExpression("math.sin(variable.storm_angle) * 0.4"))
                                .setDirection(RawMolangValue.compileExpression(
                                                "variable.storm_velocity_x = (variable.storm_next_radius * math.cos(variable.storm_angle + 56) - 0.4 * math.cos(variable.storm_angle)) * 20; "
                                                        + "return variable.storm_velocity_x;"),
                                        RawMolangValue.compileExpression("variable.storm_rise_speed"),
                                        RawMolangValue.compileExpression(
                                                "variable.storm_velocity_z = (variable.storm_next_radius * math.sin(variable.storm_angle + 56) - 0.4 * math.sin(variable.storm_angle)) * 20; "
                                                        + "return variable.storm_velocity_z;")))
                        .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.6D))
                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(
                                "variable.storm_birth_angle = variable.storm_angle; "
                                        + "variable.storm_vertical_speed = variable.storm_rise_speed; "
                                        + "return math.sqrt(variable.storm_velocity_x * variable.storm_velocity_x + variable.storm_rise_speed * variable.storm_rise_speed + variable.storm_velocity_z * variable.storm_velocity_z);"))
                        .addParticleComponent(new ParticleMotionDynamicComponent.Builder().setLinearAcceleration(
                                RawMolangValue.compileExpression(
                                        "variable.storm_orbit_angle = variable.storm_birth_angle + variable.particle_age * 1120; "
                                                + "variable.storm_orbit_radius = 0.4 + variable.storm_vertical_speed * variable.particle_age * 0.1625; "
                                                + "variable.storm_radius_step = variable.storm_vertical_speed * 0.008125; "
                                                + "return ((variable.storm_orbit_radius + variable.storm_radius_step) * math.cos(variable.storm_orbit_angle + 56) "
                                                + "- 2 * variable.storm_orbit_radius * math.cos(variable.storm_orbit_angle) "
                                                + "+ (variable.storm_orbit_radius - variable.storm_radius_step) * math.cos(variable.storm_orbit_angle - 56)) * 400;"),
                                new Constant(0D),
                                RawMolangValue.compileExpression(
                                        "((variable.storm_orbit_radius + variable.storm_radius_step) * math.sin(variable.storm_orbit_angle + 56) "
                                                + "- 2 * variable.storm_orbit_radius * math.sin(variable.storm_orbit_angle) "
                                                + "+ (variable.storm_orbit_radius - variable.storm_radius_step) * math.sin(variable.storm_orbit_angle - 56)) * 400")))
                        .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                .setSize(
                                        RawMolangValue.compileExpression("0.15 * math.pow(math.max(0, 1 - math.max(0, variable.particle_age - 0.5) / 0.1), 0.75)"),
                                        RawMolangValue.compileExpression("0.15 * math.pow(math.max(0, 1 - math.max(0, variable.particle_age - 0.5) / 0.1), 0.75)")
                                )
                                .setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                .setTextureWidth(16).setTextureHeight(8)
                                .setUv(RawMolangValue.compileExpression("variable.particle_random_1 < 0.5 ? 0 : 8"), RawMolangValue.compileExpression("0"))
                                .setUvSize(8D, 8D))
        );
        this.setBasePower(120)
                .setElement(Element.GRASS)
                .setMoveType(MoveType.SPECIAL)
                .setStaminaCost(0.3f)
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setCanUse(creature -> {
                    if (creature.getControllingPassenger() == null || creature.getRiddenAimPosition() == null) return true;
                    RayTraceResult hit = creature.getCrosshairTargets();
                    return hit != null && hit.typeOfHit != RayTraceResult.Type.MISS && RootSpikeBuilder.isWithinRange(creature, hit.hitVec);
                })
                .setCooldown(600)
                .setOnMoveHitEffect(creature -> creature.createSwirler(swirler))
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenHorizontalRange(8D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("petal_storm", MoveCategory.RANGED);
            this.setPriorityPredicate(RootSpikeBuilder::canTarget);
        }
    }
}
