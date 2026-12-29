package anightdazingzoroark.prift.server.properties;

import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.server.entity.creature.CreatureNBT;
import anightdazingzoroark.prift.server.entity.creature.CreatureStorage;
import anightdazingzoroark.prift.server.entity.creature.CreatureStorageTransfer;
import anightdazingzoroark.prift.server.entity.creature.CreatureStorageTransfer.Slot;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.server.entity.creature.IRiftCreature;
import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.AbstractEntityProperties;
import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.RiftLibProperty;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.IntegerPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.ObjectPropertyValue;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlayerPartyProperties extends AbstractEntityProperties<EntityPlayer> {
    public static final String PROPERTY_NAME = "PlayerParty";
    public static final String STORAGE_IDENTIFIER = "Creatures";
    public static final int MAX_SIZE = 6;

    public PlayerPartyProperties(@NotNull String propertyName, @NotNull EntityPlayer entityHolder) {
        super(propertyName, entityHolder);
    }

    @Nullable
    public static PlayerPartyProperties get(@Nullable EntityPlayer player) {
        if (player == null) return null;
        return RiftLibProperty.getProperty(PROPERTY_NAME, player);
    }

    @Override
    protected void registerDefaults(@NotNull EntityPlayer entity) {
        this.register(new ObjectPropertyValue<>(
                STORAGE_IDENTIFIER, new CreatureStorage(STORAGE_IDENTIFIER, MAX_SIZE), CreatureStorage.class,
                CreatureStorage::getAsNBT,
                nbtBase -> {
                    CreatureStorage creatureStorage = new CreatureStorage(STORAGE_IDENTIFIER, MAX_SIZE);
                    if (nbtBase instanceof NBTTagCompound nbtTagCompound) creatureStorage.readFromNBT(nbtTagCompound);
                    return creatureStorage;
                }
        ));
        this.register(new IntegerPropertyValue("SelectedPosition", 0));
    }

    @Override
    public void onTickProperty() {
        //tick inactive party members to regenerate stamina, recharge movement cooldowns
        //and tick down move cooldowns
        if (this.getEntityHolder().world.isRemote) return;

        CreatureStorage creatureStorage = this.getCreatureStorage();
        boolean syncStamina = false;
        for (int index = 0; index < creatureStorage.getSize(); index++) {
            CreatureNBT storedCreature = creatureStorage.getCreature(index);
            if (storedCreature.nbtTagCompound().isEmpty()) continue;

            if (storedCreature.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.PARTY_INACTIVE
                    && storedCreature.advanceInactiveTicks(1L)
            ) {
                syncStamina |= storedCreature.shouldSyncStamina(this.getEntityHolder().ticksExisted);
            }
        }
        if (syncStamina) this.syncToClientMultiple(creatureStorage.getIdentifier());
    }

    @NotNull
    public CreatureStorage getCreatureStorage() {
        return this.get(STORAGE_IDENTIFIER);
    }

    public boolean addPartyMember(@NotNull RiftCreature creature) {
        if (this.getEntityHolder().world.isRemote) return false;
        if (CreatureStorageTransfer.checkDestination(STORAGE_IDENTIFIER, creature.isBaby(), creature.getPregnancyTicks())
                != CreatureStorageTransfer.Result.SUCCESS) return false;

        CreatureStorage creatureStorage = this.getCreatureStorage();
        int index = creatureStorage.getFirstEmptySlot();
        if (index < 0) return false;
        creature.setDeploymentType(RiftCreatureEnums.CreatureDeployment.PARTY);
        this.storeCreatureAt(index, creature);
        return true;
    }

    public void updatePartyMember(@NotNull RiftCreature creature) {
        if (this.getEntityHolder().world.isRemote) return;

        CreatureStorage creatureStorage = this.getCreatureStorage();
        for (int index = 0; index < creatureStorage.getSize(); index++) {
            CreatureNBT storedCreature = creatureStorage.getCreature(index);
            if (storedCreature.nbtTagCompound().isEmpty() || !storedCreature.getUniqueID().equals(creature.getUniqueID())) continue;

            this.storeCreatureAt(index, creature);
            return;
        }
    }

    public int getSelectedPosition() {
        return this.get("SelectedPosition");
    }

    public void selectPreviousPartyMember() {
        int selectedPosition = this.getSelectedPosition();
        this.set("SelectedPosition", selectedPosition > 0 ? selectedPosition - 1 : MAX_SIZE - 1);
    }

    public void selectNextPartyMember() {
        int selectedPosition = this.getSelectedPosition();
        this.set("SelectedPosition", selectedPosition + 1 < MAX_SIZE ? selectedPosition + 1 : 0);
    }

    public void toggleSelectedPartyMember() {
        this.togglePartyMember(this.getSelectedPosition());
    }

    public void togglePartyMember(int selectedPosition) {
        if (this.getEntityHolder().world.isRemote) return;
        if (selectedPosition < 0 || selectedPosition >= MAX_SIZE) return;
        CreatureNBT storedCreature = this.getCreatureStorage().getCreature(selectedPosition);
        if (storedCreature.nbtTagCompound().isEmpty() || !storedCreature.isOwner(this.getEntityHolder())) return;

        if (storedCreature.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.PARTY) {
            if (this.dismissPartyMember(selectedPosition)) {
                this.set(STORAGE_IDENTIFIER, this.getCreatureStorage());
                this.getEntityHolder().sendStatusMessage(new TextComponentTranslation("party.warning.dismiss_success"), false);
            }
            return;
        }

        if (storedCreature.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.PARTY_INACTIVE || storedCreature.getHealth() <= 0f) {
            if (storedCreature.getHealth() <= 0f) {
                this.getEntityHolder().sendStatusMessage(new TextComponentTranslation("party.warning.cannot_summon_dead"), false);
            }
            return;
        }

        if (storedCreature.hasPlatformInOtherDimension(this.getEntityHolder().dimension)) {
            this.getEntityHolder().sendStatusMessage(new TextComponentTranslation("party.warning.platform_other_dimension"), false);
            return;
        }

        if (!this.canSummonAtCurrentPosition()) {
            this.getEntityHolder().sendStatusMessage(new TextComponentTranslation("party.warning.cannot_summon"), false);
            return;
        }

        storedCreature.setDeploymentType(RiftCreatureEnums.CreatureDeployment.PARTY);
        RiftCreature creature = RiftCreatureRegistry.createCreature(
                this.getEntityHolder().world, storedCreature.getCreatureType().getName()
        );
        creature.readFromNBT(storedCreature.nbtTagCompound().copy());
        creature.setPosition(this.getEntityHolder().posX, this.getEntityHolder().posY, this.getEntityHolder().posZ);
        if (!this.getEntityHolder().world.spawnEntity(creature)) {
            storedCreature.setDeploymentType(RiftCreatureEnums.CreatureDeployment.PARTY_INACTIVE);
            this.getEntityHolder().sendStatusMessage(new TextComponentTranslation("party.warning.cannot_summon"), false);
            return;
        }

        this.storeCreatureAt(selectedPosition, creature);
        if (creature.getRideOnSummon() && creature.canBeRidden() && creature.isSaddled() && !creature.getIsSleeping()) {
            this.getEntityHolder().startRiding(creature);
        }
        this.getEntityHolder().sendStatusMessage(new TextComponentTranslation("party.warning.summon_success"), false);
    }

    public boolean canSummonAtCurrentPosition() {
        BlockPos positionBelowPlayer = this.getEntityHolder().getPosition().down();
        Material materialBelowPlayer = this.getEntityHolder().world.getBlockState(positionBelowPlayer).getMaterial();
        return (materialBelowPlayer != Material.AIR || this.getEntityHolder().isRiding())
                && materialBelowPlayer != Material.LAVA;
    }

    public boolean canTeleportPartyMember(@NotNull CreatureNBT member) {
        EntityPlayer player = this.getEntityHolder();
        return member.isOwner(player) && member.getDeploymentType() == RiftCreatureEnums.CreatureDeployment.PARTY
                && member.getHealth() > 0f && this.canSummonAtCurrentPosition()
                && (!player.isRiding() || !member.getUniqueID().equals(player.getRidingEntity().getUniqueID()));
    }

    public void teleportPartyMember(int position) {
        EntityPlayer player = this.getEntityHolder();
        if (!(player.world instanceof WorldServer world) || position < 0 || position >= MAX_SIZE) return;
        CreatureNBT member = this.getCreatureStorage().getCreature(position);
        if (member.nbtTagCompound().isEmpty()) return;
        if (!this.canTeleportPartyMember(member)
                || !(world.getEntityFromUuid(member.getUniqueID()) instanceof RiftCreature creature)
                || !creature.isEntityAlive() || !creature.isTamed() || !creature.isOwner(player)
                || creature.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.PARTY
                || creature.isBeingRidden() || creature.isRiding()) {
            player.sendStatusMessage(new TextComponentTranslation("party.warning.cannot_teleport"), false);
            return;
        }

        creature.getNavigator().clearPath();
        creature.setPositionAndUpdate(player.posX, player.posY, player.posZ);
        creature.fallDistance = 0f;
    }

    public void swapPartyMembers(int firstPosition, int secondPosition) {
        if (this.getEntityHolder().world.isRemote) return;
        if (firstPosition < 0 || firstPosition >= MAX_SIZE || secondPosition < 0 || secondPosition >= MAX_SIZE) return;
        if (firstPosition == secondPosition) return;

        CreatureStorage creatureStorage = this.getCreatureStorage();
        CreatureNBT firstCreature = creatureStorage.getCreature(firstPosition);
        CreatureNBT secondCreature = creatureStorage.getCreature(secondPosition);
        if (firstCreature.nbtTagCompound().isEmpty()) {
            if (secondCreature.nbtTagCompound().isEmpty()) return;
            CreatureStorageTransfer.swap(
                    this.getEntityHolder(), Slot.party(secondPosition), Slot.party(firstPosition),
                    secondCreature.getUniqueID(), null, false
            );
        }
        else {
            CreatureStorageTransfer.swap(
                    this.getEntityHolder(), Slot.party(firstPosition), Slot.party(secondPosition),
                    firstCreature.getUniqueID(), secondCreature.nbtTagCompound().isEmpty() ? null : secondCreature.getUniqueID(), false
            );
        }
    }

    public void savePartyMember(int index, @NotNull IRiftCreature creature) {
        if (this.getEntityHolder().world.isRemote || index < 0 || index >= MAX_SIZE) return;
        CreatureNBT currentCreature = this.getCreatureStorage().getCreature(index);
        if (currentCreature.nbtTagCompound().isEmpty() || !currentCreature.getUniqueID().equals(creature.getUniqueID())) return;
        if (!creature.isOwner(this.getEntityHolder())) return;

        if (creature instanceof RiftCreature deployedCreature) {
            this.storeCreatureAt(index, deployedCreature);
            return;
        }
        if (creature instanceof CreatureNBT storedCreature) {
            CreatureStorage creatureStorage = this.getCreatureStorage();
            creatureStorage.setCreature(index, storedCreature);
            this.set(creatureStorage.getIdentifier(), creatureStorage);
        }
    }

    private void storeCreatureAt(int index, @NotNull RiftCreature creature) {
        this.storeCreatureAt(index, creature, true);
    }

    private void storeCreatureAt(int index, @NotNull RiftCreature creature, boolean sync) {
        NBTTagCompound snapshot = new NBTTagCompound();
        creature.writeToNBT(snapshot);
        CreatureStorage storage = this.getCreatureStorage();
        storage.setCreature(index, new CreatureNBT(snapshot));
        if (sync) this.set(STORAGE_IDENTIFIER, storage);
    }

    public void dismissDeployedMembers(boolean sync) {
        if (this.getEntityHolder().world.isRemote) return;
        boolean changed = false;
        for (int index = 0; index < this.getCreatureStorage().getSize(); index++) {
            changed |= this.dismissPartyMember(index);
        }
        if (changed && sync) this.set(STORAGE_IDENTIFIER, this.getCreatureStorage());
    }

    private boolean dismissPartyMember(int index) {
        EntityPlayer player = this.getEntityHolder();
        CreatureStorage storage = this.getCreatureStorage();
        CreatureNBT member = storage.getCreature(index);
        if (member.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.PARTY || !member.isOwner(player)) return false;

        MinecraftServer server = player.getServer();
        if (server == null) return false;
        Entity entity = server.getEntityFromUuid(member.getUniqueID());
        if (entity == null) {
            NBTTagList position = member.nbtTagCompound().getTagList("Pos", 6);
            if (position.tagCount() == 3 && member.nbtTagCompound().hasKey("Dimension")) {
                WorldServer world = server.getWorld(member.nbtTagCompound().getInteger("Dimension"));
                if (world != null) {
                    int x = MathHelper.floor(position.getDoubleAt(0)) >> 4;
                    int z = MathHelper.floor(position.getDoubleAt(2)) >> 4;
                    ChunkProviderServer chunks = world.getChunkProvider();
                    if (!chunks.chunkExists(x, z)) {
                        Chunk loaded = chunks.loadChunk(x, z);
                        if (loaded != null) chunks.queueUnload(loaded);
                    }
                    entity = world.getEntityFromUuid(member.getUniqueID());
                }
            }
        }
        if (entity == null) {
            member.setDeploymentType(RiftCreatureEnums.CreatureDeployment.PARTY_INACTIVE);
            return true;
        }
        if (!(entity instanceof RiftCreature creature) || !player.getUniqueID().equals(creature.getOwnerId())
                || creature.getDeploymentType() != RiftCreatureEnums.CreatureDeployment.PARTY) return false;

        creature.removePassengers();
        creature.dismountRidingEntity();
        creature.setDeploymentType(RiftCreatureEnums.CreatureDeployment.PARTY_INACTIVE);
        this.storeCreatureAt(index, creature, false);
        creature.setDead();
        return true;
    }
}
