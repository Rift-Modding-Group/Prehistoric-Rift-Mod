package anightdazingzoroark.prift.server.entity.ai;

import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import net.minecraft.entity.player.EntityPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public enum IdleAiRate {
    FULL(1),
    REDUCED(2),
    INFREQUENT(4),
    MINIMAL(16);

    private static final int TASK_PERIOD = 3;
    private final int multiplier;

    IdleAiRate(int multiplier) {
        this.multiplier = multiplier;
    }

    @NotNull
    public static IdleAiRate forPlayers(@NotNull RiftCreature creature, @NotNull List<EntityPlayer> players) {
        IdleAiRate rate = MINIMAL;
        for (EntityPlayer player : players) {
            if (!player.isEntityAlive() || player.isSpectator()) continue;
            double distanceSq = creature.getDistanceSq(player);
            if (distanceSq <= 32D * 32D) return FULL;
            if (distanceSq <= 64D * 64D) rate = REDUCED;
            else if (distanceSq <= 96D * 96D && rate == MINIMAL) rate = INFREQUENT;
        }
        return rate;
    }

    // Vanilla considers new tasks every three ticks. Keep a whole scheduling window
    // open so every creature can run regardless of its task scheduler's phase.
    public boolean allowsTask(long tick, int entityId, int baseInterval) {
        return this == FULL || Math.floorMod(tick + entityId, baseInterval * this.multiplier) < TASK_PERIOD;
    }

    public boolean allowsTick(long tick, int entityId, int baseInterval) {
        return this == FULL || Math.floorMod(tick + entityId, baseInterval * this.multiplier) == 0;
    }
}
