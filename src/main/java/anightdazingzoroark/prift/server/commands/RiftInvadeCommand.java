package anightdazingzoroark.prift.server.commands;

import anightdazingzoroark.prift.server.spawning.RiftInvasion;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;

public class RiftInvadeCommand extends CommandBase {
    @Override
    @NotNull
    public String getName() {
        return "priftinvade";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    @NotNull
    public String getUsage(@NotNull ICommandSender sender) {
        return "priftcommands.invade.usage";
    }

    @Override
    public void execute(@NotNull MinecraftServer server, @NotNull ICommandSender sender, String @NotNull [] args) throws CommandException {
        if (args.length != 0) throw new WrongUsageException(this.getUsage(sender));
        switch (RiftInvasion.start(server.getWorld(0))) {
            case STARTED -> { return; }
            case NO_INVADERS -> throw new CommandException("priftcommands.invade.no_invaders");
            case NO_PLAYERS -> throw new CommandException("priftcommands.invade.no_players");
            case SPAWN_FAILED -> throw new CommandException("priftcommands.invade.spawn_failed");
        }
    }
}
