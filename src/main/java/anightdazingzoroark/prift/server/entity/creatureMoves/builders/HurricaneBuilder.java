package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.entity.RiftWindWave;
import anightdazingzoroark.prift.server.entity.creatureMoves.WindParticleUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.particle.ParticleMaterial;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class HurricaneBuilder extends CreatureMoveBuilder {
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
                    Vec3d position = creature.getPositionVector();
                    world.playSound(null, position.x, position.y, position.z,
                            RiftSounds.getSound("generic_move.blow"), SoundCategory.NEUTRAL, 1f, 1f);
                    RiftWindWave.spawn(creature, (source, victim, direction) -> {
                        victim.addVelocity(direction.x * 6D, 1D, direction.z * 6D);
                        victim.velocityChanged = true;
                    }, true);
                    WindParticleUtil.spawn(creature, "prift:hurricane",
                            ProjectileTrail.DUST_APPEARANCE.copy().setSize(0.3D, 0.3D),
                            0xFFFFFF, ParticleMaterial.BLEND);
                })
                .setUseLookBasedFacing()
                .setCooldown(1200);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("hurricane", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> {
                if (target == null || !target.isEntityAlive()) return false;
                double reach = (0.5D + RiftWindWave.RANGE + RiftWindWave.DEPTH)
                        * creature.getAnimationData().getScale();
                return creature.getPositionVector().squareDistanceTo(target.getPositionVector()) <= reach * reach;
            });
        }
    }
}
