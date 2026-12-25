package anightdazingzoroark.prift.util;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.server.config.RiftListsConfig;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class RiftUtil {
    private static final ResourceLocation WATER = new ResourceLocation("minecraft:water");
    private static final ResourceLocation LAVA = new ResourceLocation("minecraft:lava");
    public static final UUID nilUUID = new UUID(0L, 0L);

    public static boolean blockMatchesWhitelist(@NotNull IBlockState state, @NotNull String[] whitelist) {
        ResourceLocation registryName = state.getBlock().getRegistryName();
        for (String name : whitelist) {
            ResourceLocation allowed = switch (name) {
                case "minecraft:water" -> WATER;
                case "minecraft:lava" -> LAVA;
                default -> new ResourceLocation(name);
            };
            if (allowed.equals(registryName)) return true;

            if (allowed.equals(WATER) && state.getMaterial() == Material.WATER) return true;
            if (allowed.equals(LAVA) && state.getMaterial() == Material.LAVA) return true;
        }
        return false;
    }

    @Nullable
    public static Entity getEntityWithUUID(@Nullable World world, @Nullable UUID uuid) {
        if (world == null || uuid == null) return null;
        for (Entity entity : world.loadedEntityList) {
            if (entity == null) continue;
            if (entity.getUniqueID().equals(uuid)) return entity;
        }
        return null;
    }

    public static void dropItemInWorld(@NotNull World world, @NotNull ItemStack itemStack, @NotNull BlockPos pos) {
        EntityItem droppedItem = new EntityItem(world);
        droppedItem.setItem(itemStack);
        droppedItem.setPosition(pos.getX(), pos.getY() + 0.5f, pos.getZ());
        world.spawnEntity(droppedItem);
    }

    public static boolean entityMatchesID(@NotNull Entity entity, @NotNull String id) {
        return id.equals(targetId(entity));
    }

    public static boolean itemStackMatchesString(@NotNull ItemStack itemStack, @NotNull String string) {
        ResourceLocation itemResource = Item.REGISTRY.getNameForObject(itemStack.getItem());
        if (itemResource == null) return false;

        ImmutablePair<String, Integer> stackNameAndMeta = getItemStackNameAndMeta(string);
        String testedStackName = itemResource.toString();

        //if metadata is negative, presume wildcard
        if (stackNameAndMeta.getRight() < 0) return testedStackName.equals(stackNameAndMeta.getLeft());
        else return testedStackName.equals(stackNameAndMeta.getLeft()) && itemStack.getMetadata() == stackNameAndMeta.getRight();
    }

    @NotNull
    private static ImmutablePair<String, Integer> getItemStackNameAndMeta(@NotNull String string) {
        int firstColonIndex = string.indexOf(":");
        int secondColonIndex = string.indexOf(":", firstColonIndex + 1);

        //no metadata provided, presume its 0 then
        if (secondColonIndex < 0) return new ImmutablePair<>(string, 0);

        String itemId = string.substring(0, secondColonIndex);
        int metadata = Integer.parseInt(string.substring(secondColonIndex + 1));

        return new ImmutablePair<>(itemId, metadata);
    }

    public static boolean entityInTargetGroup(@NotNull Entity entity, @NotNull String targetGroup) {
        RiftListsConfig listsConfig = ServerProxy.jsonConfigParser.getListsConfig();
        List<String> targetGroupList = listsConfig.targetGroups.get(targetGroup);
        if (targetGroupList == null || targetGroupList.isEmpty()) return false;
        String id = targetId(entity);
        return id != null && targetGroupList.contains(id);
    }

    public static boolean entityMatchesTargetList(@NotNull Entity entity, @Nullable List<String> entries) {
        if (entries == null || entries.isEmpty()) return false;
        String id = targetId(entity);
        if (id == null) return false;
        RiftListsConfig config = ServerProxy.jsonConfigParser.getListsConfig();
        for (String entry : entries) {
            List<String> group = config.targetGroups.get(entry);
            if (id.equals(entry) || group != null && group.contains(id)) return true;
        }
        return false;
    }

    @Nullable
    public static String targetId(@NotNull Entity entity) {
        if (entity instanceof EntityPlayer) return "minecraft:player";
        if (entity instanceof RiftCreature creature) return new ResourceLocation(RiftInitialize.MODID, creature.getCreatureType().getName()).toString();
        ResourceLocation key = EntityList.getKey(entity);
        return key == null ? null : key.toString();
    }
}
