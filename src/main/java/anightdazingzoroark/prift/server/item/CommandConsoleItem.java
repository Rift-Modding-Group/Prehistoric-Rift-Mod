package anightdazingzoroark.prift.server.item;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.server.entity.largeWeapon.RiftLargeWeapon;
import anightdazingzoroark.prift.util.RiftUtil;
import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiFactory;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.serialization.ByteBufAdapters;
import com.cleanroommc.modularui.value.sync.DynamicLinkedSyncHandler;
import com.cleanroommc.modularui.value.sync.GenericSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.DynamicSyncedWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class CommandConsoleItem extends Item implements IGuiHolder<PlayerInventoryGuiData> {
    public CommandConsoleItem() {
        super();
        this.setMaxStackSize(1);
    }

    public static boolean isLinkedTo(@NotNull ItemStack itemStack, @NotNull UUID weaponUUID) {
        if (itemStack.isEmpty() || !(itemStack.getItem() instanceof CommandConsoleItem) || !itemStack.hasTagCompound()) return false;
        NBTTagList weaponListNBT = itemStack.getTagCompound().getTagList("WeaponList", 10);
        for (int index = 0; index < weaponListNBT.tagCount(); index++) {
            NBTTagCompound weaponNBT = weaponListNBT.getCompoundTagAt(index);
            if (weaponNBT.hasUniqueId("WeaponUUID") && weaponUUID.equals(weaponNBT.getUniqueId("WeaponUUID"))) return true;
        }
        return false;
    }

    public static boolean removeLinkedWeapon(@NotNull ItemStack itemStack, @NotNull UUID weaponUUID) {
        if (itemStack.isEmpty() || !(itemStack.getItem() instanceof CommandConsoleItem) || !itemStack.hasTagCompound()) return false;
        NBTTagList weapons = itemStack.getTagCompound().getTagList("WeaponList", 10);
        boolean removed = false;
        for (int index = weapons.tagCount() - 1; index >= 0; index--) {
            NBTTagCompound weapon = weapons.getCompoundTagAt(index);
            if (weapon.hasUniqueId("WeaponUUID") && weaponUUID.equals(weapon.getUniqueId("WeaponUUID"))) {
                weapons.removeTag(index);
                removed = true;
            }
        }
        return removed;
    }

    @SideOnly(Side.CLIENT)
    public static boolean isHighlighted(@NotNull RiftLargeWeapon largeWeapon) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null || largeWeapon.isDead) return false;
        for (ItemStack heldItem : player.getHeldEquipment()) {
            if (isLinkedTo(heldItem, largeWeapon.getUniqueID())) return true;
        }
        return false;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(@NotNull World worldIn, @NotNull EntityPlayer playerIn, @NotNull EnumHand handIn) {
        ItemStack itemStack = playerIn.getHeldItem(handIn);

        //sneak open ui to be able to manage attached weapon lists
        if (playerIn.isSneaking()) {
            if (!worldIn.isRemote) {
                PlayerInventoryGuiFactory.INSTANCE.openFromHand(playerIn, handIn);
            }
            playerIn.setActiveHand(handIn);
            return new ActionResult<>(EnumActionResult.SUCCESS, itemStack);
        }
        //fire weapons
        else if (itemStack.hasTagCompound() && itemStack.getTagCompound().hasKey("WeaponList")) {
            NBTTagList weaponListNBT = itemStack.getTagCompound().getTagList("WeaponList", 10);
            if (!worldIn.isRemote) {
                for (int x = 0; x < weaponListNBT.tagCount(); x++) {
                    NBTTagCompound weaponNBT = weaponListNBT.getCompoundTagAt(x);
                    UUID weaponUUID = weaponNBT.getUniqueId("WeaponUUID");
                    if (!(RiftUtil.getEntityWithUUID(worldIn, weaponUUID) instanceof RiftLargeWeapon largeWeapon)) continue;
                    largeWeapon.launchProjectile(playerIn, true);
                }
            }
            playerIn.setActiveHand(handIn);
            return new ActionResult<>(EnumActionResult.SUCCESS, itemStack);
        }
        return new ActionResult<>(EnumActionResult.FAIL, itemStack);
    }

    @Override
    @NotNull
    public ModularPanel buildUI(@NotNull PlayerInventoryGuiData data, @NotNull PanelSyncManager syncManager, @NotNull UISettings settings) {
        settings.getRecipeViewerSettings().disable();
        ItemStack console = data.getUsedItemStack();
        settings.canInteractWith(player -> player.isEntityAlive() && data.getUsedItemStack() == console);
        GenericSyncValue<NBTTagCompound> weapons = GenericSyncValue.builder(NBTTagCompound.class)
                .getter(() -> {
                    NBTTagCompound snapshot = new NBTTagCompound();
                    NBTTagCompound consoleTag = new NBTTagCompound();
                    if (console.hasTagCompound()) consoleTag = console.getTagCompound().copy();
                    snapshot.setTag("Console", consoleTag);
                    NBTTagList links = consoleTag.getTagList("WeaponList", 10).copy();
                    for (int index = 0; index < links.tagCount(); index++) {
                        NBTTagCompound link = links.getCompoundTagAt(index);
                        if (!link.hasUniqueId("WeaponUUID")) continue;
                        if (RiftUtil.getEntityWithUUID(data.getPlayer().world, link.getUniqueId("WeaponUUID")) instanceof RiftLargeWeapon weapon
                                && !weapon.isDead
                        ) {
                            link.setBoolean("CustomName", weapon.hasCustomName());
                            if (weapon.hasCustomName()) link.setString("DisplayName", weapon.getCustomNameTag());
                            else link.setString("DisplayName", "entity." + EntityList.getEntityString(weapon) + ".name");
                            link.setString("Position", weapon.getPosition().getX() + ", " + weapon.getPosition().getY() + ", " + weapon.getPosition().getZ());
                        }
                    }
                    snapshot.setTag("Weapons", links);
                    return snapshot;
                })
                .setter(snapshot -> {
                    if (syncManager.isClient() && data.getUsedItemStack() == console) {
                        console.setTagCompound(snapshot.getCompoundTag("Console").copy());
                    }
                })
                .adapter(ByteBufAdapters.NBT).copy(NBTTagCompound::copy).build();
        syncManager.syncValue("weapons", weapons);
        syncManager.registerSyncedAction("unlink", false, true, buffer -> {
            UUID weaponUUID = buffer.readUniqueId();
            if (data.getPlayer().isEntityAlive() && data.getUsedItemStack() == console && removeLinkedWeapon(console, weaponUUID)) {
                data.getPlayer().inventory.markDirty();
            }
        });
        return new ModularPanel("command_console").size(180, 220).padding(8)
                .child(Flow.column().sizeRel(1f).childPadding(6)
                        .child(IKey.lang("gui.prift.command_console.title").asWidget().widthRel(1f).height(14)
                                .textAlign(Alignment.CenterLeft))
                        .child(new DynamicSyncedWidget<>().widthRel(1f).expanded()
                                .syncHandler(new DynamicLinkedSyncHandler<>(weapons).widgetProvider((manager, value) -> {
                                    NBTTagList links = value.getValue().getTagList("Weapons", 10);
                                    if (links.isEmpty()) {
                                        return IKey.lang("gui.prift.command_console.empty").asWidget().sizeRel(1f).textAlign(Alignment.CENTER);
                                    }
                                    return new ListWidget<>().sizeRel(1f)
                                            .childSeparator(new Rectangle().color(0xFF555555).asIcon().height(1))
                                            .children(links.tagCount(), index -> {
                                        NBTTagCompound link = links.getCompoundTagAt(index);
                                        UUID weaponUUID = link.getUniqueId("WeaponUUID");

                                        String name;
                                        if (link.hasKey("DisplayName", 8)) {
                                            name = link.getString("DisplayName");
                                            if (!link.getBoolean("CustomName")) name = IKey.lang(name).get();
                                        }
                                        else name = "???";

                                        String position;
                                        if (link.hasKey("Position", 8)) position = link.getString("Position");
                                        else position = IKey.lang("gui.prift.command_console.unavailable").get();

                                        return Flow.row().widthRel(1f).height(38).padding(3).childPadding(6)
                                                .child(Flow.column().expanded().coverChildrenHeight().childPadding(3)
                                                        .child(IKey.str(name).scale(0.85f).asWidget().widthRel(1f).height(12)
                                                                .textAlign(Alignment.CenterLeft))
                                                        .child(IKey.str(position)
                                                                .scale(0.75f).asWidget().widthRel(1f).height(10)
                                                                .textAlign(Alignment.CenterLeft)))
                                                .child(new ButtonWidget<>().size(20).overlay(GuiTextures.REMOVE.asIcon().size(12))
                                                        .addTooltipLine(IKey.lang("gui.prift.command_console.remove"))
                                                        .onMousePressed(button -> {
                                                            if (button != 0) return false;
                                                            manager.callSyncedAction("unlink", buffer -> buffer.writeUniqueId(weaponUUID));
                                                            return true;
                                                        }));
                                    });
                                }))));
    }

    @Override
    @NotNull
    @SideOnly(Side.CLIENT)
    public ModularScreen createScreen(@NotNull PlayerInventoryGuiData data, @NotNull ModularPanel mainPanel) {
        return new ModularScreen(RiftInitialize.MODID, mainPanel);
    }

    public static void pegToLargeWeapon(@NotNull ItemStack itemStack, @NotNull RiftLargeWeapon largeWeapon) {
        if (itemStack.isEmpty() || !(itemStack.getItem() instanceof CommandConsoleItem)) return;

        NBTTagList weaponListNBT;
        if (itemStack.hasTagCompound() && itemStack.getTagCompound().hasKey("WeaponList")) {
            weaponListNBT = itemStack.getTagCompound().getTagList("WeaponList", 10);
        }
        else weaponListNBT = new NBTTagList();

        //add or remove weapon uuid
        int indexToRemove = -1;
        for (int x = 0; x < weaponListNBT.tagCount(); x++) {
            NBTTagCompound weaponNBT = weaponListNBT.getCompoundTagAt(x);
            UUID weaponUUID = weaponNBT.getUniqueId("WeaponUUID");
            if (largeWeapon.getUniqueID().equals(weaponUUID)) {
                indexToRemove = x;
                break;
            }
        }
        if (indexToRemove < 0 && weaponListNBT.tagCount() < 5) {
            weaponListNBT.appendTag(new NBTTagCompound().putUUID("WeaponUUID", largeWeapon.getUniqueID()));
            largeWeapon.world.playSound(
                    null, largeWeapon.getPosition(), SoundEvents.BLOCK_LEVER_CLICK,
                    SoundCategory.NEUTRAL, 0.3f, 0.6f
            );
        }
        else if (indexToRemove >= 0) {
            weaponListNBT.removeTag(indexToRemove);
            largeWeapon.world.playSound(
                    null, largeWeapon.getPosition(), SoundEvents.BLOCK_LEVER_CLICK,
                    SoundCategory.NEUTRAL, 0.3f, 0.6f
            );
        }

        itemStack.setTagCompound(new NBTTagCompound().putTag("WeaponList", weaponListNBT));
    }
}
