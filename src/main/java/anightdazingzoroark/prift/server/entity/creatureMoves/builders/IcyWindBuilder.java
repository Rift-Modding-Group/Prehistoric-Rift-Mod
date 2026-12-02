package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.entity.RiftWindWave;
import anightdazingzoroark.prift.server.entity.creatureMoves.WindParticleUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.particle.ParticleCameraMode;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class IcyWindBuilder extends CreatureMoveBuilder {
    public IcyWindBuilder() {
        this.setElement(Element.ICE)
                .setMoveType(MoveType.STATUS)
                .setStaminaCost(0.08f)
                .setRequireFindTargetToUse()
                .setOnMoveBeginEffect((creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature))
                .setOnMoveHitEffect(creature -> {
                    World world = creature.getEntityWorld();
                    if (world.isRemote) return;
                    RiftWindWave.spawn(creature, (source, target, direction) ->
                            target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 200, 2)), false);
                    WindParticleUtil.spawn(creature, "prift:icy_wind",
                            new AppearanceBillboardComponent.Builder()
                                    .setSize(0.18D, 0.18D).setCameraMode(ParticleCameraMode.ROTATE_XYZ)
                                    .setTextureWidth(128).setTextureHeight(128)
                                    .setUv(16D, 32D).setUvSize(8D, 8D),
                            0xB8EEFF, ParticleMaterial.BLEND);
                    Vec3d position = creature.getPositionVector();
                    world.playSound(null, position.x, position.y, position.z,
                            RiftSounds.getSound("generic_move.blow"), SoundCategory.NEUTRAL, 1f, 1.3f);
                })
                .setUseLookBasedFacing()
                .setCooldown(300);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("icy_wind", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> {
                if (target == null || !target.isEntityAlive()) return false;
                double reach = (0.5D + RiftWindWave.RANGE + RiftWindWave.DEPTH)
                        * creature.getAnimationData().getScale();
                return creature.getPositionVector().squareDistanceTo(target.getPositionVector()) <= reach * reach;
            });
        }
    }
}
