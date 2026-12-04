package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.entity.creatureMoves.ScratchLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterInitialState.EmitterLocalSpaceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeCustomComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

import java.math.BigDecimal;
import java.util.List;

public class NightSlashBuilder extends CreatureMoveBuilder {
    private static final double RANGE = 16D;

    public NightSlashBuilder() {
        this.setBasePower(40)
                .setMakesContact()
                .setCooldown(200)
                .setElement(Element.DARK)
                .setMoveType(MoveType.PHYSICAL)
                .setStaminaCost(0.08f)
                .setRequireFindTargetToUse()
                .setOnMoveBeginEffect((creature, target) -> {
                    ScratchLookUtil.captureScratchLook(creature, target);
                    if (!creature.getAnimationData().getAnimatedLocatorsByTag().containsKey("appendageEffectLocator")) return;
                    float scale = creature.getAnimationData().getScale();
                    RiftLibParticleHelper.createParticleByTag(
                            new ParticleBuilder().setIdentifier("prift:night_slash_appendages")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ALPHA)
                                    .addEmitterComponent(new EmitterLocalSpaceComponent.Builder().setPosition(true))
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                            .setSpawnRate(64D).setMaxParticleCount(32D))
                                    .addEmitterComponent(new EmitterLifetimeExpressionComponent.Builder()
                                            .setActivationExpression(1D).setExpirationExpression(0D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                            .setRadius(0.14D * scale).setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0.15D * scale))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.2D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0x000000, false))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.06D * scale, 0.06D * scale).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setUv(56D, 0D).setUvSize(8D, 8D)),
                            "appendageEffectLocator", (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                    );
                })
                .setOnMoveEndEffect(creature -> {
                    if (!creature.getAnimationData().getAnimatedLocatorsByTag().containsKey("appendageEffectLocator")) return;
                    RiftLibParticleHelper.killParticleByTag(
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(), "prift:night_slash_appendages", "appendageEffectLocator"
                    );
                })
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    if (creature.getEntityWorld().isRemote) return;
                    creature.playSound(RiftSounds.getSound("generic_move.slash"), SoundCategory.NEUTRAL, 1f, 1f);

                    Vec3d position = creature.getPositionVector();
                    Vec3d origin = creature.getEntityBoundingBox().getCenter();
                    Vec3d facing = Vec3d.fromPitchYaw(0f, creature.getAnimationData().getModelYaw());
                    if (creature.getControllingPassenger() == null) {
                        EntityLivingBase target = creature.getAttackTarget();
                        if (target != null) facing = target.getEntityBoundingBox().getCenter().subtract(origin).normalize();
                    }
                    else if (creature.getRiddenAimPosition() != null) {
                        facing = creature.getRiddenAimPosition().subtract(origin).normalize();
                    }

                    List<EntityLivingBase> hitEntities = creature.getEntityWorld().getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(position, position).grow(RANGE));
                    for (EntityLivingBase target : hitEntities) {
                        if (!target.isEntityAlive() || creature.isRelatedToEntity(target)
                                || target.getPositionVector().squareDistanceTo(position) > RANGE * RANGE) continue;
                        Vec3d offset = target.getEntityBoundingBox().getCenter().subtract(origin);
                        if (offset.dotProduct(facing) < offset.length() * Math.cos(Math.PI / 4D)) continue;
                        AxisAlignedBB bounds = target.getEntityBoundingBox();
                        Vec3d hitPosition = bounds.getCenter();
                        RayTraceResult crosshair = creature.getCrosshairTargets();
                        if (crosshair != null && crosshair.entityHit == target && crosshair.hitVec != null) {
                            hitPosition = crosshair.hitVec;
                        }
                        RayTraceResult surface = bounds.calculateIntercept(origin, hitPosition);
                        if (surface != null) hitPosition = surface.hitVec;
                        if (!creature.attackEntityWithMove(target)) continue;

                        Vec3d forward = origin.subtract(hitPosition).normalize();
                        if (forward.lengthSquared() < 1E-6D) {
                            forward = Vec3d.fromPitchYaw(0f, creature.getAnimationData().getModelYaw()).scale(-1D);
                        }
                        Vec3d right = new Vec3d(forward.z, 0D, -forward.x);
                        if (right.lengthSquared() < 1E-6D) right = new Vec3d(1D, 0D, 0D);
                        right = right.normalize();
                        Vec3d up = forward.crossProduct(right).normalize();
                        double sizeX = bounds.maxX - bounds.minX;
                        double sizeY = bounds.maxY - bounds.minY;
                        double sizeZ = bounds.maxZ - bounds.minZ;
                        double slashWidth = Math.abs(right.x) * sizeX + Math.abs(right.z) * sizeZ;
                        double slashHeight = Math.abs(up.x) * sizeX + Math.abs(up.y) * sizeY + Math.abs(up.z) * sizeZ;
                        double diagonalExtent = Math.max(2D, Math.max(slashWidth, slashHeight) * 2D);
                        Vec3d stroke = right.subtract(up).scale(diagonalExtent);
                        double frontDepth = (Math.abs(forward.x) * sizeX + Math.abs(forward.y) * sizeY
                                + Math.abs(forward.z) * sizeZ) * 0.5D;
                        double hitDepth = hitPosition.subtract(bounds.getCenter()).dotProduct(forward);

                        Vec3d start = hitPosition.add(forward.scale(Math.max(frontDepth - hitDepth, 0D) + 0.3D))
                                .subtract(stroke.scale(0.5D));
                        RiftLibParticleHelper.createParticle(
                                creature.getEntityWorld(),
                                new ParticleBuilder().setIdentifier("prift:night_slash")
                                        .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                        .setMaterial(ParticleMaterial.ALPHA)
                                        .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                                .setSpawnRate(480D).setMaxParticleCount(128D))
                                        .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.2D))
                                        .addEmitterComponent(new EmitterShapeCustomComponent.Builder()
                                                .setOffset(RawMolangValue.compileExpression(
                                                                "variable.slash_progress = math.random(0, 0.75); return variable.slash_progress * variable.slash_x;"),
                                                        RawMolangValue.compileExpression("variable.slash_progress * variable.slash_y"),
                                                        RawMolangValue.compileExpression("variable.slash_progress * variable.slash_z"))
                                                .setDirection(stroke.x, stroke.y, stroke.z))
                                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder()
                                                .setInitialSpeed(stroke.length() * 0.25D / 0.6D))
                                        .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.6D))
                                        .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0x000000, false))
                                        .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                                .setSize(0.24D, 0.24D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                                .setTextureWidth(128).setTextureHeight(128)
                                                .setUv(56D, 0D).setUvSize(8D, 8D)),
                                start.x, start.y, start.z,
                                // Emitter variables avoid scientific notation when Molang expressions are serialized.
                                "variable.slash_x", BigDecimal.valueOf(stroke.x).toPlainString(),
                                "variable.slash_y", BigDecimal.valueOf(stroke.y).toPlainString(),
                                "variable.slash_z", BigDecimal.valueOf(stroke.z).toPlainString()
                        );
                    }
                })
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setRiddenHorizontalRange(RANGE)
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("night_slash", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(RANGE));
        }
    }
}
