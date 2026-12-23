package anightdazingzoroark.prift.server.entity;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.server.entity.creature.info.CreatureAcquisitionInfo;
import anightdazingzoroark.prift.server.properties.PlayerCreatureBoxProperties;
import anightdazingzoroark.prift.server.properties.PlayerJournalProperties;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentTranslation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RiftBreeding {
    public static boolean hasRoom(@NotNull EntityPlayer owner) {
        PlayerCreatureBoxProperties boxes = PlayerCreatureBoxProperties.get(owner);
        if (boxes == null) return false;
        for (int i = 0; i < PlayerCreatureBoxProperties.BOX_COUNT; i++) {
            if (boxes.getBox(i).getFirstEmptySlot() >= 0) return true;
        }
        return false;
    }

    /**
     * Leave the parent or egg ready to retry if the owner is away or storage filled during incubation.
     * */
    public static boolean deliver(@NotNull Entity source, @NotNull RiftCreatureBuilder species, @Nullable EntityPlayer owner) {
        Breeding breeding = species.getBreeding();
        if (breeding == null || source.world.isRemote) return false;
        boolean birth = breeding.method() == Breeding.Method.PREGNANCY;
        if (owner == null || !hasRoom(owner)) return false;

        RiftCreature baby = RiftCreatureRegistry.createCreature(source.world, species.getName());
        baby.setLocationAndAngles(source.posX, source.posY + (birth ? 0D : 1D), source.posZ, source.world.rand.nextFloat() * 360f, 0f);
        baby.setAgeInTicks(0);
        baby.initializeStatsAndMoves();
        baby.setHealth(baby.getMaxHealth());
        baby.setStamina(baby.getMaxStamina());
        baby.setTamed(true);
        baby.setOwnerId(owner.getUniqueID());
        baby.enablePersistence();
        baby.setTameTargeting(RiftCreatureEnums.TameTargeting.PASSIVE);
        baby.setAcquisitionInfo(new CreatureAcquisitionInfo(
                birth ? CreatureAcquisitionInfo.AcquisitionMethod.BORN : CreatureAcquisitionInfo.AcquisitionMethod.HATCHED,
                System.currentTimeMillis() / 1000L));
        if (!PlayerCreatureBoxProperties.addTamedCreature(owner, baby)) return false;
        owner.sendStatusMessage(new TextComponentTranslation("breeding." + breeding.method().name().toLowerCase()
                + ".box", new TextComponentTranslation("entity." + species.getName() + ".name")), false);
        PlayerJournalProperties journal = PlayerJournalProperties.get(owner);
        if (journal != null) journal.discover(species.getName(), true);
        return true;
    }
}
