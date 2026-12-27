package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.server.ServerProxy;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Intersectiond;
import valkyrienwarfare.api.IPhysicsEntity;
import valkyrienwarfare.api.IShipData;
import valkyrienwarfare.api.RiftedValkyriumAPI;
import valkyrienwarfare.api.TransformType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Common helper for breaking blocks in general
 * Also works with blocks on rifted valk ships
 */
public class CreatureBlockQuery {
    private final RiftCreature creature;
    private final List<Ship> ships = new ArrayList<>();

    public CreatureBlockQuery(@NotNull RiftCreature creature, @NotNull AxisAlignedBB area) {
        this.creature = creature;
        if (!ServerProxy.valkyriumLoaded) return;
        for (IShipData data : RiftedValkyriumAPI.getAllShips(creature.world)) {
            if (!data.getShipBB().grow(1D).intersects(area) || creature.getUniqueID().equals(data.getEntityPeggedToUUID())) continue;
            RiftedValkyriumAPI.getPhysicsEntity(creature.world, data).ifPresent(physics -> this.ships.add(new Ship(physics)));
        }
    }

    public boolean hasShips() {
        return !this.ships.isEmpty();
    }

    @NotNull
    public List<Contact> collisions(@NotNull AxisAlignedBB bounds, boolean includeTerrain, @Nullable Vec3d rayOrigin) {
        return this.collisions(bounds, includeTerrain, rayOrigin, false);
    }

    @NotNull
    public List<Contact> collisions(@NotNull AxisAlignedBB bounds, boolean includeTerrain, @Nullable Vec3d rayOrigin, boolean includeFloatingPlants) {
        List<Contact> result = new ArrayList<>();
        List<AxisAlignedBB> shapes = new ArrayList<>();
        for (int index = includeTerrain ? -1 : 0; index < this.ships.size(); index++) {
            Ship ship = index < 0 ? null : this.ships.get(index);
            AxisAlignedBB local = bounds;
            Vec3d origin = rayOrigin;
            if (ship != null) {
                if (!ship.area.intersects(bounds)) continue;
                local = CreaturePlatformUtils.getLocalBounds(ship.physics, bounds);
                if (origin != null) origin = ship.physics.transformVector(origin, TransformType.GLOBAL_TO_SUBSPACE);
            }
            double below = ship != null || origin != null ? 1D : 0D;
            BlockPos minimum = new BlockPos(local.minX, local.minY - below, local.minZ);
            BlockPos maximum = new BlockPos(Math.ceil(local.maxX) - 1D, Math.ceil(local.maxY) - 1D, Math.ceil(local.maxZ) - 1D);
            for (BlockPos pos : BlockPos.getAllInBoxMutable(minimum, maximum)) {
                if (ship != null) {
                    // A transformed search box can extend past the edge of the ship's storage chunks.
                    long chunk = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
                    if (!ship.claims.computeIfAbsent(chunk, key -> this.creature.world.isBlockLoaded(pos)
                            && RiftedValkyriumAPI.getShipManagingBlock(this.creature.world, pos)
                            .filter(owner -> owner.getUuid().equals(ship.physics.getShipData().getUuid())).isPresent())) continue;
                }
                IBlockState state = this.creature.world.getBlockState(pos);
                shapes.clear();
                // Lily pads inherit a null collision box from BlockBush but supply a shape through this list.
                boolean lilyPad = state.getBlock() instanceof BlockLilyPad;
                boolean plant = state.getMaterial() == Material.PLANTS || state.getMaterial() == Material.VINE;
                if (origin != null || ship != null || lilyPad || plant) {
                    if (origin != null && !state.getMaterial().isSolid()) continue;
                    state.addCollisionBoxToList(this.creature.world, pos, local, shapes, this.creature, false);
                }
                else {
                    AxisAlignedBB box = state.getCollisionBoundingBox(this.creature.world, pos);
                    if (box == null) continue;
                    AxisAlignedBB collision = box.offset(pos);
                    if (collision.intersects(bounds)) shapes.add(collision);
                }
                // Only the animated break zone can target decorative pads with no physical collision.
                if (includeFloatingPlants && shapes.isEmpty() && (lilyPad || plant) && !state.getBlock().hasTileEntity(state)) {
                    AxisAlignedBB outline = state.getBoundingBox(this.creature.world, pos);
                    if (!lilyPad && (outline.maxY > 0.25D || this.creature.world.getBlockState(pos.down()).getMaterial() != Material.WATER)) continue;
                    AxisAlignedBB pad = outline.offset(pos);
                    if (pad.intersects(local)) shapes.add(pad);
                }
                for (AxisAlignedBB shape : shapes) {
                    AxisAlignedBB worldBox = shape;
                    if (ship != null) {
                        Vec3d center = ship.physics.transformVector(shape.getCenter(), TransformType.SUBSPACE_TO_GLOBAL);
                        double x = (shape.maxX - shape.minX) * 0.5D;
                        double y = (shape.maxY - shape.minY) * 0.5D;
                        double z = (shape.maxZ - shape.minZ) * 0.5D;
                        Vec3d a = ship.x;
                        Vec3d b = ship.y;
                        Vec3d c = ship.z;
                        worldBox = new AxisAlignedBB(center, center).grow(
                                Math.abs(a.x) * x + Math.abs(b.x) * y + Math.abs(c.x) * z,
                                Math.abs(a.y) * x + Math.abs(b.y) * y + Math.abs(c.y) * z,
                                Math.abs(a.z) * x + Math.abs(b.z) * y + Math.abs(c.z) * z);
                        // The enclosing boxes alone include empty corners on rotated ships.
                        Vec3d mid = bounds.getCenter();
                        if (!worldBox.intersects(bounds) || !Intersectiond.testObOb(
                                center.x, center.y, center.z, a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, x, y, z,
                                mid.x, mid.y, mid.z, 1D, 0D, 0D, 0D, 1D, 0D, 0D, 0D, 1D,
                                (bounds.maxX - bounds.minX) * 0.5D, (bounds.maxY - bounds.minY) * 0.5D,
                                (bounds.maxZ - bounds.minZ) * 0.5D)) continue;
                    }
                    RayTraceResult hit = null;
                    if (origin != null) {
                        RayTraceResult localHit = shape.calculateIntercept(origin, shape.getCenter());
                        if (localHit == null) continue;
                        Vec3d point = localHit.hitVec;
                        if (ship != null) point = ship.physics.transformVector(point, TransformType.SUBSPACE_TO_GLOBAL);
                        hit = new RayTraceResult(point, localHit.sideHit, pos.toImmutable());
                    }
                    result.add(new Contact(pos.toImmutable(), worldBox, hit, ship != null));
                }
            }
        }
        return result;
    }

    public static boolean isOnShip(@NotNull Entity entity) {
        return ServerProxy.valkyriumLoaded && RiftedValkyriumAPI.getActiveShipOfEntity(entity).isPresent();
    }

    public static boolean isIce(@NotNull IBlockState state) {
        return state.getMaterial() == Material.ICE || state.getMaterial() == Material.PACKED_ICE;
    }

    public static void destroyBlock(@NotNull World world, @NotNull BlockPos pos, @NotNull IBlockState state) {
        if (world.destroyBlock(pos, true) && isIce(state)) {
            world.setBlockState(pos, Blocks.FLOWING_WATER.getDefaultState());
        }
    }

    public record Contact(@NotNull BlockPos position, @NotNull AxisAlignedBB bounds, @Nullable RayTraceResult hit, boolean onShip) {}

    private record Ship(
            @NotNull IPhysicsEntity physics, @NotNull AxisAlignedBB area, @NotNull Map<Long, Boolean> claims,
            @NotNull Vec3d x, @NotNull Vec3d y, @NotNull Vec3d z
    ) {
        private Ship(@NotNull IPhysicsEntity physics) {
            this(
                    physics, physics.getShipData().getShipBB().grow(1D), new HashMap<>(),
                    physics.rotateVector(new Vec3d(1D, 0D, 0D), TransformType.SUBSPACE_TO_GLOBAL),
                    physics.rotateVector(new Vec3d(0D, 1D, 0D), TransformType.SUBSPACE_TO_GLOBAL),
                    physics.rotateVector(new Vec3d(0D, 0D, 1D), TransformType.SUBSPACE_TO_GLOBAL));
        }
    }
}
