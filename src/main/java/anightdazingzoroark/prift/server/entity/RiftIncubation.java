package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.server.item.RiftIncubationItem;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityLiving;
import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.api.drawable.IKey;
import anightdazingzoroark.prift.client.ui.widgets.IncubationPreview;
import com.cleanroommc.modularui.factory.EntityGuiData;
import com.cleanroommc.modularui.factory.EntityGuiFactory;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.layout.Flow;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class RiftIncubation extends EntityTameable implements IAnimatable<AnimationDataEntityLiving>, IGuiHolder<EntityGuiData> {
    private static final DataParameter<String> SPECIES = EntityDataManager.createKey(RiftIncubation.class, DataSerializers.STRING);
    private static final DataParameter<Integer> REMAINING = EntityDataManager.createKey(RiftIncubation.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> CONDITION = EntityDataManager.createKey(RiftIncubation.class, DataSerializers.VARINT);
    private final AnimationDataEntityLiving animationData = new AnimationDataEntityLiving(this);

    public RiftIncubation(@NotNull World world) {
        super(world);
        this.enablePersistence();
    }

    public RiftIncubation(@NotNull World world, @NotNull RiftCreatureBuilder species, @Nullable UUID owner) {
        this(world);
        this.dataManager.set(SPECIES, species.getName());
        this.setOwnerId(owner);
        int seconds = RiftGeneralConfig.creatures.quickEggHatch ? 5 : species.getBreeding().seconds();
        this.dataManager.set(REMAINING, seconds * 20);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(SPECIES, "");
        this.dataManager.register(REMAINING, 0);
        this.dataManager.register(CONDITION, Condition.HATCHING.ordinal());
    }

    @Nullable
    public RiftCreatureBuilder getSpecies() {
        return RiftCreatureRegistry.getCreatureBuilder(this.dataManager.get(SPECIES));
    }

    @Override
    @NotNull
    public String getName() {
        if (this.hasCustomName()) return this.getCustomNameTag();
        RiftCreatureBuilder species = this.getSpecies();
        if (species == null || species.getBreeding() == null) return super.getName();
        return RiftIncubationItem.getLocalizedName(species.getBreeding().method(), species.getName());
    }

    @NotNull
    public String getModelName() {
        RiftCreatureBuilder species = this.getSpecies();
        if (species == null || species.getBreeding() == null) return "egg";
        return switch (species.getBreeding().method()) {
            case EGG -> "egg";
            case SAC -> "sac";
            case PREGNANCY -> "embryo";
        };
    }

    @Override
    public void notifyDataManagerChange(@NotNull DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (SPECIES.equals(key) && this.getSpecies() != null) {
            Breeding breeding = this.getSpecies().getBreeding();
            if (breeding != null) {
                this.setSize(1f, breeding.method() == Breeding.Method.EGG ? 1.125f : 1f);
                this.setScale(1f);
            }
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.isEntityAlive()) return;
        RiftCreatureBuilder species = this.getSpecies();
        Breeding breeding = species == null ? null : species.getBreeding();
        if (breeding == null || breeding.method() == Breeding.Method.PREGNANCY) {
            if (!this.world.isRemote) this.setDead();
            return;
        }

        int remaining = this.dataManager.get(REMAINING);
        if (this.world.isRemote) {
            if (remaining > 0 && this.dataManager.get(CONDITION) == Condition.HATCHING.ordinal() && this.ticksExisted % 5 == 0) {
                double angle = this.rand.nextDouble(Math.TAU);
                double radius = this.width * breeding.scale() * 0.55D;
                this.world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY,
                        this.posX + Math.cos(angle) * radius,
                        this.posY + this.height * breeding.scale() * this.rand.nextDouble(0.2D, 1D),
                        this.posZ + Math.sin(angle) * radius,
                        0D, 0.02D, 0D);
            }
            return;
        }
        if (remaining > 0) {
            BlockPos pos = this.getPosition();
            Condition condition = Condition.HATCHING;
            if (breeding.method() == Breeding.Method.SAC) {
                if (this.world.getBlockState(pos).getMaterial() != Material.WATER) condition = Condition.DRY;
            }
            else if (!RiftGeneralConfig.creatures.quickEggHatch) {
                // A single snow layer has no collision height and shares the egg's block.
                Block support = this.world.getBlockState(pos).getBlock();
                if (support != Blocks.SNOW_LAYER) {
                    BlockPos below = new BlockPos(this.posX, Math.nextDown(this.getEntityBoundingBox().minY), this.posZ);
                    support = this.world.getBlockState(below).getBlock();
                }
                ResourceLocation blockId = support.getRegistryName();
                String supportId = blockId == null ? null : blockId.toString();
                if (breeding.requirement() instanceof Breeding.Habitat habitat) {
                    Breeding.Temperature surface = Breeding.Temperature.fromEnvironment(supportId, null);
                    boolean coldOrOcean = switch (this.world.getBiome(pos).getTempCategory()) {
                        case COLD, OCEAN -> true;
                        case MEDIUM, WARM -> false;
                    };
                    boolean wet = this.isInWater() || this.world.isRainingAt(pos);
                    if (!habitat.matches(coldOrOcean, pos.getY(), !this.world.canSeeSky(pos), wet, surface)) {
                        if (habitat == Breeding.Habitat.WARM_OR_MILD) condition = Condition.NEEDS_WARM_HABITAT;
                        else condition = Condition.NEEDS_COLD_HABITAT;
                    }
                }
                else if (breeding.requirement() instanceof Breeding.Temperature required) {
                    Breeding.Temperature actual = Breeding.Temperature.fromEnvironment(supportId, this.world.getBiome(pos).getTemperature(pos));
                    if (actual.compareTo(required) < 0) condition = Condition.TOO_COLD;
                    else if (actual.compareTo(required) > 0) condition = Condition.TOO_WARM;
                }
            }
            this.dataManager.set(CONDITION, condition.ordinal());
            if (condition != Condition.HATCHING) return;
            remaining--;
            this.dataManager.set(REMAINING, remaining);
        }
        if (remaining == 0 && RiftBreeding.deliver(this, species, this.getOwner() instanceof EntityPlayer owner ? owner : null)) {
            this.setDead();
        }
    }

    @Override
    public boolean processInteract(@NotNull EntityPlayer player, @NotNull EnumHand hand) {
        if (this.world.isRemote) return true;
        RiftCreatureBuilder species = this.getSpecies();
        if (species == null || species.getBreeding() == null || this.isDead) return false;
        if (!this.isOwner(player)) {
            player.sendStatusMessage(new TextComponentTranslation("breeding.not_owner"), false);
        }
        else if (player.isSneaking()) {
            ItemStack stack = RiftIncubationItem.stackFor(species);
            if (this.hasCustomName()) stack.setStackDisplayName(this.getCustomNameTag());
            if (player.capabilities.isCreativeMode || player.inventory.addItemStackToInventory(stack)) {
                this.setDead();
            }
        }
        else EntityGuiFactory.INSTANCE.open(player, this);
        return true;
    }

    @Override
    public boolean hitByEntity(@NotNull Entity entity) {
        if (!this.world.isRemote) this.setDead();
        return super.hitByEntity(entity);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    @Nullable
    public EntityAgeable createChild(@NotNull EntityAgeable other) {
        return null;
    }

    @Override
    public boolean isBreedingItem(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public void writeEntityToNBT(@NotNull NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setString("CreatureType", this.dataManager.get(SPECIES));
        tag.setInteger("HatchTime", this.dataManager.get(REMAINING));
    }

    @Override
    public void readEntityFromNBT(@NotNull NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.dataManager.set(SPECIES, tag.getString("CreatureType"));
        this.dataManager.set(REMAINING, tag.getInteger("HatchTime"));
    }

    @Override
    @NotNull
    public AnimationDataEntityLiving getAnimationData() {
        return this.animationData;
    }

    @Override
    public void initializeAnimationData(@NotNull AnimationDataEntityLiving data) {
        data.setScale(holder -> {
            RiftCreatureBuilder species = this.getSpecies();
            if (species == null || species.getBreeding() == null) return 1f;
            return species.getBreeding().scale();
        });
    }

    @Override
    @NotNull
    public ModularPanel buildUI(@NotNull EntityGuiData data, @NotNull PanelSyncManager syncManager, @NotNull UISettings settings) {
        settings.getRecipeViewerSettings().disable();
        return new ModularPanel("incubation").size(192, 152)
                .child(Flow.column().coverChildrenHeight().align(Alignment.Center).childPadding(12)
                        .child(IKey.dynamic(this::getName).asWidget())
                        .child(new IncubationPreview(this))
                        .child(IKey.dynamic(() -> {
                            int ticks = this.dataManager.get(REMAINING);
                            if (ticks == 0) return I18n.format("breeding.waiting");
                            Condition condition = Condition.values()[this.dataManager.get(CONDITION)];
                            return switch (condition) {
                                case TOO_COLD -> I18n.format("breeding.cold");
                                case TOO_WARM -> I18n.format("breeding.warm");
                                case DRY -> I18n.format("breeding.dry");
                                case NEEDS_WARM_HABITAT -> I18n.format("breeding.warm_habitat");
                                case NEEDS_COLD_HABITAT -> I18n.format("breeding.cold_habitat");
                                case HATCHING -> {
                                    int seconds = Math.ceilDiv(ticks, 20);
                                    yield I18n.format("breeding.hatch_time", "%d:%02d".formatted(seconds / 60, seconds % 60));
                                }
                            };
                        }).asWidget()));
    }

    private enum Condition {
        HATCHING, TOO_COLD, TOO_WARM, DRY, NEEDS_WARM_HABITAT, NEEDS_COLD_HABITAT
    }
}
