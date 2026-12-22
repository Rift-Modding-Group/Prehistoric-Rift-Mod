package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterInstantComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionCollisionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRaySphereImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class LightBlastBuilder extends CreatureMoveBuilder {
    public LightBlastBuilder() {
        this.setBasePower(70)
                .setMoveType(MoveType.SPECIAL)
                .setElement(Element.LIGHT)
                .setStaminaCost(0.2f)
                .setCooldown(900)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.energy_release"), SoundCategory.NEUTRAL, 1f, 1f);
                    creature.createRay(
                            new RiftLibRayBuilder("prift:light_blast")
                                    .setImpactOnly()
                                    .setOnlyOneSegment()
                                    .setImpactShape(RiftLibRaySphereImpactShape::new)
                                    .setMaxMotionDistance(16D)
                                    .setMotionSpeed(1.5D)
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            if (!(hitEntity instanceof EntityLivingBase living) || source.isRelatedToEntity(living)) continue;
                                            if (source.attackEntityAsMob(living) && living.isEntityUndead()) living.setFire(5);
                                        }
                                    }),
                            "bodyCenter"
                    );

                    Vec3d center = creature.getLocatorWorldPos("bodyCenter");
                    RiftLibParticleHelper.createParticle(
                            creature.getEntityWorld(),
                            new ParticleBuilder().setIdentifier("prift:light_blast")
                                    .setTexture(new ResourceLocation(PrehistoricRiftAPI.MODID, "textures/particles/white_orb.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(160D))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.1D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                            .setRadius(0.05D).setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.5D))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(32D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new ParticleMotionCollisionComponent.Builder()
                                            .setEnabled(true).setCollisionRadius(0.05f).setExpireOnContact(true))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFF4B0, false))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.35D, 0.35D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(16).setTextureHeight(16).setUv(0D, 0D).setUvSize(16D, 16D)),
                            center.x, center.y, center.z
                    );
                })
                .setOnMoveEndEffect(creature -> RiftLibRayHelper.killRay(
                        creature.asEntityLivingBase(), "prift:light_blast"
                ));
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("light_blast", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(6D));
        }
    }
}
