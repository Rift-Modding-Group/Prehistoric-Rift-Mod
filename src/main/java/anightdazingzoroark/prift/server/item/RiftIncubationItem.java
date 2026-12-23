package anightdazingzoroark.prift.server.item;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.entity.RiftBreeding;
import anightdazingzoroark.prift.server.entity.RiftIncubation;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

public class RiftIncubationItem extends Item {
    private final Breeding.Method method;

    public RiftIncubationItem(@NotNull Breeding.Method method) {
        this.method = method;
        this.setMaxStackSize(1);
    }

    @NotNull
    public static ItemStack stackFor(@NotNull RiftCreatureBuilder species) {
        ItemStack stack = new ItemStack(species.getBreeding().method() == Breeding.Method.EGG ? RiftItems.EGG : RiftItems.SAC);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("CreatureType", species.getName());
        stack.setTagCompound(tag);
        return stack;
    }

    @Override
    public void getSubItems(@NotNull CreativeTabs tab, @NotNull NonNullList<ItemStack> items) {
        if (!this.isInCreativeTab(tab)) return;
        for (RiftCreatureBuilder species : RiftCreatureRegistry.getCreatureBuilders().values()) {
            if (species.getBreeding() != null && species.getBreeding().method() == this.method) items.add(stackFor(species));
        }
    }

    @Override
    @NotNull
    public String getItemStackDisplayName(@NotNull ItemStack stack) {
        return getLocalizedName(this.method, RiftCreatureSpawnEggItem.getCreatureName(stack));
    }

    @NotNull
    public static String getLocalizedName(@NotNull Breeding.Method method, @NotNull String species) {
        String key = switch (method) {
            case EGG -> "item.creature_egg.name";
            case SAC -> "item.creature_sac.name";
            case PREGNANCY -> "breeding.embryo";
        };
        return new TextComponentTranslation(key, new TextComponentTranslation("entity." + species + ".name")).getUnformattedText();
    }

    @Override
    @NotNull
    public EnumActionResult onItemUse(
            @NotNull EntityPlayer player, @NotNull World world, @NotNull BlockPos pos,
            @NotNull EnumHand hand, @NotNull EnumFacing facing, float hitX, float hitY, float hitZ
    ) {
        ItemStack stack = player.getHeldItem(hand);
        RiftCreatureBuilder species = RiftCreatureRegistry.getCreatureBuilder(RiftCreatureSpawnEggItem.getCreatureName(stack));
        BlockPos target = pos.offset(facing);
        if (species == null || species.getBreeding() == null || species.getBreeding().method() != this.method
                || !player.canPlayerEdit(target, facing, stack) || !world.isBlockModifiable(player, target)
                || !world.getBlockState(target).getBlock().isReplaceable(world, target)) return EnumActionResult.FAIL;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!RiftBreeding.hasRoom(player)) {
            player.sendStatusMessage(new TextComponentTranslation("breeding.full"), false);
            return EnumActionResult.FAIL;
        }
        RiftIncubation incubation = new RiftIncubation(world, species, player.getUniqueID());
        if (stack.hasDisplayName()) incubation.setCustomNameTag(stack.getDisplayName());
        incubation.setLocationAndAngles(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, world.rand.nextFloat() * 360f, 0f);
        if (!world.spawnEntity(incubation)) return EnumActionResult.FAIL;
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
