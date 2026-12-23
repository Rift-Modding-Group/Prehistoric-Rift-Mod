package anightdazingzoroark.prift.server.commands;

import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.server.properties.PlayerJournalProperties;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RiftJournalCommand extends CommandBase {
    @Override
    @NotNull
    public String getName() {
        return "priftjournal";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    @NotNull
    public String getUsage(@NotNull ICommandSender sender) {
        return "priftcommands.journal.usage";
    }

    @Override
    public void execute(@NotNull MinecraftServer server, @NotNull ICommandSender sender, String @NotNull [] args) throws CommandException {
        if (args.length < 2 || args.length > 3) throw new WrongUsageException(this.getUsage(sender));
        EntityPlayerMP target = getPlayer(server, sender, args[0]);
        PlayerJournalProperties journal = PlayerJournalProperties.get(target);
        if (journal == null) throw new CommandException("priftcommands.journal.unavailable", target.getDisplayName());

        if (args.length == 2) {
            switch (args[1]) {
                case "clearall" -> {
                    journal.setEntries(new NBTTagCompound());
                    notifyCommandListener(sender, this, "priftcommands.journal.clear_all_success", target.getDisplayName());
                }
                case "unlockall" -> {
                    NBTTagCompound entries = journal.getEntries();
                    RiftCreatureRegistry.getCreatureNames().stream()
                            .filter(name -> !name.equals(RiftCreatureRegistry.PLACEHOLDER_CREATURE))
                            .forEach(name -> entries.setBoolean(name, true));
                    journal.setEntries(entries);
                    notifyCommandListener(sender, this, "priftcommands.journal.add_all_success", target.getDisplayName());
                }
                case "unlock" -> throw new WrongUsageException("priftcommands.journal.unlock_entry_blank");
                case "clear" -> throw new WrongUsageException("priftcommands.journal.clear_entry_blank");
                default -> throw new WrongUsageException(this.getUsage(sender));
            }
            return;
        }

        if (!args[1].equals("unlock") && !args[1].equals("clear")) throw new WrongUsageException(this.getUsage(sender));
        String creature = args[2].toLowerCase();
        if (creature.equals(RiftCreatureRegistry.PLACEHOLDER_CREATURE) || !RiftCreatureRegistry.hasCreatureBuilder(creature)) {
            throw new CommandException("priftcommands.journal.invalid_entry", args[2]);
        }
        TextComponentTranslation creatureName = new TextComponentTranslation("entity." + creature + ".name");
        if (args[1].equals("unlock")) {
            if (journal.hasUnlocked(creature)) throw new CommandException("priftcommands.journal.entry_already_exists", creatureName, target.getDisplayName());
            journal.discover(creature, true);
            notifyCommandListener(sender, this, "priftcommands.journal.add_success", creatureName, target.getDisplayName());
        }
        else {
            if (!journal.hasDiscovered(creature)) throw new CommandException("priftcommands.journal.entry_already_cleared", creatureName, target.getDisplayName());
            NBTTagCompound entries = journal.getEntries();
            entries.removeTag(creature);
            journal.setEntries(entries);
            notifyCommandListener(sender, this, "priftcommands.journal.clear_success", creatureName, target.getDisplayName());
        }
    }

    @Override
    @NotNull
    public List<String> getTabCompletions(@NotNull MinecraftServer server, @NotNull ICommandSender sender,
                                          String @NotNull [] args, @Nullable BlockPos targetPosition) {
        if (args.length == 1) {
            List<String> targets = new ArrayList<>(List.of(server.getOnlinePlayerNames()));
            Collections.addAll(targets, "@p", "@r", "@a", "@s");
            return getListOfStringsMatchingLastWord(args, targets);
        }
        if (args.length == 2) return getListOfStringsMatchingLastWord(args, "unlock", "clear", "unlockall", "clearall");
        if (args.length == 3 && (args[1].equals("unlock") || args[1].equals("clear"))) {
            return getListOfStringsMatchingLastWord(args, RiftCreatureRegistry.getCreatureNames().stream()
                    .filter(name -> !name.equals(RiftCreatureRegistry.PLACEHOLDER_CREATURE)).toList());
        }
        return List.of();
    }

    @Override
    public boolean isUsernameIndex(String @NotNull [] args, int index) {
        return index == 0;
    }
}
