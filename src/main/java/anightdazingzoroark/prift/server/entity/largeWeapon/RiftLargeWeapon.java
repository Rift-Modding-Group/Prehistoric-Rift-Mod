package anightdazingzoroark.prift.server.entity.largeWeapon;

import anightdazingzoroark.prift.server.item.CommandConsoleItem;
import anightdazingzoroark.prift.server.item.RiftItems;
import anightdazingzoroark.prift.util.RiftUtil;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityNonLiving;
import anightdazingzoroark.riftlib.inventory.RiftLibInventoryHandler;
import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiTextures;
import com.cleanroommc.modularui.factory.EntityGuiData;
import com.cleanroommc.modularui.factory.EntityGuiFactory;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.BooleanSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import com.cleanroommc.modularui.widgets.SlotGroupWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.cleanroommc.modularui.widgets.slot.ItemSlot;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class RiftLargeWeapon extends Entity implements IAnimatable<AnimationDataEntityNonLiving>, IGuiHolder<EntityGuiData> {
    @NotNull
    private final AnimationDataEntityNonLiving animationData = new AnimationDataEntityNonLiving(this);
    @NotNull
    protected final RiftLibInventoryHandler weaponInventory;
    @NotNull
    protected final Item weaponItem;

    private static final DataParameter<Boolean> ROTATION_LOCKED = EntityDataManager.createKey(RiftLargeWeapon.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> HAS_SIGNAL_RECEIVER = EntityDataManager.createKey(RiftLargeWeapon.class, DataSerializers.BOOLEAN);

    protected int firingCooldown;

    public RiftLargeWeapon(@NotNull World world, @NotNull Item weaponItem, @NotNull Item ammunition) {
        super(world);
        this.weaponItem = weaponItem;
        this.weaponInventory = new RiftLibInventoryHandler(5, stack -> stack.getItem() == ammunition) {
            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return stack.getItem() == ammunition;
            }

            @Override
            @NotNull
            public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                if (!stack.isEmpty() && !this.isItemValid(slot, stack)) return stack;
                return super.insertItem(slot, stack, simulate);
            }

            @Override
            public void setStackInSlot(int slot, @NotNull ItemStack stack) {
                if (!stack.isEmpty() && !this.isItemValid(slot, stack)) {
                    throw new IllegalArgumentException("This weapon only accepts its ammunition!");
                }
                super.setStackInSlot(slot, stack);
            }
        };
        this.preventEntitySpawning = true;
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(ROTATION_LOCKED, false);
        this.dataManager.register(HAS_SIGNAL_RECEIVER, false);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.world.isRemote) {
            if (this.firingCooldown > 0) this.firingCooldown--;
            if (!this.hasNoGravity()) this.motionY -= 0.04D;
            this.move(MoverType.SELF, 0D, this.motionY, 0D);
            this.motionY *= 0.98D;
        }
    }

    @Override
    public boolean processInitialInteract(@NotNull EntityPlayer player, @NotNull EnumHand hand) {
        if (this.isDead || hand != EnumHand.MAIN_HAND) return false;
        if (!this.world.isRemote) {
            ItemStack mainHandItem = player.getHeldItem(EnumHand.MAIN_HAND);

            if (player.isSneaking()) EntityGuiFactory.INSTANCE.open(player, this);
            else if (mainHandItem.getItem() == RiftItems.SIGNAL_RECEIVER) {
                this.world.playSound(
                        null, this.getPosition(), SoundEvents.BLOCK_LEVER_CLICK,
                        SoundCategory.NEUTRAL, 0.3f, 0.6f
                );
                this.setHasSignalReceiver(true);
            }
            else if (mainHandItem.getItem() == RiftItems.COMMAND_CONSOLE && this.hasSignalReceiver()) {
                CommandConsoleItem.pegToLargeWeapon(mainHandItem, this);
            }
            else if (!this.isBeingRidden()) player.startRiding(this);
        }
        return true;
    }

    public abstract void launchProjectile(@NotNull EntityPlayer player, boolean fromCommandConsole);

    public abstract double[] riderOffset();

    @Override
    @Nullable
    public Entity getControllingPassenger() {
        return this.getPassengers().isEmpty() ? null : this.getPassengers().getFirst();
    }

    @Override
    protected void addPassenger(@NotNull Entity passenger) {
        super.addPassenger(passenger);
        passenger.rotationYaw = passenger.prevRotationYaw = this.rotationYaw;
        passenger.rotationPitch = passenger.prevRotationPitch = this.rotationPitch;
        if (passenger instanceof EntityLivingBase living) {
            living.rotationYawHead = living.prevRotationYawHead = this.rotationYaw;
            living.renderYawOffset = living.prevRenderYawOffset = this.rotationYaw;
        }
    }

    @Override
    public void updatePassenger(@NotNull Entity passenger) {
        if (!this.isPassenger(passenger)) return;
        if (!this.isRotationLocked() && (!this.world.isRemote || passenger instanceof EntityPlayer player && player.isUser())) {
            this.setRotation(passenger.rotationYaw, passenger.rotationPitch);
        }
        double[] rideOffset = this.riderOffset();
        passenger.setPosition(
                this.posX + rideOffset[0],
                this.posY + rideOffset[1],
                this.posZ + rideOffset[2]
        );
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean canPassengerSteer() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isGlowing() {
        return super.isGlowing() || this.world.isRemote && CommandConsoleItem.isHighlighted(this);
    }

    @Override
    @Nullable
    public AxisAlignedBB getCollisionBoundingBox() {
        return this.isDead ? null : this.getEntityBoundingBox();
    }

    @Override
    public boolean attackEntityFrom(@NotNull DamageSource source, float amount) {
        if (this.isEntityInvulnerable(source) || this.isDead || this.isPassenger(source.getTrueSource())) return false;
        if (!this.world.isRemote) {
            if (this.world.getGameRules().getBoolean("doEntityDrops")) {
                if (!source.isCreativePlayer()) this.dropItem(this.weaponItem, 1);
                this.weaponInventory.dropAllItems(this.world, this.getPosition());
                if (this.hasSignalReceiver()) {
                    RiftUtil.dropItemInWorld(this.world, new ItemStack(RiftItems.SIGNAL_RECEIVER), this.getPosition());
                }
            }
            this.setDead();
        }
        return true;
    }

    @Override
    @NotNull
    public ItemStack getPickedResult(@NotNull RayTraceResult target) {
        return new ItemStack(this.weaponItem);
    }

    @Override
    protected void readEntityFromNBT(@NotNull NBTTagCompound compound) {
        NBTTagCompound inventory = compound.getCompoundTag("Items").copy();
        inventory.setInteger("Size", 5);
        this.weaponInventory.deserializeNBT(inventory);
        for (int slot = 0; slot < this.weaponInventory.getSlots(); slot++) {
            ItemStack stack = this.weaponInventory.getStackInSlot(slot);
            if (!stack.isEmpty() && !this.weaponInventory.isItemValid(slot, stack)) {
                this.weaponInventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        this.firingCooldown = Math.max(0, compound.getInteger("FiringCooldown"));
        this.setRotationLocked(compound.getBoolean("RotationLocked"));
        this.setHasSignalReceiver(compound.getBoolean("HasSignalReceiver"));
    }

    @Override
    protected void writeEntityToNBT(@NotNull NBTTagCompound compound) {
        compound.setTag("Items", this.weaponInventory.serializeNBT());
        compound.setInteger("FiringCooldown", this.firingCooldown);
        compound.setBoolean("RotationLocked", this.isRotationLocked());
        compound.setBoolean("HasSignalReceiver", this.hasSignalReceiver());
    }

    public boolean isRotationLocked() {
        return this.dataManager.get(ROTATION_LOCKED);
    }

    public void setRotationLocked(boolean locked) {
        this.dataManager.set(ROTATION_LOCKED, locked);
    }

    public boolean hasSignalReceiver() {
        return this.dataManager.get(HAS_SIGNAL_RECEIVER);
    }

    public void setHasSignalReceiver(boolean value) {
        this.dataManager.set(HAS_SIGNAL_RECEIVER, value);
    }

    @Override
    @NotNull
    public ModularPanel buildUI(@NotNull EntityGuiData data, @NotNull PanelSyncManager syncManager, @NotNull UISettings settings) {
        syncManager.registerSlotGroup("weapon_inventory", this.weaponInventory.getSlots());
        syncManager.bindPlayerInventory(data.getPlayer());
        syncManager.syncValue("rotation_locked", new BooleanSyncValue(this::isRotationLocked, this::setRotationLocked));
        return new ModularPanel("large_weapon_inventory").width(176).coverChildrenHeight().padding(7)
                .child(new CycleButtonWidget().syncHandler("rotation_locked").size(20).left(-29).top(0)
                        .stateBackground(false, GuiTextures.MC_BUTTON)
                        .stateBackground(true, GuiTextures.MC_BUTTON_PRESSED)
                        .stateHoverBackground(false, GuiTextures.MC_BUTTON_HOVERED)
                        .stateHoverBackground(true, GuiTextures.MC_BUTTON_HOVERED_PRESSED)
                        .stateOverlay(false, GuiTextures.UNLOCKED.asIcon().size(14))
                        .stateOverlay(true, GuiTextures.LOCKED.asIcon().size(14))
                        .addTooltip(0, IKey.lang("gui.prift.weapon.rotation_unlocked"))
                        .addTooltip(1, IKey.lang("gui.prift.weapon.rotation_locked")))
                .child(Flow.column().coverChildren().childPadding(4)
                        .child(IKey.str(this.getName()).asWidget().anchorLeft(0))
                        .child(SlotGroupWidget.builder().matrix("IIIII")
                                .key('I', index -> new ItemSlot().slot(
                                        new ModularSlot(this.weaponInventory, index).slotGroup("weapon_inventory")
                                ))
                                .build())
                        .child(IKey.lang("gui.prift.player_inventory").asWidget().anchorLeft(0).marginTop(8))
                        .child(SlotGroupWidget.playerInventory(false)));
    }

    @Override
    @NotNull
    public AnimationDataEntityNonLiving getAnimationData() {
        return this.animationData;
    }

    @Override
    public void initializeAnimationData(@NotNull AnimationDataEntityNonLiving animationData) {}
}
