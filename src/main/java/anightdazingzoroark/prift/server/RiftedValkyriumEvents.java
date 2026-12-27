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
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import valkyrienwarfare.api.IShipData;
import valkyrienwarfare.api.RiftedValkyriumAPI;
import valkyrienwarfare.api.event.ShipBlockRelocationEvent;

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
}
