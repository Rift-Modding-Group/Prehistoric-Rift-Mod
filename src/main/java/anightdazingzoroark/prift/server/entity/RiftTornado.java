package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityNonLiving;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

public class RiftTornado extends RiftMagmaStorm {
    public RiftTornado(@NotNull World world) {
        super(world);
        this.setSize(1f, 1f);
    }

    public RiftTornado(
            @NotNull RiftCreature creator, @NotNull CreatureMoveBuilder move,
            @NotNull Vec3d origin, @NotNull Vec3d direction
    ) {
        super(creator, move, origin, direction);
        this.setSize(1f, 1f);
    }

    public static void spawn(@NotNull ICreature creature) {
        spawn(creature, true);
    }

    @Override
    protected boolean hasFireEffects() {
        return false;
    }

    @Override
    public void initializeAnimationData(@NotNull AnimationDataEntityNonLiving animationData) {
        animationData.setVariable("variable.storm_radius", RADIUS);
        animationData.setVariable("variable.storm_height", HEIGHT);
        animationData.setVariable("variable.storm_dissipating", this.isDead ? 1D : 0D);
        animationData.addParticleEffect(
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
                                        + (MAXIMUM_DISTANCE * 0.75D / (SPEED * 20D)) + "; "
                                        + "variable.storm_dissipation_age = variable.storm_dissipating ? variable.storm_dissipation_age + 0.05 : 0;"))
                        .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                .setOffset(RawMolangValue.compileExpression(
                                                "variable.storm_height = math.random(0, " + HEIGHT + "); "
                                                        + "variable.storm_angle = variable.storm_phase + variable.storm_height * 300 + math.random(-20, 20); "
                                                        + "variable.storm_radius = 0.4 + variable.storm_height * " + ((RADIUS - 0.4D) / HEIGHT) + "; "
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
                                        RawMolangValue.compileExpression("0.7 * math.pow(math.max(0, 1 - math.max(0, variable.storm_active_age - 0.2) / 0.4), 0.75) * math.pow(math.max(0, 1 - variable.storm_dissipation_age / (1 + variable.particle_random_3 * 0.6)), 0.75)"))),
                "base");
    }
}
