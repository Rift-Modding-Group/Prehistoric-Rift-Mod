package anightdazingzoroark.prift.server.properties;

import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.AbstractEntityProperties;
import anightdazingzoroark.riftlib.nbtStorageUser.propertySystem.RiftLibProperty;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.ObjectPropertyValue;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlayerJournalProperties extends AbstractEntityProperties<EntityPlayer> {
    public static final String PROPERTY_NAME = "PlayerJournal";
    private static final String ENTRIES = "Entries";

    public PlayerJournalProperties(@NotNull String name, @NotNull EntityPlayer player) {
        super(name, player);
    }

    @Nullable
    public static PlayerJournalProperties get(@Nullable EntityPlayer player) {
        return player == null ? null : RiftLibProperty.getProperty(PROPERTY_NAME, player);
    }

    @Override
    protected void registerDefaults(@NotNull EntityPlayer player) {
        this.register(new ObjectPropertyValue<>(ENTRIES, new NBTTagCompound(), NBTTagCompound.class,
                NBTTagCompound::copy, tag -> tag instanceof NBTTagCompound compound ? compound.copy() : new NBTTagCompound()));
    }

    @Override
    public void onTickProperty() {
    }

    @NotNull
    public NBTTagCompound getEntries() {
        NBTTagCompound entries = this.get(ENTRIES);
        return entries.copy();
    }

    public void setEntries(@NotNull NBTTagCompound entries) {
        if (!this.getEntityHolder().world.isRemote) this.set(ENTRIES, entries.copy());
    }

    public boolean hasDiscovered(@NotNull String creature) {
        NBTTagCompound entries = this.get(ENTRIES);
        return entries.hasKey(creature);
    }

    public boolean hasUnlocked(@NotNull String creature) {
        NBTTagCompound entries = this.get(ENTRIES);
        return entries.getBoolean(creature);
    }

    public void discover(@NotNull String creature, boolean unlocked) {
        if (this.getEntityHolder().world.isRemote) return;
        NBTTagCompound entries = this.get(ENTRIES);
        if (entries.hasKey(creature) && (entries.getBoolean(creature) || !unlocked)) return;
        entries = entries.copy();
        entries.setBoolean(creature, unlocked);
        this.set(ENTRIES, entries);
    }
}
