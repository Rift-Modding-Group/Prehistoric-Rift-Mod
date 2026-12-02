package anightdazingzoroark.prift.server.entity.creatureMoves;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.server.entity.RiftWindWave;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.molang.math.Constant;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterInitializationComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

/** Shared wind ribbons; callers supply only their particle appearance. */
public class WindParticleUtil {
    public static void spawn(
            @NotNull ICreature creature, @NotNull String identifier,
            @NotNull AppearanceBillboardComponent.Builder appearance, int color, @NotNull ParticleMaterial material
    ) {
        World world = creature.getEntityWorld();
        if (world.isRemote) return;
        double scale = creature.getAnimationData().getScale();
        double width = RiftWindWave.WIDTH * scale;
        double height = RiftWindWave.HEIGHT * scale;
        double windYaw = -Math.toRadians(creature.getAnimationData().getModelYaw());
        Vec3d position = creature.getPositionVector();
        for (int trail = 0; trail < 18; trail++) {
            Vec3d source = new Vec3d(
                    ((trail % 3 + 0.5D) / 3D - 0.5D) * width,
                    height * 0.5D,
                    0.5D * scale
            ).rotateYaw((float) windYaw).add(position);
            double delay = world.rand.nextDouble() * 0.3D;
            double radius = 0.65D + world.rand.nextDouble() * 0.35D;
            RiftLibParticleHelper.createParticle(
                    world, new ParticleBuilder().setIdentifier(identifier)
                            .setTexture(new ResourceLocation("textures/particle/particles.png"))
                            .setMaterial(material)
                            .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                    .setSpawnRate("variable.emitter_age >= " + delay + " ? 20 : 0")
                                    .setMaxParticleCount(16D))
                            .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(delay + 0.6D))
                            .addEmitterComponent(new EmitterInitializationComponent.Builder().setCreationExpression(
                                    "variable.gust_width = " + (width / 6D * radius) + "; "
                                            + "variable.gust_height = " + (height * 0.5D * radius) + "; "
                                            + "variable.gust_phase = " + (world.rand.nextDouble() * 360D) + ";"))
                            .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                    .setOffset(
                                            RawMolangValue.compileExpression("variable.gust_width * math.cos(variable.gust_phase + variable.emitter_age * 540)"),
                                            RawMolangValue.compileExpression("variable.gust_height * math.sin(variable.gust_phase + variable.emitter_age * 540)"),
                                            new Constant(0D))
                                    .setDirection(0D, 0D, 1D))
                            .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder()
                                    .setMaxLifetime(RiftWindWave.RANGE * scale / (RiftWindWave.SPEED * 20D)))
                            .addParticleComponent(new ParticleInitialSpeedComponent.Builder()
                                    .setInitialSpeed(RiftWindWave.SPEED * 20D))
                            .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                            .addParticleComponent(appearance.copy())
                            .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(color, false)
                                    .setAlpha("0.7 * math.clamp((variable.particle_lifetime - variable.particle_age) * 5, 0, 1)")),
                    source.x, source.y, source.z, 0D, windYaw
            );
        }
    }
}
