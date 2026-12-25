package anightdazingzoroark.prift.server.item;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.client.RiftCreativeTabs;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.server.entity.largeWeapon.RiftCannon;
import anightdazingzoroark.prift.server.block.RiftBlocks;
import anightdazingzoroark.prift.server.block.CreatureBoxBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.block.Block;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.*;
import net.minecraft.init.Blocks;
import net.minecraftforge.common.EnumPlantType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.IForgeRegistry;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RiftItems {
    public static final List<Item> ITEMS = new ArrayList<>();
    private static final Map<String, Item> TRIBUTE_ITEMS = new LinkedHashMap<>();
    private static final Map<Block, Item> BLOCK_ITEMS = new LinkedHashMap<>();
    private static boolean itemsRegistered;
    private static boolean recipesRegistered;

    public static Item CREATURE_SPAWN_EGG;
    public static Item EGG;
    public static Item SAC;
    public static Item RAW_EXOTIC_MEAT;
    public static Item COOKED_EXOTIC_MEAT;
    public static Item RAW_FIBROUS_MEAT;
    public static Item COOKED_FIBROUS_MEAT;
    public static Item CREATIVE_MEAL;
    public static Item SMOKENUT;
    public static Item SMOKENUT_SEEDS;
    public static Item TRANQ_BOMB;
    public static Item STINK_BOMB; //throw to make creatures run away
    public static Item POISON_BOMB; //throw to make poison cloud
    public static Item SMOKE_BOMB; //creates smoke in where it was created to make enemies forget you, allows for quick escape, requires gunpowder
    public static Item BLAZE_BOMB; //throw to make a small explosion, requires gunpowder + blaze powder
    public static Item RIFT_SHARD;
    public static Item CREATURE_PLATFORM;
    public static Item CANNON;
    public static Item CANNONBALL;
    public static Item SIGNAL_RECEIVER;
    public static Item COMMAND_CONSOLE;
    public static Item RAW_COELACANTH;
    public static Item RAW_MEGAPIRANHA;
    public static Item COOKED_MEGAPIRANHA;
    public static Item RAW_HEMOLYMPH;
    public static Item COOKED_HEMOLYMPH;
    public static Item CHITIN;

    public static Item getTributeItem(@NotNull String creatureName) {
        return TRIBUTE_ITEMS.get(creatureName);
    }

    public static Item getBlockItem(Block block) {
        return BLOCK_ITEMS.get(block);
    }

    //-----registry stuff-----
    public static void registerItems() {
        if (itemsRegistered) throw new IllegalStateException("Items have already been registered!");

        CREATURE_SPAWN_EGG = registerItem(new RiftCreatureSpawnEggItem(), "creature_spawn_egg", false);
        EGG = registerItem(new RiftIncubationItem(Breeding.Method.EGG), "creature_egg", true);
        SAC = registerItem(new RiftIncubationItem(Breeding.Method.SAC), "creature_sac", true);
        RAW_EXOTIC_MEAT = registerItem(new ItemFood(3, 0.3f, true), "raw_exotic_meat", true);
        COOKED_EXOTIC_MEAT = registerItem(new ItemFood(6, 0.3f, true), "cooked_exotic_meat", true);
        RAW_FIBROUS_MEAT = registerItem(new ItemFood(1, 0.45f, true), "raw_fibrous_meat", true);
        COOKED_FIBROUS_MEAT = registerItem(
                new ItemFood(2, 0.45f, true)
                    .setPotionEffect(new PotionEffect(MobEffects.SPEED, 300, 1), 1f),
                "cooked_fibrous_meat", true
        );
        CREATIVE_MEAL = registerItem(new Item() {
            @Override
            @SideOnly(Side.CLIENT)
            public boolean hasEffect(ItemStack stack) {
                return true;
            }

            @Override
            @SideOnly(Side.CLIENT)
            public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag tooltipFlag) {
                tooltip.add(TextFormatting.GRAY + I18n.format("item.creative_meal.tooltip"));
            }
        }, "creative_meal", true);
        SMOKENUT = registerItem(new Item(), "smokenut", true);
        SMOKENUT_SEEDS = registerItem(new ItemSeeds(RiftBlocks.SMOKENUT_BUSH, Blocks.GRASS) {
            @Override
            public EnumPlantType getPlantType(IBlockAccess world, BlockPos pos) {
                return EnumPlantType.Plains;
            }
        }, "smokenut_seeds", true);
        TRANQ_BOMB = registerItem(new RiftTranqBomb(), "tranq_bomb", true);
        STINK_BOMB = registerItem(new RiftStinkBomb(), "stink_bomb", true);
        POISON_BOMB = registerItem(new RiftPoisonBomb(), "poison_bomb", true);
        RIFT_SHARD = registerItem(new Item(), "rift_shard", true);
        CREATURE_PLATFORM = registerItem(new Item().setMaxStackSize(1), "creature_platform", true);
        CREATURE_PLATFORM.addPropertyOverride(
                new ResourceLocation(PrehistoricRiftAPI.MODID, "platform_attachment"),
                (stack, world, entity) -> stack.hasTagCompound() && stack.getTagCompound().getBoolean("PlatformAttachment") ? 1f : 0f
        );
        CANNON = registerItem(new RiftLargeWeaponItem(RiftCannon::new), "cannon", true);
        CANNONBALL = registerItem(new Item().setMaxStackSize(16), "cannonball", true);
        SIGNAL_RECEIVER = registerItem(new Item().setMaxStackSize(1), "signal_receiver", true);
        COMMAND_CONSOLE = registerItem(new CommandConsoleItem(), "command_console", true);
        RAW_COELACANTH = registerItem(new ItemFood(2, false) {
            @Override
            protected void onFoodEaten(ItemStack stack, World worldIn, EntityPlayer player) {
                if (worldIn.isRemote) return;
                player.addPotionEffect(new PotionEffect(MobEffects.WITHER, 100));
            }
        }, "raw_coelacanth", true);
        RAW_MEGAPIRANHA = registerItem(new ItemFood(2, 0.1f, true), "raw_megapiranha", true);
        COOKED_MEGAPIRANHA = registerItem(new ItemFood(6, 0.6f, true), "cooked_megapiranha", true);
        RAW_HEMOLYMPH = registerItem(new ItemFood(3, 0.3f, false), "raw_hemolymph", true);
        COOKED_HEMOLYMPH = registerItem(new ItemFood(6, 0.6f, false), "cooked_hemolymph", true);
        CHITIN = registerItem(new Item(), "chitin", true);

        for (Map.Entry<String, RiftCreatureBuilder> creatureEntry : RiftCreatureRegistry.getCreatureBuilders().entrySet()) {
            String creatureName = creatureEntry.getKey();
            String tributeItemName = creatureName + "_" + creatureEntry.getValue().getTributeItemPartName();
            TRIBUTE_ITEMS.put(creatureName, registerItem(
                    new Item() {
                        @Override
                        @SideOnly(Side.CLIENT)
                        public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag tooltipFlag) {
                            tooltip.add(TextFormatting.GRAY + I18n.format(
                                    "item.tribute_item.tooltip",
                                    this.getItemStackDisplayName(stack)
                            ));
                        }
                    },
                    tributeItemName, !RiftCreatureRegistry.PLACEHOLDER_CREATURE.equals(creatureName)
            ));
        }
        itemsRegistered = true;
    }

    /**
     * waitin for that json furnace recipe proposal for cleanroom to be added...
     * */
    public static void registerFurnaceRecipes() {
        if (recipesRegistered) throw new IllegalStateException("Recipes have already been registered");

        GameRegistry.addSmelting(RiftItems.RAW_EXOTIC_MEAT, new ItemStack(RiftItems.COOKED_EXOTIC_MEAT), 0.35f);
        GameRegistry.addSmelting(RiftItems.RAW_FIBROUS_MEAT, new ItemStack(RiftItems.COOKED_FIBROUS_MEAT), 0.35f);
        GameRegistry.addSmelting(RiftItems.RAW_MEGAPIRANHA, new ItemStack(RiftItems.COOKED_MEGAPIRANHA), 0.35f);
        GameRegistry.addSmelting(RiftItems.RAW_HEMOLYMPH, new ItemStack(RiftItems.COOKED_HEMOLYMPH), 0.35f);
        GameRegistry.addSmelting(getBlockItem(RiftBlocks.RIFTED_COBBLESTONE), new ItemStack(getBlockItem(RiftBlocks.RIFTED_STONE)), 0.1f);
        recipesRegistered = true;
    }

    public static Item registerItem(Item item, String registryName, boolean canBeInCreative) {
        if (canBeInCreative) item.setCreativeTab(RiftCreativeTabs.creativeItemsTab);
        item.setRegistryName(registryName);
        item.setTranslationKey(registryName);
        ITEMS.add(item);
        return item;
    }

    public static void registerBlockItem(Block block, String registryName, boolean canBeInCreative) {
        Item blockItem = registerItem(block instanceof CreatureBoxBlock creatureBox
                ? new CreatureBoxItem(creatureBox) : new ItemBlock(block), registryName, canBeInCreative);
        BLOCK_ITEMS.put(block, blockItem);
    }

    @SubscribeEvent
    public void onItemRegistry(RegistryEvent.Register<Item> e) {
        IForgeRegistry<Item> reg = e.getRegistry();
        reg.registerAll(ITEMS.toArray(new Item[0]));

        //oredic registry for blocks r to be put here... for now...
        OreDictionary.registerOre("stone", RiftBlocks.RIFTED_STONE);
        OreDictionary.registerOre("cobblestone", RiftBlocks.RIFTED_COBBLESTONE);
    }
}
