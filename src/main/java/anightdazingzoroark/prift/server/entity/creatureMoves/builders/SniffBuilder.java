package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.message.RiftMessages;
import anightdazingzoroark.prift.server.message.RiftSniffMarkersMessage;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class SniffBuilder extends CreatureMoveBuilder {
    public SniffBuilder() {
        this.setMoveType(MoveType.STATUS)
                .setPreventMovement()
                .setCooldown(100)
                .setOnMoveBeginEffect((creature, target) -> creature.setProperty("SniffTarget", -1))
                .setOnMoveHitEffect(creature -> {
                    EntityLivingBase user = creature.getAnimationData().getHolder();
                    World world = user.world;
                    if (world.isRemote) return;

                    EntityLivingBase owner = user instanceof EntityTameable tameable ? tameable.getOwner() : null;

                    List<Vec3d> mobs = new ArrayList<>();
                    AxisAlignedBB mobDetectionArea = new AxisAlignedBB(
                            user.posX - 32D, user.posY - 32D, user.posZ - 32D,
                            user.posX + 32D, user.posY + 32D, user.posZ + 32D
                    );
                    for (EntityLivingBase detected : world.getEntitiesWithinAABB(EntityLivingBase.class, mobDetectionArea)) {
                        if (detected == user || detected == owner) continue;
                        if (world.getBlockState(detected.getPosition()).getMaterial() == Material.WATER) continue;

                        mobs.add(detected.getEntityBoundingBox().getCenter());
                        if (!user.isBeingRidden() && detected instanceof EntityLiving && !creature.isRelatedToEntity(detected)) {
                            creature.setProperty("SniffTarget", detected.getEntityId());
                        }
                    }

                    List<Vec3d> chests = new ArrayList<>();
                    if (creature.isTamed() && owner instanceof EntityPlayerMP player) {
                        BlockPos center = user.getPosition();
                        Iterable<BlockPos> chestDetectionArea = BlockPos.getAllInBox(
                                center.add(-16, -16, -16),
                                center.add(16, 16, 16)
                        );
                        for (BlockPos position : chestDetectionArea) {
                            if (!world.isBlockLoaded(position)) continue;
                            IBlockState blockState = world.getBlockState(position);
                            Block block = blockState.getBlock();
                            if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST || block == Blocks.ENDER_CHEST) {
                                chests.add(blockState.getBoundingBox(world, position).offset(position).getCenter());
                            }
                        }
                        RiftMessages.WRAPPER.sendTo(new RiftSniffMarkersMessage(user.dimension, mobs, chests), player);
                    }
                })
                .setOnMoveEndEffect(creature -> {
                    EntityLivingBase user = creature.getAnimationData().getHolder();
                    if (user.world.isRemote || !creature.hasProperty("SniffTarget")) return;

                    int targetId = (int) creature.getProperty("SniffTarget").getValue();
                    creature.setProperty("SniffTarget", -1);
                    if (user.isBeingRidden() || !(user instanceof EntityLiving living) || living.getAttackTarget() != null) return;

                    Entity target = user.world.getEntityByID(targetId);
                    if (target instanceof EntityLiving detected && detected.isEntityAlive() && !creature.isRelatedToEntity(detected)) {
                        living.setAttackTarget(detected);
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("sniff", MoveCategory.STATUS);
            this.setPriorityPredicate((creature, target) -> {
                if (target != null && target.isEntityAlive() || creature.getAgeInTicks() % 3000 != 0) return false;
                if (!creature.isTamed()) return true;
                return creature.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.BASE
                        && creature.getTameTargeting() == RiftCreatureEnums.TameTargeting.AGGRESSIVE;
            }).setDontPathToTarget();
        }
    }
}
