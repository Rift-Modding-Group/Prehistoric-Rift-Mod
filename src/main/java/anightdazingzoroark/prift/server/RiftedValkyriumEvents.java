package anightdazingzoroark.prift.server;

import anightdazingzoroark.prift.server.block.RiftBlocks;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxLocations;
import anightdazingzoroark.prift.server.creatureBox.CreatureBoxTileEntity;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.util.RiftUtil;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3dc;
import valkyrienwarfare.api.IPhysicsEntity;
import valkyrienwarfare.api.IShipData;
import valkyrienwarfare.api.RiftedValkyriumAPI;
import valkyrienwarfare.api.TransformType;
import valkyrienwarfare.api.event.ShipBlockRelocationEvent;
import valkyrienwarfare.api.event.ShipDisassemblyEvent;

import java.util.ArrayList;
import java.util.List;

public class RiftedValkyriumEvents {
    @SubscribeEvent
    public void onRelocate(@NotNull ShipBlockRelocationEvent.PreCopied event) {
        World world = event.getWorld();
        for (BlockPos source : CreatureBoxLocations.getPositions(world)) {
            if (!event.getSourceBlocks().contains(source)) continue;
            BlockPos destination = source.add(event.getOffset());
            event.afterRelocation(() -> {
                if (!(world.getTileEntity(destination) instanceof CreatureBoxTileEntity tile)) return;
                CreatureBoxLocations locations = CreatureBoxLocations.get(world);
                locations.setPresent(source, false);
                locations.setPresent(destination, true);
                tile.refreshCreatures(source);
            });
        }
    }


    //block certain blocks from being placable on platform entities
    @SubscribeEvent
    public void onPlaceBlock(BlockEvent.EntityPlaceEvent event) {
        IShipData shipData = RiftedValkyriumAPI.getShipManagingBlock(event.getWorld(), event.getPos()).orElse(null);
        if (shipData == null) return;

        Entity entity = RiftUtil.getEntityWithUUID(event.getWorld(), shipData.getEntityPeggedToUUID());
        if (!(entity instanceof RiftCreature creature) || !creature.isPlatformEquipped()) return;

        Block blockToPlace = event.getPlacedBlock().getBlock();
        if (blockToPlace == RiftBlocks.CREATURE_BOX) event.setCanceled(true);
    }

    //block linker from being usable on platform entities
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        IShipData shipData = RiftedValkyriumAPI.getShipManagingBlock(event.getWorld(), event.getPos()).orElse(null);
        if (shipData == null) return;

        Entity entity = RiftUtil.getEntityWithUUID(event.getWorld(), shipData.getEntityPeggedToUUID());
        if (!(entity instanceof RiftCreature creature) || !creature.isPlatformEquipped()) return;

        Item linkerStickItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("valkyrienskies", "entity_ship_linker_stick"));
        if (event.getEntityPlayer().getHeldItem(EnumHand.MAIN_HAND).getItem() != linkerStickItem) return;

        event.setCanceled(true);
    }

    //block disassembly if ship has a creature box + said creature box is in the range of another creature box
    @SubscribeEvent
    public void onDisassemble(@NotNull ShipDisassemblyEvent event) {
        World world = event.getWorld();
        IPhysicsEntity ship = event.getShip();
        List<BlockPos> sources = new ArrayList<>();
        List<AxisAlignedBB> ranges = new ArrayList<>();
        for (BlockPos position : CreatureBoxLocations.getValidPositions(world)) {
            if (!RiftedValkyriumAPI.isPosInShipyard(world, position)) {
                ranges.add(CreatureBoxTileEntity.getRange(position));
            }
            else if (RiftedValkyriumAPI.getPhysoManagingBlock(world, position).orElse(null) == ship) {
                sources.add(position);
            }
        }
        if (sources.isEmpty()) return;

        Vector3dc center = ship.getShipData().getCenterOfMass();
        Vec3d origin = ship.transformVector(new Vec3d(center.x(), center.y(), center.z()), TransformType.SUBSPACE_TO_GLOBAL);
        BlockPos difference = new BlockPos(
                Math.round(center.x() - origin.x),
                Math.round(center.y() - origin.y),
                Math.round(center.z() - origin.z)
        );
        for (BlockPos source : sources) {
            AxisAlignedBB destination = CreatureBoxTileEntity.getRange(source.subtract(difference));
            if (ranges.stream().anyMatch(destination::intersects)) {
                event.setCanceled(true);
                return;
            }
            ranges.add(destination);
        }
    }
}
