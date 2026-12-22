package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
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
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class PetalStormBuilder extends CreatureMoveBuilder {
    public PetalStormBuilder() {
        RiftSwirlerBuilder swirler = new RiftSwirlerBuilder()
                .setSpeed(0D).setCollisionWidth(0.5f).setCollisionHeight(0.5f)
                .setLifetime(36).setEmissionTicks(24)
                .setBreaksBlocks(false).setSpawnAtTarget(true)
                .setLoopingSound("petal_storm.use_loop");
        swirler.setParticles(
                new ParticleBuilder().setIdentifier("prift:petal_storm")
                        .setTexture(new ResourceLocation(PrehistoricRiftAPI.MODID, "textures/particles/petal_storm.png"))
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
                    return hit != null && hit.typeOfHit != RayTraceResult.Type.MISS && isWithinRange(creature, hit.hitVec);
                })
                .setCooldown(600)
                .setOnMoveHitEffect(creature -> {
                    if (creature.getEntityWorld().isRemote) return;
                    RayTraceResult hit = creature.getCrosshairTargets();
                    EntityLivingBase target = null;
                    if (creature.getControllingPassenger() == null) target = creature.getAttackTarget();
                    else if (hit != null && hit.entityHit instanceof EntityLivingBase living) target = living;

                    Vec3d floor = getStrikeFloor(creature, target);
                    if (floor == null || !isWithinRange(creature, floor)) return;
                    creature.createSwirler(swirler, floor);
                })
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenHorizontalRange(8D)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT);
    }

    private static boolean isWithinRange(@NotNull ICreature creature, @NotNull Vec3d destination) {
        Vec3d position = creature.getPositionVector();
        double reach = creature.getSize()[0] * 0.5D + 8D;
        return Math.pow(destination.x - position.x, 2D) + Math.pow(destination.z - position.z, 2D) <= reach * reach + 1E-6D;
    }

    @Nullable
    private static Vec3d getStrikeFloor(@NotNull ICreature creature, @Nullable EntityLivingBase target) {
        if (target != null && target.isEntityAlive()) {
            Vec3d feet = new Vec3d(target.posX, target.getEntityBoundingBox().minY, target.posZ);
            return findFloor(creature, feet, feet.y - 1D, feet.y);
        }

        RayTraceResult hit = creature.getCrosshairTargets();
        if (hit != null) {
            if (hit.typeOfHit != RayTraceResult.Type.BLOCK) return null;
            BlockPos block = hit.getBlockPos();
            List<AxisAlignedBB> surfaces = new ArrayList<>();
            creature.getEntityWorld().getBlockState(block).addCollisionBoxToList(
                    creature.getEntityWorld(), block, new AxisAlignedBB(block).grow(1D), surfaces, null, false
            );
            return findFloor(hit.hitVec, surfaces, block.getY(), block.getY() + 2D);
        }
        double yaw = Math.toRadians(creature.getModelYaw());
        double distance = creature.getSize()[0] * 0.5D + 1D;
        Vec3d front = creature.getPositionVector().add(-Math.sin(yaw) * distance, 0D, Math.cos(yaw) * distance);
        return findFloor(creature, front, front.y - 1D, front.y + 1D);
    }

    @Nullable
    private static Vec3d findFloor(@NotNull ICreature creature, @NotNull Vec3d destination, double minimumY, double maximumY) {
        List<AxisAlignedBB> surfaces = creature.getEntityWorld().getCollisionBoxes(null, new AxisAlignedBB(
                destination.x - 0.001D, minimumY - 0.001D, destination.z - 0.001D,
                destination.x + 0.001D, maximumY + 0.001D, destination.z + 0.001D
        ));
        return findFloor(destination, surfaces, minimumY, maximumY);
    }

    @Nullable
    private static Vec3d findFloor(@NotNull Vec3d destination, @NotNull List<AxisAlignedBB> surfaces, double minimumY, double maximumY) {
        Vec3d floor = null;
        for (AxisAlignedBB surface : surfaces) {
            if (destination.x < surface.minX || destination.x > surface.maxX
                    || destination.z < surface.minZ || destination.z > surface.maxZ
                    || surface.maxY < minimumY - 1E-6D || surface.maxY > maximumY + 1E-6D
            ) {
                continue;
            }
            if (floor == null || surface.maxY > floor.y) floor = new Vec3d(destination.x, surface.maxY, destination.z);
        }
        return floor;
    }

    private static boolean canTarget(@NotNull ICreature creature, @Nullable EntityLivingBase target) {
        if (target == null || !target.isEntityAlive() || !isWithinRange(creature, target.getPositionVector())) return false;
        Vec3d feet = new Vec3d(target.posX, target.getEntityBoundingBox().minY, target.posZ);
        return findFloor(creature, feet, feet.y - 1D, feet.y) != null;
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("petal_storm", MoveCategory.RANGED);
            this.setPriorityPredicate(PetalStormBuilder::canTarget);
        }
    }
}
