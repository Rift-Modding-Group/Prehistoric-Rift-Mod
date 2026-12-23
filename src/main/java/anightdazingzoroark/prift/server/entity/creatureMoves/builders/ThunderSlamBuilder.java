package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterInstantComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeDiscComponent;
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
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public class ThunderSlamBuilder extends CreatureMoveBuilder {
    private static final double RADIUS = 6D;
    private static final double SPEED = 0.75D;
    private static final double HEIGHT_SCALE = 0.3D;
    private static final String SLAM = PrehistoricRiftAPI.MODID + ":thunder_slam";

    public ThunderSlamBuilder() {
        this.setElement(Element.ELECTRIC)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(80)
                .setStaminaCost(0.2f)
                .setCooldown(300)
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setPreventMovement()
                .setCanUse(ThunderSlamBuilder::canSlam)
                .setOnMoveHitEffect(creature -> {
                    if (!canSlam(creature)) return;
                    AnimatedLocator locator = creature.getAnimatedLocator("thunderSlamImpact");
                    if (locator == null) return;
                    creature.createRay(
                            new RiftLibRayBuilder(SLAM)
                                    .setImpactOnly()
                                    .setImpactShape(() -> new RiftLibRayEllipsoidImpactShape(1D, HEIGHT_SCALE, 1D).topOnly())
                                    .setMaxMotionDistance(RADIUS)
                                    .setMotionSpeed(SPEED)
                                    .setOnlyOneSegment()
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity hit : rayHitResult.hitEntities()) {
                                            Entity victim = hit instanceof MultiPartEntityPart part ? (Entity) part.parent : hit;
                                            if (victim instanceof EntityLivingBase && victim != rayCreator && !source.isRelatedToEntity(victim)) {
                                                source.attackEntityAsMob(hit);
                                            }
                                        }
                                    }),
                            "thunderSlamImpact"
                    );
                    Vec3d center = creature.getCreatureLookHelper().getRayPose(locator, Map.of()).origin();
                    creature.playSound(RiftSounds.getSound("generic_move.electric_release"), SoundCategory.NEUTRAL, 1.5f, 0.65f);
                    RiftLibParticleHelper.createParticle(
                            creature.getEntityWorld(),
                            new ParticleBuilder().setIdentifier(SLAM)
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(160D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.1D))
                                    .addEmitterComponent(new EmitterShapeDiscComponent.Builder()
                                            .setRadius(0.1D).setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(SPEED * 20D))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(RADIUS / (SPEED * 20D)))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.22D, 0.35D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128).setFlipbook(true)
                                            .setUv(0D, 72D).setUvSize(8D, 8D).setUvStepSize(8D, 0D)
                                            .setFramesPerSecond(20f).setMaxFrame(7D).setLoop(true))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(1D).setGreen(0.88D).setBlue("variable.particle_random_1 * 0.7")),
                            center.x, center.y + 0.15D, center.z
                    );
                })
                .setOnMoveEndEffect(creature -> RiftLibRayHelper.killRay(creature.asEntityLivingBase(), SLAM));
    }

    private static boolean canSlam(@NotNull ICreature creature) {
        return creature.isOnGround() && !creature.isInWater() && !creature.bodyTouchingLiquid();
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("thunder_slam", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive() && canSlam(creature))
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(0D, RADIUS));
        }
    }
}
