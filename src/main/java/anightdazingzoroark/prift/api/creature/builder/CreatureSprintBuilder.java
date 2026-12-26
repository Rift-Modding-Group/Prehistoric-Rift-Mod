package anightdazingzoroark.prift.api.creature.builder;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.util.TriConsumer;
import net.minecraft.util.math.RayTraceResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sprint settings for AI and ridden movement.
 * */
public class CreatureSprintBuilder {
    protected boolean locked;
    private int sprintBasePower = 10;
    private int maxSprintTicks = 60;
    private boolean canTurnWhileSprinting;
    private boolean breakBlocksOnSprint = true;
    @Nullable
    private TriConsumer<ICreature, Integer, RayTraceResult> onSprintHitEffect;
    private int sprintCooldown = 300;

    /**
     * Sets sprint attack power. Defaults to 10.
     * */
    @NotNull
    public CreatureSprintBuilder setSprintBasePower(int sprintBasePower) {
        this.checkIfLocked();

        this.sprintBasePower = sprintBasePower;
        return this;
    }

    public int getSprintBasePower() {
        return this.sprintBasePower;
    }

    /**
     * Sets the time limit for AI and ridden sprints. Defaults to 60 ticks.
     * */
    @NotNull
    public CreatureSprintBuilder setMaxSprintTicks(int ticks) {
        this.checkIfLocked();
        if (ticks < 1) throw new IllegalArgumentException("Sprint duration must be positive");
        this.maxSprintTicks = ticks;
        return this;
    }

    public int getMaxSprintTicks() {
        return this.maxSprintTicks;
    }

    /**
     * Controls automatic block breaking during sprints. Custom impact effects still run.
     * */
    @NotNull
    public CreatureSprintBuilder setBreakBlocksOnSprint(boolean value) {
        this.checkIfLocked();
        this.breakBlocksOnSprint = value;
        return this;
    }

    public boolean getBreakBlocksOnSprint() {
        return this.breakBlocksOnSprint;
    }

    /**
     * Runs on the server once per living target after damage and knockback, and once
     * per continuous solid block contact. Receives the creature, elapsed sprint ticks
     * including the impact tick, and the hit result.
     */
    @NotNull
    public CreatureSprintBuilder setOnSprintHitEffect(@NotNull TriConsumer<ICreature, Integer, RayTraceResult> effect) {
        this.checkIfLocked();
        this.onSprintHitEffect = effect;
        return this;
    }

    @Nullable
    public TriConsumer<ICreature, Integer, RayTraceResult> getOnSprintHitEffect() {
        return this.onSprintHitEffect;
    }

    /**
     * Sets the full sprint cooldown. Defaults to 300 ticks (15 seconds).
     * */
    @NotNull
    public CreatureSprintBuilder setSprintCooldown(int sprintCooldown) {
        this.checkIfLocked();

        this.sprintCooldown = sprintCooldown;
        return this;
    }

    public int getSprintCooldown() {
        return this.sprintCooldown;
    }

    /**
     * Allows the controlling rider to steer during a sprint. AI sprints keep their initial heading.
     * */
    @NotNull
    public CreatureSprintBuilder setCanTurnWhileSprinting() {
        this.checkIfLocked();
        this.canTurnWhileSprinting = true;
        return this;
    }

    public boolean getCanTurnWhileSprinting() {
        return this.canTurnWhileSprinting;
    }

    private void checkIfLocked() {
        if (this.locked) throw new IllegalCallerException("Sprint settings cannot be changed after the creature is created!");
    }
}
