package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.AttackGeometry.LocatorAttackGeometry;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import net.minecraft.init.SoundEvents;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeLoopingComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterSteadyComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapeSphereComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleMotion.ParticleMotionDynamicComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class IceFangBuilder extends CreatureMoveBuilder {
    private static final HitboxTagAttackGeometry JAW_ATTACK = new HitboxTagAttackGeometry(
            "jawHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );
    private static final LocatorAttackGeometry JAW_LOCATORS = new LocatorAttackGeometry(
            List.of("straightCreatureRaySource"), JAW_ATTACK.preparePose()
    );

    public IceFangBuilder() {
        this.setBasePower(50)
                .setMakesContact()
                .setMoveType(CreatureMoveBuilder.MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setStaminaCost(0.02f)
                .setElement(Element.ICE)
                .setOnMoveBeginEffect((creature, target) -> {
                    JAW_ATTACK.preparePose().accept(creature, target);

                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            SoundEvents.BLOCK_GLASS_BREAK,
                            SoundCategory.NEUTRAL, 1f, 1f
                    );

                    if (!creature.hasAttackGeometry(JAW_LOCATORS)) return;
                    RiftLibParticleHelper.createParticle(
                            new ParticleBuilder().setIdentifier("prift:ice_fang")
                                    .setTexture(new ResourceLocation("textures/particle/particles.png"))
                                    .setMaterial(ParticleMaterial.ALPHA)
                                    .addEmitterComponent(new EmitterSteadyComponent.Builder()
                                            .setSpawnRate(48D).setMaxParticleCount(100D))
                                    .addEmitterComponent(new EmitterLifetimeLoopingComponent.Builder().setActiveTime(1D))
                                    .addEmitterComponent(new EmitterShapeSphereComponent.Builder()
                                            .setRadius(0.5D).setSurfaceOnly(true).setDirection("outwards"))
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(RawMolangValue.compileExpression("math.random(0.2, 0.4)")))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(5D))
                                    .addParticleComponent(new ParticleMotionDynamicComponent.Builder())
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(0.2D, 0.2D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(128).setTextureHeight(128)
                                            .setUv(16D, 32D).setUvSize(8D, 8D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder()
                                            .setRed(0.72D).setGreen(0.93D).setBlue(1D).setAlpha(1D)),
                            LocatorAttackGeometry.getActiveLocator(JAW_LOCATORS, creature),
                            (Entity & IAnimatable<?>) creature.getAnimationData().getHolder()
                    );
                })
                .setOnMoveEndEffect(creature -> RiftLibParticleHelper.killParticle(
                        (Entity & IAnimatable<?>) creature.getAnimationData().getHolder(),
                        "prift:ice_fang", LocatorAttackGeometry.getActiveLocator(JAW_LOCATORS, creature)
                ))
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> CreatureMoveUtil.attackWithGeometry(creature, JAW_ATTACK, 4))
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if (creature.getEntityWorld().rand.nextInt(4) != 0 || !(target instanceof EntityLivingBase living)) return;
                    OtherEntityProperties properties = OtherEntityProperties.get(living);
                    if (properties != null) properties.setSnowed(300);
                })
                .setCooldown(100)
                .setRiddenAimingType(CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE)
                .setRiddenCrosshairType(CreatureMoveBuilder.RiddenCrosshairType.WIDE);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("ice_fang", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new AnimatedHitboxDetectionRule(JAW_ATTACK));
        }
    }
}
