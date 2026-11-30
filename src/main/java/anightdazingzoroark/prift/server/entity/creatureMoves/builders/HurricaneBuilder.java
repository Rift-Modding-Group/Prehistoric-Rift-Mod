package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.BoundingBoxDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import anightdazingzoroark.riftlib.molang.math.Constant;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterInitializationComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public class HurricaneBuilder extends CreatureMoveBuilder {
    @NotNull
    static EmitterShapeCustomComponent.Builder WIND_SPIRAL = new EmitterShapeCustomComponent.Builder()
            .setOffset(
                    RawMolangValue.compileExpression("variable.gust_width * math.cos(variable.gust_phase + variable.emitter_age * 540)"),
                    RawMolangValue.compileExpression("variable.gust_height * math.sin(variable.gust_phase + variable.emitter_age * 540)"),
                    new Constant(0D))
            .setDirection(0D, 0D, 1D);

    public HurricaneBuilder() {
        this.setElement(Element.WIND)
                .setMoveType(MoveType.SPECIAL)
                .setBasePower(120)
                .setStaminaCost(0.3f)
                .setRequireFindTargetToUse()
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature))
                .setOnMoveHitEffect(creature -> {
                    World world = creature.getEntityWorld();
                    if (world.isRemote) return;

                    Entity holder = creature.getAnimationData().getHolder();
                    Vec3d position = creature.getPositionVector();
                    world.playSound(
                            null, position.x, position.y, position.z,
                            RiftSounds.getSound("generic_move.blow"), SoundCategory.NEUTRAL, 1f, 1f
                    );

                    creature.createOffenseHitboxesByTag("hurricane", 4, hitEntity -> {
                        Entity victim = hitEntity;
                        if (hitEntity instanceof MultiPartEntityPart part && part.parent instanceof Entity parent) victim = parent;
                        if (!(victim instanceof EntityLivingBase) || creature.isRelatedToEntity(victim)
                                || victim.getLowestRidingEntity() == holder.getLowestRidingEntity()
                        ) {
                            return;
                        }
                        creature.knockbackEntity(victim, 6D, 1D);
                    });

                    List<AnimatedBoundingBox> hitboxes = creature.getAnimationData().getAnimatedBoundingBoxesByTag()
                            .getOrDefault("hurricane", List.of());
                    AxisAlignedBB windBounds = hitboxes.stream()
                            .map(hitbox -> hitbox.getWorldSpaceBounds(creature.getAnimationData().getScale(),
                                    0f, Vec3d.ZERO, Map.of()))
                            .reduce(AxisAlignedBB::union).orElse(null);
                    if (windBounds != null) {
                        double windYaw = -Math.toRadians(creature.getAnimationData().getModelYaw());
                        for (int trail = 0; trail < 18; trail++) {
                            Vec3d source = new Vec3d(
                                    windBounds.minX + (trail % 3 + 0.5D) * (windBounds.maxX - windBounds.minX) / 3D,
                                    (windBounds.minY + windBounds.maxY) / 2D,
                                    windBounds.minZ + (world.rand.nextDouble() - 0.5D) * 0.5D * creature.getAnimationData().getScale()
                            ).rotateYaw((float) windYaw).add(position);
                            double delay = world.rand.nextDouble() * 0.3D;
                            double radius = 0.65D + world.rand.nextDouble() * 0.35D;
                            RiftLibParticleHelper.createParticle(
                                    world, createWindParticles(delay,
                                            (windBounds.maxX - windBounds.minX) / 6D * radius,
                                            (windBounds.maxY - windBounds.minY) / 2D * radius,
                                            world.rand.nextDouble() * 360D,
                                            (windBounds.maxZ - windBounds.minZ) / 6D + 0.1D),
                                    source.x, source.y, source.z, 0D, windYaw
                            );
                        }
                    }

                    if (!ForgeEventFactory.getMobGriefingEvent(world, holder)) return;
                    for (AnimatedBoundingBox hitbox : hitboxes) {
                        AxisAlignedBB bounds = hitbox.getWorldSpaceBounds(creature.getAnimationData().getScale(),
                                creature.getAnimationData().getModelYaw(), position, Map.of());
                        BlockPos minimum = new BlockPos(bounds.minX, bounds.minY, bounds.minZ);
                        BlockPos maximum = new BlockPos(Math.ceil(bounds.maxX) - 1D,
                                Math.ceil(bounds.maxY) - 1D, Math.ceil(bounds.maxZ) - 1D);
                        for (BlockPos blockPos : BlockPos.getAllInBoxMutable(minimum, maximum)) {
                            IBlockState state = world.getBlockState(blockPos);
                            float hardness = state.getBlockHardness(world, blockPos);
                            if (hardness > 0f && hardness <= 1f
                                    && state.getBlock().canEntityDestroy(state, world, blockPos, holder)) {
                                world.destroyBlock(blockPos, true);
                            }
                        }
                    }
                })
                .setUseLookBasedFacing()
                .setCooldown(1200);
    }

    @NotNull
    private static ParticleBuilder createWindParticles(double delay, double width, double height, double phase, double lifetime) {
        return new ParticleBuilder().setIdentifier("prift:hurricane")
                .setTexture(new ResourceLocation("textures/particle/particles.png"))
                .setMaterial(ParticleMaterial.BLEND)
                .addEmitterComponent(new EmitterSteadyComponent.Builder()
                        .setSpawnRate("variable.emitter_age >= " + delay + " ? 20 : 0")
                        .setMaxParticleCount(16D))
                .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(delay + 0.6D))
                .addEmitterComponent(new EmitterInitializationComponent.Builder().setCreationExpression(
                        "variable.gust_width = " + width + "; "
                                + "variable.gust_height = " + height + "; "
                                + "variable.gust_phase = " + phase + ";"))
                .addEmitterComponent(WIND_SPIRAL.copy())
                .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(lifetime))
                .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(6D))
                .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                .addParticleComponent(ProjectileTrail.DUST_APPEARANCE.copy().setSize(0.3D, 0.3D))
                .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFFFFF, false)
                        .setAlpha("0.7 * math.clamp((variable.particle_lifetime - variable.particle_age) * 5, 0, 1)"));
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("hurricane", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new BoundingBoxDetectionRule("hurricane", true));
        }
    }
}
