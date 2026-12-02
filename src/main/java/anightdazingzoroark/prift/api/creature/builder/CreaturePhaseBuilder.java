package anightdazingzoroark.prift.api.creature.builder;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CreaturePhaseBuilder extends AbstractCreatureBuilder<CreaturePhaseBuilder> {
    @Nullable
    private String phaseName;
    private boolean hasDifferentTexture;
    private boolean hasDifferentModel;
    private boolean hasDifferentAnimations;

    public CreaturePhaseBuilder setPhaseName(@NotNull String name) {
        this.checkIfLocked();
        if (name.isBlank()) throw new IllegalArgumentException("A named phase cannot be blank");
        this.phaseName = name;
        return this;
    }

    @Nullable
    public String getPhaseName() {
        return this.phaseName;
    }

    public CreaturePhaseBuilder setHasDifferentTexture() {
        this.checkIfLocked();
        this.hasDifferentTexture = true;
        return this;
    }

    public boolean getHasDifferentTexture() {
        return this.hasDifferentTexture;
    }

    public CreaturePhaseBuilder setHasDifferentModel() {
        this.checkIfLocked();
        this.hasDifferentModel = true;
        return this;
    }

    public boolean getHasDifferentModel() {
        return this.hasDifferentModel;
    }

    public CreaturePhaseBuilder setHasDifferentAnimations() {
        this.checkIfLocked();
        this.hasDifferentAnimations = true;
        return this;
    }

    public boolean getHasDifferentAnimations() {
        return this.hasDifferentAnimations;
    }
}
