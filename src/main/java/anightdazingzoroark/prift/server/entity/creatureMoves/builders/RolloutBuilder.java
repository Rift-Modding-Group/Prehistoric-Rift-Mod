package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.CreatureMoveGraphic;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;

public class RolloutBuilder extends CreatureMoveBuilder {
    public RolloutBuilder() {
        this.setMakesContact()
                .setElement(Element.EARTH)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(60)
                .setCooldown(600)
                .setStaminaCost(0.15f)
                .setRequireFindTargetToUse()
                .setCanUse(creature -> creature.isOnGround() && !creature.bodyTouchingLiquid())
                .setRiddenAimingType(RiddenAimingType.CHARGE)
                .setRiddenPitchBounds(0f, 0f)
                .setOnMoveEndEffect(creature -> RiftLibSoundHelper.stopLoopingSound(
                        creature.asEntityLivingBase(), RiftSounds.getSound("rollout.loop"), SoundCategory.NEUTRAL
                ))
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotateWhileCharging()
                        .setMaxChargeUp(60)
                        .setReleaseEndEffect(creature -> {
                            RiftLibSoundHelper.stopLoopingSound(
                                    creature.asEntityLivingBase(), RiftSounds.getSound("rollout.loop"), SoundCategory.NEUTRAL
                            );
                            if (creature.getBoneSnapshotCollection().containsKey("shellRollPivot")) {
                                double pitch = -Math.toDegrees(creature.getBoneSnapshotCollection()
                                        .get("shellRollPivot").getRight().getRotation().x);
                                creature.setAnimationVariable("rollout_finish_pitch", MathHelper.wrapDegrees(pitch));
                            }
                        })
                        .setPrereleaseEndEffect(creature -> {
                            creature.prepareRush(4D, 60, true, true, null);
                            RiftLibSoundHelper.playLoopingSound(
                                    creature.asEntityLivingBase(), RiftSounds.getSound("rollout.loop"), SoundCategory.NEUTRAL
                            );
                            if (creature.getAnimatedLocator("rolloutOrigin") != null) {
                                creature.createMoveGraphic(new CreatureMoveGraphic(
                                        "boulder", "animation.move_graphic.rollout", "rolloutOrigin"
                                ), null);
                            }
                        })
                        .setReleaseDuringUseEffect((creature, charge, target) -> {
                            if (creature.bodyTouchingLiquid()) {
                                creature.finishMoveUse();
                                return;
                            }
                            if (!creature.isOnGround() || !(creature.getEntityWorld() instanceof WorldServer world)) return;

                            AxisAlignedBB bounds = creature.getEntityBoundingBox();
                            for (BlockPos footprint : BlockPos.getAllInBox(
                                    new BlockPos(bounds.minX + 1E-5D, bounds.minY - 0.05D, bounds.minZ + 1E-5D),
                                    new BlockPos(bounds.maxX - 1E-5D, bounds.minY - 0.05D, bounds.maxZ - 1E-5D)
                            )) {
                                BlockPos source = footprint;
                                if (!world.isBlockLoaded(source)) continue;
                                IBlockState state = world.getBlockState(source);
                                AxisAlignedBB surface = state.getCollisionBoundingBox(world, source);
                                if (surface == null) {
                                    source = source.down();
                                    if (!world.isBlockLoaded(source)) continue;
                                    state = world.getBlockState(source);
                                    surface = state.getCollisionBoundingBox(world, source);
                                }
                                if (surface == null || state.getRenderType() == EnumBlockRenderType.INVISIBLE
                                        || Math.abs(source.getY() + surface.maxY - bounds.minY) > 0.1D) continue;

                                double minX = Math.max(bounds.minX, source.getX() + surface.minX);
                                double maxX = Math.min(bounds.maxX, source.getX() + surface.maxX);
                                double minZ = Math.max(bounds.minZ, source.getZ() + surface.minZ);
                                double maxZ = Math.min(bounds.maxZ, source.getZ() + surface.maxZ);
                                if (minX >= maxX || minZ >= maxZ) continue;

                                world.spawnParticle(
                                        EnumParticleTypes.BLOCK_CRACK,
                                        (minX + maxX) / 2D, source.getY() + surface.maxY + 0.05D, (minZ + maxZ) / 2D,
                                        4, (maxX - minX) / 2D, 0.1D, (maxZ - minZ) / 2D, 0.1D,
                                        Block.getStateId(state)
                                );
                            }
                        })
                );
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("rollout", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && creature.isOnGround() && !creature.bodyTouchingLiquid()
                            && creature.hasStraightWalkingPathTo(target))
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(8D))
                    .setDontPathToTarget();
        }
    }
}
