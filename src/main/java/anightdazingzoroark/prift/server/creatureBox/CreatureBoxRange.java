package anightdazingzoroark.prift.server.creatureBox;

import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.server.entity.creature.CreatureBlockQuery;
import anightdazingzoroark.prift.server.entity.creature.CreaturePlatformUtils;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import valkyrienwarfare.api.IPhysicsEntity;
import valkyrienwarfare.api.RiftedValkyriumAPI;
import valkyrienwarfare.api.TransformType;

/**
 * The box and its chunk sections stay in block storage coordinates as the deck moves.
 * */
public record CreatureBoxRange(@NotNull AxisAlignedBB bounds, @Nullable IPhysicsEntity ship) {
    @Nullable
    public static CreatureBoxRange at(@NotNull World world, @NotNull BlockPos home) {
        IPhysicsEntity ship = null;
        if (ServerProxy.valkyriumLoaded && RiftedValkyriumAPI.isPosInShipyard(world, home)) {
            ship = RiftedValkyriumAPI.getPhysoManagingBlock(world, home).orElse(null);
            // Never treat an unloaded ship's storage coordinates as a world destination.
            if (ship == null) return null;
        }
        return new CreatureBoxRange(CreatureBoxTileEntity.getRange(home), ship);
    }

    @NotNull
    public Vec3d toWorld(@NotNull Vec3d position) {
        return ship == null ? position : ship.transformVector(position, TransformType.SUBSPACE_TO_GLOBAL);
    }

    @NotNull
    public Vec3d toLocal(@NotNull Vec3d position) {
        return ship == null ? position : ship.transformVector(position, TransformType.GLOBAL_TO_SUBSPACE);
    }

    @NotNull
    public AxisAlignedBB toLocal(@NotNull AxisAlignedBB body) {
        return ship == null ? body : CreaturePlatformUtils.getLocalBounds(ship, body);
    }

    public boolean contains(@NotNull AxisAlignedBB localBody) {
        return localBody.minX >= bounds.minX && localBody.maxX <= bounds.maxX
                && localBody.minY >= bounds.minY && localBody.maxY <= bounds.maxY
                && localBody.minZ >= bounds.minZ && localBody.maxZ <= bounds.maxZ;
    }

    public static boolean withinReach(@NotNull EntityPlayer player, @NotNull BlockPos position) {
        CreatureBoxRange range = at(player.world, position);
        if (range == null) return false;

        Vec3d center = new Vec3d(position).add(0.5D, 0.5D, 0.5D);
        Vec3d feet = player.getPositionVector();
        return feet.squareDistanceTo(center) <= 64D || range.ship != null && feet.squareDistanceTo(range.toWorld(center)) <= 64D;
    }

    /**
     * Search world columns around the desired flight or swimming position. A follow target
     * only needs a nearby adjustment, while deployment can use the whole rotated range.
     */
    @Nullable
    public Vec3d findWorldPosition(
            @NotNull RiftCreature creature, @NotNull BlockPos home, @NotNull Material medium, boolean following
    ) {
        boolean flying = medium == Material.AIR;
        // Keep each escort on a consistent side of the moving hull.
        double angle = Math.floorMod(creature.getUniqueID().hashCode(), 360) * Math.PI / 180D;
        double distance = 6D + creature.width;
        Vec3d side = toWorld(new Vec3d(home).add(0.5D + distance * Math.cos(angle), 0.5D, 0.5D + distance * Math.sin(angle)));
        double elevation = flying ? 5D : -2D - creature.height;
        Vec3d preferred = side.add(0D, elevation, 0D);
        World world = creature.world;
        Vec3d middle = toWorld(bounds.getCenter());
        AxisAlignedBB area = new AxisAlignedBB(middle, middle);
        for (int corner = 0; corner < 8; corner++) {
            Vec3d point = toWorld(new Vec3d(
                    (corner & 1) == 0 ? bounds.minX : bounds.maxX,
                    (corner & 2) == 0 ? bounds.minY : bounds.maxY,
                    (corner & 4) == 0 ? bounds.minZ : bounds.maxZ));
            area = area.union(new AxisAlignedBB(point, point));
        }
        int width = (int) Math.ceil(creature.width);
        int height = (int) Math.ceil(creature.height);
        int minY = Math.max(0, (int) Math.floor(area.minY));
        int maxY = Math.min(world.getHeight(), (int) Math.ceil(area.maxY)) - height;
        if (maxY < minY) return null;
        int centerX = (int) Math.round(preferred.x - width * 0.5D);
        int centerZ = (int) Math.round(preferred.z - width * 0.5D);
        double extentX = Math.max(centerX - area.minX, area.maxX - centerX);
        double extentZ = Math.max(centerZ - area.minZ, area.maxZ - centerZ);
        int radius = following ? 4 : (int) Math.ceil(Math.max(extentX, extentZ));
        String[] whitelist = creature.getNavigationBuilder().getSwimmingBlockWhitelist();
        CreatureBlockQuery ships = new CreatureBlockQuery(creature, area);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int ring = 0; ring <= radius; ring++) {
            for (int x = centerX - ring; x <= centerX + ring; x++) {
                if (x + width < area.minX || x > area.maxX) continue;
                // Visit each column once, in expanding square perimeters.
                int stride = Math.abs(x - centerX) == ring ? 1 : 2 * ring;
                for (int z = centerZ - ring; z <= centerZ + ring; z += stride) {
                    if (z + width < area.minZ || z > area.maxZ || !world.isBlockLoaded(cursor.setPos(x, minY, z))) continue;
                    int top = maxY;
                    if (!flying) top = Math.min(top, world.getHeight(cursor).getY() - height);
                    if (top < minY) continue;
                    int start = Math.clamp((int) Math.floor(preferred.y), minY, top);
                    int steps = Math.max(top - start, start - minY);
                    if (following) steps = Math.min(steps, 4);
                    search:
                    for (int step = 0; step <= steps * 2; step++) {
                        int y = start + (step + 1) / 2 * (step % 2 == 0 ? -1 : 1);
                        if (y < minY || y > top) continue;
                        if (world.getBlockState(cursor.setPos(x, y, z)).getMaterial() != medium) continue;
                        BlockPos min = cursor.toImmutable();
                        BlockPos max = min.add(width - 1, height - 1, width - 1);
                        if (!world.isAreaLoaded(min, max)) continue;
                        for (BlockPos block : BlockPos.getAllInBoxMutable(min, max)) {
                            IBlockState state = world.getBlockState(block);
                            if (state.getMaterial() != medium || !flying && !RiftUtil.blockMatchesWhitelist(state, whitelist)) continue search;
                        }
                        Vec3d target = new Vec3d(x + width * 0.5D, y, z + width * 0.5D);
                        AxisAlignedBB body = creature.getEntityBoundingBox().offset(target.x - creature.posX,
                                target.y - creature.posY, target.z - creature.posZ);
                        if (!contains(toLocal(body)) || !world.getWorldBorder().contains(body)
                                || !world.getCollisionBoxes(creature, body).isEmpty()
                                || !ships.collisions(body, false, null).isEmpty()
                                || !world.checkNoEntityCollision(body, creature)) continue;
                        return target;
                    }
                }
            }
        }
        return null;
    }
}
