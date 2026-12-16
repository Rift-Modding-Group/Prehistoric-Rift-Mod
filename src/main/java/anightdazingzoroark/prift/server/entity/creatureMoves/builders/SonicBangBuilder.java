package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterInstantComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeDiscComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRayEllipsoidImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public class SonicBangBuilder extends CreatureMoveBuilder {
    private static final double RADIUS = 6D;
    private static final double SPEED = 0.75D;
    private static final double HEIGHT_SCALE = 0.3D;
    private static final double DEPTH_SCALE = 0.7D;

    public SonicBangBuilder() {
        this.setElement(Element.SONIC)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(80)
                .setStaminaCost(0.2f)
                .setCooldown(300)
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    creature.createRay(
                            new RiftLibRayBuilder("prift:sonic_bang")
                                .setImpactOnly()
                                .setImpactShape(() -> new RiftLibRayEllipsoidImpactShape(1D, HEIGHT_SCALE, DEPTH_SCALE).topOnly())
                                .setMaxMotionDistance(RADIUS)
                                .setMotionSpeed(SPEED)
                                .setOnlyOneSegment()
                                .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                    if (!(rayCreator instanceof ICreature source)) return;
                                    for (Entity hit : rayHitResult.hitEntities()) {
                                        Entity victim = hit instanceof MultiPartEntityPart part ? (Entity) part.parent : hit;
                                        if (victim instanceof EntityLivingBase && !source.isRelatedToEntity(victim)) {
                                            source.attackEntityAsMob(hit);
                                        }
                                    }
                                }),
                            "tailSlamImpact"
                    );
                    AnimatedLocator locator = creature.getAnimationData().getAnimatedLocator("tailSlamImpact");
                    if (locator == null) return;

                    Vec3d center = CreatureLookUtil.getRayPose(creature.getAnimationData(), locator, Map.of()).origin();
                    World world = creature.getEntityWorld();
                    world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_GENERIC_EXPLODE,
                            SoundCategory.NEUTRAL, 1.4f, 1f);
                    for (ParticleBuilder particles : createParticles()) {
                        RiftLibParticleHelper.createParticle(world, particles, center.x, center.y, center.z);
                    }
                })
                .setOnMoveEndEffect(creature -> RiftLibRayHelper.killRay(creature.getAnimationData().getHolder(), "prift:sonic_bang"));
    }

    @NotNull
    public static List<ParticleBuilder> createParticles() {
        return List.of(
                createRing("prift:sonic_bang_wave", 0.15D),
                createRing("prift:sonic_bang_crest", 0.75D),
                new ParticleBuilder().setIdentifier("prift:sonic_bang_dust")
                        .setTexture(new ResourceLocation("prift", "textures/particles/white_cloud.png"))
                        .setMaterial(ParticleMaterial.BLEND)
                        .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(16D))
                        .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.1D))
                        .addEmitterComponent(new EmitterShapeDiscComponent.Builder()
                                .setRadius(0.3D).setSurfaceOnly(true).setOffset(0D, 0.12D, 0D).setDirection("outwards"))
                        .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.6D))
                        .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed("5 + 6 * variable.particle_random_1"))
                        .addParticleComponent(new ParticleMotionDynamicComponent.Builder()
                                .setLinearAcceleration(0D, -6D, 0D).setLinearDragCoefficient(3D))
                        .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                .setSize(RawMolangValue.compileExpression("0.13 + variable.particle_age * 0.6"),
                                        RawMolangValue.compileExpression("0.1 + variable.particle_age * 0.4"))
                                .setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                .setTextureWidth(16).setTextureHeight(16).setUv(0D, 0D).setUvSize(16D, 16D))
                        .addParticleComponent(new AppearanceTintingComponent.Builder()
                                .setColor(0xD6E6EB, false).setAlpha("0.68 * (1 - variable.particle_age / variable.particle_lifetime)"))
        );
    }

    @NotNull
    private static ParticleBuilder createRing(@NotNull String identifier, double height) {
        double speed = SPEED * 20D;
        double horizontal = speed * Math.sqrt(1D - height * height);
        double vertical = speed * HEIGHT_SCALE * height;

        return new ParticleBuilder().setIdentifier(identifier)
                .setTexture(new ResourceLocation("prift", "textures/particles/white_ring.png"))
                .setMaterial(ParticleMaterial.ADD)
                .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(1D))
                .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.1D))
                .addEmitterComponent(new EmitterShapePointComponent.Builder().setDirection(0D, 1D, 0D))
                .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(vertical))
                .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime((RADIUS / SPEED + 1D) / 20D))
                .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                .addParticleComponent(new AppearanceBillboardComponent.Builder()
                        .setSize(RawMolangValue.compileExpression("variable.particle_age * " + horizontal),
                                RawMolangValue.compileExpression("variable.particle_age * " + Math.min(vertical, horizontal * 0.12D)))
                        .setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                        .setTextureWidth(16).setTextureHeight(16).setUv(0D, 0D).setUvSize(16D, 16D))
                .addParticleComponent(new AppearanceTintingComponent.Builder()
                        .setAlpha("math.min(0.85, 4 * (1 - variable.particle_age / variable.particle_lifetime))"));
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("sonic_bang", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && creature.isOnGround() && !creature.bodyTouchingLiquid())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(0D, RADIUS));
        }
    }
}
