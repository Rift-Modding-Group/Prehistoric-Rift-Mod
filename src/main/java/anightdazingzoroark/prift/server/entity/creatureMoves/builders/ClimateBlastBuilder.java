package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.riftlib.core.IAnimatable;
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
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRaySphereImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class ClimateBlastBuilder extends CreatureMoveBuilder {
    public ClimateBlastBuilder() {
        this.setStaminaCost(0.15f)
                .setBasePower(90)
                .setRequireFindTargetToUse()
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setPreventMovement()
                .setCooldown(600)
                .setElement(creature -> {
                    if (!creature.getCurrentMove().equals("climate_blast")) return getClimateElement(creature);
                    return switch ((int) creature.getAnimationData().getVariable("climate_blast_element")) {
                        case 1 -> Element.FIRE;
                        case 2 -> Element.ICE;
                        default -> Element.NEUTRAL;
                    };
                })
                .setCanUse(creature -> creature.getCreatureType().getName().equals("dimetrodon"))
                .setOnMoveBeginEffect((creature, target) -> creature.getAnimationData().setVariable(
                        "climate_blast_element", switch (getClimateElement(creature)) {
                            case FIRE -> 1D;
                            case ICE -> 2D;
                            default -> 0D;
                        }))
                .setOnMoveHitEffect(creature -> {
                    Element element;
                    if (this.getElementProvider() != null) {
                        element = this.getElementProvider().apply(creature);
                    }
                    else element = this.getElement();
                    creature.createRay(
                            new RiftLibRayBuilder("prift:climate_blast")
                                    .setImpactOnly()
                                    .setImpactShape(RiftLibRaySphereImpactShape::new)
                                    .setMaxMotionDistance(3D)
                                    .setMotionSpeed(0.5D)
                                    .setOnlyOneSegment()
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            if (hitEntity instanceof EntityLivingBase) source.attackEntityAsMob(hitEntity);
                                        }
                                    }),
                            "climateBlastOrigin"
                    );
                    RiftLibParticleHelper.createParticle(
                            getBlastParticles(element), "climateBlastOrigin",
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                    );
                });
    }

    @NotNull
    private static Element getClimateElement(float temperature) {
        if (temperature < 0.5f) return Element.FIRE;
        if (temperature >= 1f) return Element.ICE;
        return Element.NEUTRAL;
    }

    @NotNull
    private static Element getClimateElement(@NotNull ICreature creature) {
        Element element = getClimateElement(creature.getEntityWorld().getBiome(creature.getPosition())
                .getTemperature(creature.getPosition()));
        String phase = switch (element) {
            case FIRE -> "fire_active";
            case ICE -> "ice_active";
            default -> "";
        };
        if (phase.isEmpty() || !creature.getCreatureType().getPhaseBuilderMaps().containsKey(phase)) return Element.NEUTRAL;
        return element;
    }

    @NotNull
    private static ParticleBuilder getBlastParticles(@NotNull Element element) {
        double u;
        double v;
        int color;
        switch (element) {
            case FIRE -> {
                u = 0D;
                v = 24D;
                color = 0xFFFFFF;
            }
            case ICE -> {
                u = 16D;
                v = 32D;
                color = 0xB8EEFF;
            }
            default -> {
                u = 0D;
                v = 0D;
                color = 0xD4D4D4;
            }
        }
        return new ParticleBuilder().setIdentifier("prift:climate_blast_" + element.name().toLowerCase())
                .setTexture(new ResourceLocation("textures/particle/particles.png"))
                .setMaterial(ParticleMaterial.ALPHA)
                .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(80D))
                .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.1D))
                .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                        .setRadius(0.2D).setSurfaceOnly(true).setDirection("outwards"))
                .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime("math.random(0.3, 0.4)"))
                .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(10D))
                .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(color, false))
                .addParticleComponent(new AppearanceBillboardComponent.Builder()
                        .setSize(0.18D, 0.18D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                        .setTextureWidth(128).setTextureHeight(128).setUv(u, v).setUvSize(8D, 8D));
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("climate_blast", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new DistanceFromUserDetectionRule(3D))
                    .setDontPathToTarget();
        }
    }
}
