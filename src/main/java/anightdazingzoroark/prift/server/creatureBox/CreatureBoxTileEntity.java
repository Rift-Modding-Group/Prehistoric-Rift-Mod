package anightdazingzoroark.prift.server.creatureBox;

import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.server.entity.creature.CreatureBlockQuery;
import anightdazingzoroark.prift.server.entity.creature.CreatureNBT;
import anightdazingzoroark.prift.server.entity.creature.CreatureStorage;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.util.RiftUtil;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.ObjectPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.tileEntity.RiftTileEntity;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import valkyrienwarfare.api.RiftedValkyriumAPI;
import valkyrienwarfare.api.TransformType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CreatureBoxTileEntity extends RiftTileEntity implements ITickable {
    /**
     * Side length in 16 x 16 x 16 chunk sections, centered on the box's section.
     * */
    public static final int RANGE_CHUNKS = 5;
    public static final int CAPACITY = 20;
    public static final String STORAGE_IDENTIFIER = "DeployedCreatures";
    public static final String HOME_TAG = "CreatureBoxHome";
    private static final String PREVIOUS_HOME_TAG = "PreviousCreatureBoxHome";
    private static final int DEPLOYMENT_RADIUS = 8;

    @Override
    public void registerValues() {
        this.registerValue(
                new ObjectPropertyValue<>(
                        STORAGE_IDENTIFIER, new CreatureStorage(STORAGE_IDENTIFIER, CAPACITY), CreatureStorage.class,
                        CreatureStorage::getAsNBT,
                        tag -> {
                            CreatureStorage storage = new CreatureStorage(STORAGE_IDENTIFIER, CAPACITY);
                            if (tag instanceof NBTTagCompound compound) storage.readFromNBT(compound);
                            return storage;
                        }
                )
        );
    }

    @NotNull
    public CreatureStorage getDeployedCreatures() { return this.getValue(STORAGE_IDENTIFIER); }

    public void setDeployedCreatures(@NotNull CreatureStorage storage) { this.setValue(storage.getIdentifier(), storage); }

    public boolean hasCreatures() {
        for (int slot = 0; slot < CAPACITY; slot++) {
            if (!this.getDeployedCreatures().getCreature(slot).nbtTagCompound().isEmpty()) return true;
        }
        return false;
    }

    @NotNull
    public static AxisAlignedBB getRange(@NotNull BlockPos position) {
        int offset = (Math.max(1, RANGE_CHUNKS) - 1) / 2;
        int minX = ((position.getX() >> 4) - offset) << 4;
        int minY = ((position.getY() >> 4) - offset) << 4;
        int minZ = ((position.getZ() >> 4) - offset) << 4;
        int side = Math.max(1, RANGE_CHUNKS) * 16;
        return new AxisAlignedBB(minX, minY, minZ, minX + side, minY + side, minZ + side);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!this.world.isRemote) {
            CreatureBoxLocations.get(this.world).setPresent(this.pos, true);
            if (this.hasCreatures()) this.refreshCreatures();
        }
    }

    @Override
    public void update() {
        if (!this.world.isRemote && this.world.getTotalWorldTime() % 20 == 0) this.refreshCreatures();
    }

    public void refreshCreatures() {
        this.refreshCreatures(null);
    }

    public void refreshCreatures(@Nullable BlockPos previousHome) {
        boolean changed = false;
        CreatureStorage storage = this.getDeployedCreatures();
        for (int slot = 0; slot < CAPACITY; slot++) {
            CreatureNBT stored = storage.getCreature(slot);
            if (stored.nbtTagCompound().isEmpty()) continue;
            NBTTagCompound tag = stored.nbtTagCompound();
            if (previousHome != null && tag.hasKey(HOME_TAG) && tag.getLong(HOME_TAG) == previousHome.toLong()) {
                // Keep the original home until the live creature loads, even across multiple relocations.
                if (!tag.hasKey(PREVIOUS_HOME_TAG)) tag.setLong(PREVIOUS_HOME_TAG, previousHome.toLong());
                tag.setLong(HOME_TAG, this.pos.toLong());
                changed = true;
            }
            Entity entity;
            if (this.world instanceof WorldServer serverWorld) entity = serverWorld.getEntityFromUuid(stored.getUniqueID());
            else entity = RiftUtil.getEntityWithUUID(this.world, stored.getUniqueID());
            if (!(entity instanceof RiftCreature creature) || creature.isDead) continue;
            if (!this.pos.equals(creature.getCreatureBoxHome())) {
                if (!tag.hasKey(PREVIOUS_HOME_TAG) || !BlockPos.fromLong(tag.getLong(PREVIOUS_HOME_TAG)).equals(creature.getCreatureBoxHome())) continue;
                creature.setCreatureBoxHome(this.pos);
                creature.getNavigator().clearPath();
            }
            NBTTagCompound snapshot = new NBTTagCompound();
            creature.writeToNBT(snapshot);
            if (!snapshot.equals(stored.nbtTagCompound())) {
                storage.setCreature(slot, new CreatureNBT(snapshot));
                changed = true;
            }
        }
        if (changed) this.setDeployedCreatures(storage);
    }

    public void updateCreature(@NotNull RiftCreature creature) {
        CreatureStorage storage = this.getDeployedCreatures();
        for (int slot = 0; slot < CAPACITY; slot++) {
            CreatureNBT stored = storage.getCreature(slot);
            if (stored.nbtTagCompound().isEmpty() || !stored.getUniqueID().equals(creature.getUniqueID())) continue;
            NBTTagCompound snapshot = new NBTTagCompound();
            creature.writeToNBT(snapshot);
            storage.setCreature(slot, new CreatureNBT(snapshot));
            this.setDeployedCreatures(storage);
            return;
        }
    }

    @Nullable
    public static Vec3d findDeploymentPosition(@NotNull RiftCreature creature, @NotNull BlockPos home) {
        CreatureBoxRange range = CreatureBoxRange.at(creature.world, home);
        if (range == null) return null;
        if (range.ship() != null) {
            CreatureNavigationBuilder navigation = creature.getNavigationBuilder();
            boolean flying = navigation.getCanFly();
            if (flying || navigation.getCanSwim()) {
                Material medium = flying ? Material.AIR : Material.WATER;
                Vec3d target = range.findWorldPosition(creature, home, medium, false);
                if (target != null || flying || !navigation.getCanWalk()) return target;
            }
        }
        return findStandingPosition(creature, range, home);
    }

    @Nullable
    public static Vec3d findStandingPosition(@NotNull RiftCreature creature, @NotNull CreatureBoxRange range, @NotNull BlockPos center) {
        double halfWidth = creature.width * 0.5D;
        double clearance = 0D;
        CreatureBlockQuery shipBlocks = null;
        if (range.ship() != null) {
            // Lift the lowest corner of the upright footprint clear of a tilted deck.
            Vec3d up = range.ship().rotateVector(new Vec3d(0D, 1D, 0D), TransformType.SUBSPACE_TO_GLOBAL);
            if (up.y < 0.5D) return null;
            shipBlocks = new CreatureBlockQuery(creature, range.ship().getShipData().getShipBB());
            clearance = halfWidth * (Math.abs(up.x) + Math.abs(up.z)) / up.y + 0.02D;
        }
        List<BlockPos> candidates = new ArrayList<>();
        for (int x = -DEPLOYMENT_RADIUS; x <= DEPLOYMENT_RADIUS; x++) {
            for (int z = -DEPLOYMENT_RADIUS; z <= DEPLOYMENT_RADIUS; z++) {
                // Leave room around the box when deploying and avoid tiny steps when wandering.
                if (Math.abs(x) < halfWidth + 0.5D && Math.abs(z) < halfWidth + 0.5D) continue;
                candidates.add(center.add(x, 0, z));
            }
        }
        Collections.shuffle(candidates, creature.getRNG());
        for (BlockPos candidate : candidates) {
            for (int offset = 0; offset <= 8; offset++) {
                int y = (offset + 1) / 2 * (offset % 2 == 0 ? -1 : 1);
                BlockPos position = candidate.add(0, y, 0);
                BlockPos floor = position.down();
                if (!creature.world.isBlockLoaded(floor)) continue;
                IBlockState support = creature.world.getBlockState(floor);
                if (!support.getMaterial().isSolid()) continue;
                if (range.ship() != null && (!support.isSideSolid(creature.world, floor, EnumFacing.UP)
                        || RiftedValkyriumAPI.getShipManagingBlock(creature.world, floor)
                        .filter(data -> data.getUuid().equals(range.ship().getShipData().getUuid())).isEmpty())) continue;

                Vec3d target = range.toWorld(new Vec3d(position).add(0.5D, 0D, 0.5D)).add(0D, clearance, 0D);
                AxisAlignedBB body = creature.getEntityBoundingBox().offset(target.x - creature.posX,
                        target.y - creature.posY, target.z - creature.posZ);
                AxisAlignedBB local = range.toLocal(body);
                if (!range.contains(local)) continue;
                // A rotated footprint's enclosing box can overlap the center block at every deck corner.
                // Test the actual upright body against the rotated block shapes.
                if (shipBlocks != null && (!creature.world.isBlockLoaded(new BlockPos(target))
                        || !creature.world.getWorldBorder().contains(body)
                        || !shipBlocks.collisions(body, false, null).isEmpty()
                        || creature.world.containsAnyLiquid(local))) continue;
                if (creature.world.getCollisionBoxes(creature, body).isEmpty()
                        && !creature.world.containsAnyLiquid(body) && creature.world.checkNoEntityCollision(body, creature)) {
                    return target;
                }
            }
        }
        return null;
    }

}
