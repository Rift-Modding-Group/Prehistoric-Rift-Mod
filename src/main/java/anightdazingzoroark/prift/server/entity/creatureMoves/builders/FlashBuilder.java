package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.jsonParsing.raw.RawMolangValue;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.RiftLibParticleHelper;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterLifetime.EmitterLifetimeOnceComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterRate.EmitterInstantComponent;
import anightdazingzoroark.riftlib.particle.emitterComponent.emitterShape.EmitterShapePointComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleInitialState.ParticleInitialSpeedComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleLifetime.ParticleLifetimeExpressionComponent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public class FlashBuilder extends CreatureMoveBuilder {
    public FlashBuilder() {
        this.setStaminaCost(0.15f)
                .setRequireFindTargetToUse()
                .setElement(Element.LIGHT)
                .setMoveType(CreatureMoveBuilder.MoveType.STATUS)
                .setOnMoveHitEffect(creature -> {
                    AxisAlignedBB bounds = creature.getEntityBoundingBox();
                    for (AnimatedBoundingBox hitbox : creature.getAnimationData().getAnimatedBoundingBoxes().values()) {
                        if (!hitbox.canDoCollisions()) continue;

                        AxisAlignedBB hitboxBounds = creature.getAnimationData().getWorldSpaceAABB(hitbox.getName());
                        if (hitboxBounds != null) bounds = bounds.union(hitboxBounds);
                    }
                    Vec3d origin = bounds.getCenter();
                    double volume = (bounds.maxX - bounds.minX) * (bounds.maxY - bounds.minY) * (bounds.maxZ - bounds.minZ);
                    double flashSize = Math.cbrt(volume) * 1.5D;
                    RiftLibParticleHelper.createParticle(
                            creature.getEntityWorld(),
                            new ParticleBuilder().setIdentifier("prift:flashbang")
                                    .setTexture(new ResourceLocation("prift", "textures/particles/white_orb.png"))
                                    .setMaterial(ParticleMaterial.ADD)
                                    .addEmitterComponent(new EmitterInstantComponent.Builder().setParticleCount(3))
                                    .addEmitterComponent(new EmitterLifetimeOnceComponent.Builder().setActiveTime(0.1D))
                                    .addEmitterComponent(new EmitterShapePointComponent.Builder())
                                    .addParticleComponent(new ParticleLifetimeExpressionComponent.Builder().setMaxLifetime(0.45D))
                                    .addParticleComponent(new ParticleInitialSpeedComponent.Builder().setInitialSpeed(0D))
                                    .addParticleComponent(new AppearanceBillboardComponent.Builder()
                                            .setSize(
                                                    RawMolangValue.compileExpression("variable.flash_size * math.sqrt(math.min(1, variable.particle_age / 0.15))"),
                                                    RawMolangValue.compileExpression("variable.flash_size * math.sqrt(math.min(1, variable.particle_age / 0.15))")
                                            )
                                            .setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                            .setTextureWidth(16).setTextureHeight(16).setUv(0D, 0D).setUvSize(16D, 16D))
                                    .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(0xFFFFFF, false)
                                            .setAlpha("math.exp(-10 * variable.particle_age)")),
                            origin.x, origin.y, origin.z,
                            "variable.flash_size", Double.toString(flashSize)
                    );
                    creature.playSound(RiftSounds.getSound("flash.use"), SoundCategory.NEUTRAL, 1f, 1f);

                    //make aabb where effects take place
                    AxisAlignedBB axisAlignedBB = creature.getAreaAroundCreature(6D);
                    List<EntityLivingBase> hitEntities = creature.getEntityWorld().getEntitiesWithinAABB(
                            EntityLivingBase.class, axisAlignedBB
                    );
                    for (EntityLivingBase entity : hitEntities) {
                        if (creature.isRelatedToEntity(entity)) continue;
                        PrehistoricRiftAPI.applyFlashbang(creature.getAnimationData().getHolder(), entity);
                    }
                })
                .setOnMoveEndEffect(creature -> creature.playSound(RiftSounds.getSound("flash.after_noise"), SoundCategory.NEUTRAL, 1f, 1f))
                .setUseLookBasedFacing()
                .setCooldown(300);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("flash", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .setDontPathToTarget();
        }
    }
}
