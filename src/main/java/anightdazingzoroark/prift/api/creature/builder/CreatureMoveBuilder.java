package anightdazingzoroark.prift.api.creature.builder;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.util.TriConsumer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

public class CreatureMoveBuilder {
    //extremely important
    protected boolean locked;

    //all the following variables are required and must not be null, validated in isValid()
    private MoveType moveType;
    private BiConsumer<ICreature, EntityLivingBase> onMoveBeginEffect;

    //the following can be left alone
    @NotNull
    private Function<ICreature, Boolean> canUse = creature -> true;
    @Nullable
    private String unusableMessage;
    private int movePower;
    private BiFunction<ICreature, Entity, Double> movePowerMultiplier;
    private Function<ICreature, Integer> moveCooldown; //An explicit cooldown takes precedence over charge-based timing.
    private float staminaCost;
    private float staminaDrainPerSecond;
    private CreatureMoveChargeupBuilder moveChargeupBuilder;
    private boolean requireFindTargetToUse;
    private boolean makesContact;
    private boolean useLookBasedFacing;
    @NotNull
    private Element element = Element.NEUTRAL;
    @Nullable
    private Function<ICreature, Element> elementProvider;
    private int elementEffectStrength;
    private Consumer<ICreature> onMoveHitEffect;
    @Nullable
    private BiConsumer<ICreature, Entity> whileMoveUseEffect;
    @Nullable
    private TriConsumer<ICreature, Entity, Double> onTargetHitEffect;
    @Nullable
    private BiConsumer<ICreature, BlockPos> onBlockHitEffect;
    @Nullable
    private Consumer<ICreature> onMoveEndEffect;
    private boolean useCanStopMovement;
    private boolean preventMovement;
    private boolean phaseTransition;
    @Nullable
    private RiddenAimingType riddenAimingType;
    @NotNull
    private RiddenCrosshairType riddenCrosshairType = RiddenCrosshairType.POINT;
    @Nullable
    private String riddenAimLocator;
    private double riddenAimDistance;
    private double riddenHorizontalRange;
    @NotNull
    private Function<ICreature, float[]> riddenPitchBounds = creature -> new float[]{-15f, 15f};

    /**
     * This locks this object so that when accessing any instances of this, it can never be modified ever
     * */
    public void lock() {
        if (this.moveChargeupBuilder != null) this.moveChargeupBuilder.lock();
        this.locked = true;
    }

    /**
     * Set a condition that must pass before AI or riders can start this move.
     * */
    @NotNull
    public CreatureMoveBuilder setCanUse(@NotNull Function<ICreature, Boolean> canUse) {
        return this.setCanUse(canUse, null);
    }

    @NotNull
    public CreatureMoveBuilder setCanUse(@NotNull Function<ICreature, Boolean> canUse, @Nullable String unusableMessage) {
        this.checkIfLocked();
        this.canUse = canUse;
        this.unusableMessage = unusableMessage;
        return this;
    }

    @NotNull
    public Function<ICreature, Boolean> getCanUse() {
        return this.canUse;
    }

    @Nullable
    public String getUnusableMessage() {
        return this.unusableMessage;
    }

    /**
     * Set the base power of a move.
     * This is involved in damage calculation in addition to the users attack stats.
     * Is completely ignored if the move is a status move.
     * */
    public CreatureMoveBuilder setBasePower(int value) {
        this.checkIfLocked();

        this.movePower = value;
        return this;
    }

    public int getBasePower() {
        return this.movePower;
    }

    /**
     * Set a multiplier for the base power of the move based on some external factors
     * */
    public CreatureMoveBuilder setMovePowerMultiplier(@NotNull BiFunction<ICreature, Entity, Double> value) {
        this.movePowerMultiplier = value;
        return this;
    }

    @Nullable
    public BiFunction<ICreature, Entity, Double> getMovePowerMultiplier() {
        return this.movePowerMultiplier;
    }

    /**
     * Set a fixed cooldown in ticks, overriding charge-based cooldown timing when present.
     * */
    public CreatureMoveBuilder setCooldown(int value) {
        this.checkIfLocked();

        this.moveCooldown = creature -> value;
        return this;
    }

    public CreatureMoveBuilder setCooldown(@NotNull Function<ICreature, Integer> value) {
        this.checkIfLocked();

        this.moveCooldown = value;
        return this;
    }

    @Nullable
    public Function<ICreature, Integer> getMoveCooldown() {
        return this.moveCooldown;
    }

    /**
     * How much stamina (in percentage of the creature's max stamina) this move uses
     * */
    public CreatureMoveBuilder setStaminaCost(float value) {
        this.checkIfLocked();
        if (value < 0f || value > 1f) {
            throw new IllegalArgumentException("Stamina cost must be a percentage between 0 and 1!");
        }

        this.staminaCost = value;
        return this;
    }

    public float getStaminaCost() {
        return this.staminaCost;
    }

    /**
     * How much stamina (in percentage of the creature's max stamina) this move uses
     * when releasing. Mostly for moves with a chargeup feature.
     * */
    public CreatureMoveBuilder setStaminaDrainPerSecond(float value) {
        this.checkIfLocked();
        if (value < 0f || value > 1f) {
            throw new IllegalArgumentException("Stamina drain must be a percentage between 0 and 1!");
        }

        this.staminaDrainPerSecond = value;
        return this;
    }

    public float getStaminaDrainPerSecond() {
        return this.staminaDrainPerSecond;
    }

    /**
     * Set the chargeup information for this move
     * */
    public CreatureMoveBuilder setMoveChargeupBuilder(@NotNull CreatureMoveChargeupBuilder moveChargeupBuilder) {
        this.checkIfLocked();

        this.moveChargeupBuilder = moveChargeupBuilder;
        return this;
    }

    @Nullable
    public CreatureMoveChargeupBuilder getMoveChargeupBuilder() {
        return this.moveChargeupBuilder;
    }

    /**
     * Set that this move will be used only if the creature has encountered a target
     * */
    public CreatureMoveBuilder setRequireFindTargetToUse() {
        this.checkIfLocked();

        this.requireFindTargetToUse = true;
        return this;
    }

    public boolean getRequireFindTargetToUse() {
        return this.requireFindTargetToUse;
    }

    /**
     * Not all physical moves make contact and not all elemental moves are ranged,
     * so this one is to be used to define whether or not a move makes contact with the target
     * */
    public CreatureMoveBuilder setMakesContact() {
        this.checkIfLocked();

        this.makesContact = true;
        return this;
    }

    public boolean getMakesContact() {
        return this.makesContact;
    }

    /**
     * Keep the user stationary throughout this move, including charge-up and recovery.
     * */
    public CreatureMoveBuilder setPreventMovement() {
        this.checkIfLocked();
        this.preventMovement = true;
        return this;
    }

    public boolean getPreventMovement() {
        return this.preventMovement;
    }

    /**
     * The move ends in the idle pose of the destination phase.
     * */
    @NotNull
    public CreatureMoveBuilder setPhaseTransition() {
        this.checkIfLocked();
        this.phaseTransition = true;
        return this;
    }

    public boolean getPhaseTransition() {
        return this.phaseTransition;
    }

    /**
     * Face the target at move start, accounting for the look yaw retained by the animation.
     * */
    @NotNull
    public CreatureMoveBuilder setUseLookBasedFacing() {
        this.checkIfLocked();
        this.useLookBasedFacing = true;
        return this;
    }

    public boolean getUseLookBasedFacing() {
        return this.useLookBasedFacing;
    }

    /**
     * Controls how this move behaves while its rider holds the use-item button.
     * */
    public CreatureMoveBuilder setRiddenAimingType(@NotNull RiddenAimingType riddenAimingType) {
        this.checkIfLocked();

        this.riddenAimingType = riddenAimingType;
        return this;
    }

    @Nullable
    public RiddenAimingType getRiddenAimingType() {
        return this.riddenAimingType;
    }

    /**
     * set move type of move
     * */
    public CreatureMoveBuilder setMoveType(@NotNull MoveType moveType) {
        this.checkIfLocked();
        this.moveType = moveType;
        return this;
    }

    public MoveType getMoveType() {
        return this.moveType;
    }

    public CreatureMoveBuilder setElement(@NotNull Element element) {
        this.checkIfLocked();
        this.element = element;
        this.elementProvider = null;
        return this;
    }

    /**
     * Resolve the element for a particular user without mutating the registered move.
     * */
    @NotNull
    public CreatureMoveBuilder setElement(@NotNull Function<ICreature, Element> elementProvider) {
        this.checkIfLocked();
        this.elementProvider = elementProvider;
        return this;
    }

    @NotNull
    public Element getElement() {
        return this.element;
    }

    @Nullable
    public Function<ICreature, Element> getElementProvider() {
        return this.elementProvider;
    }

    /**
     * Set what will happen when the creature starts using the move
     * */
    public CreatureMoveBuilder setOnMoveBeginEffect(@NotNull BiConsumer<ICreature, EntityLivingBase> onMoveBeginEffect) {
        this.checkIfLocked();

        this.onMoveBeginEffect = onMoveBeginEffect;
        return this;
    }

    public BiConsumer<ICreature, EntityLivingBase> getOnMoveBeginEffect() {
        return this.onMoveBeginEffect;
    }

    /**
     * Set what will happen when the move's animation reaches the "hit" phase
     * */
    public CreatureMoveBuilder setOnMoveHitEffect(@NotNull Consumer<ICreature> onMoveHitEffect) {
        this.checkIfLocked();

        this.onMoveHitEffect = onMoveHitEffect;
        return this;
    }

    public Consumer<ICreature> getOnMoveHitEffect() {
        return this.onMoveHitEffect;
    }

    /**
     * Add additional effects for what will happen when the move ends.
     * */
    public CreatureMoveBuilder setOnMoveEndEffect(@NotNull Consumer<ICreature> onMoveEnd) {
        this.checkIfLocked();

        this.onMoveEndEffect = onMoveEnd;
        return this;
    }

    @Nullable
    public Consumer<ICreature> getOnMoveEndEffect() {
        return this.onMoveEndEffect;
    }

    /**
     * Set what will happen exclusively while the move is being used, start to end
     * */
    public CreatureMoveBuilder setWhileMoveUseEffect(@NotNull BiConsumer<ICreature, Entity> whileMoveUseEffect) {
        this.checkIfLocked();
        this.whileMoveUseEffect = whileMoveUseEffect;
        return this;
    }

    @Nullable
    public BiConsumer<ICreature, Entity> getWhileMoveUseEffect() {
        return this.whileMoveUseEffect;
    }

    /**
     * Set any additional effects that will happen when attacking an entity
     * */
    public CreatureMoveBuilder setOnHitTargetEffect(@NotNull TriConsumer<ICreature, Entity, Double> onTargetHitEffect) {
        this.checkIfLocked();

        this.onTargetHitEffect = onTargetHitEffect;
        return this;
    }

    @Nullable
    public TriConsumer<ICreature, Entity, Double> getOnTargetHitEffect() {
        return this.onTargetHitEffect;
    }

    @NotNull
    public CreatureMoveBuilder setRiddenCrosshairType(@NotNull RiddenCrosshairType type) {
        this.checkIfLocked();
        this.riddenCrosshairType = type;
        return this;
    }

    @NotNull
    public RiddenCrosshairType getRiddenCrosshairType() {
        return this.riddenCrosshairType;
    }

    /**
     * Vertical mouse limits, in degrees; negative pitch aims upward.
     * */
    @NotNull
    public CreatureMoveBuilder setRiddenPitchBounds(float min, float max) {
        this.checkIfLocked();
        if (min < -90f || max > 90f || min > max) {
            throw new IllegalArgumentException("Ridden pitch bounds must be ordered within -90 and 90 degrees!");
        }
        this.riddenPitchBounds = creature -> new float[]{min, max};
        return this;
    }

    @NotNull
    public CreatureMoveBuilder setRiddenPitchBounds(@NotNull Function<ICreature, float[]> riddenPitchBounds) {
        this.checkIfLocked();
        this.riddenPitchBounds = riddenPitchBounds;
        return this;
    }

    @NotNull
    public Function<ICreature, float[]> getRiddenPitchBounds() {
        return this.riddenPitchBounds;
    }

    /**
     * Source position used to align the ridden camera with this move.
     * */
    @NotNull
    public CreatureMoveBuilder setRiddenAimLocator(@NotNull String locatorName, double distance) {
        this.checkIfLocked();
        if (distance <= 0D) throw new IllegalArgumentException("The ridden aim distance must be positive!");
        this.riddenAimLocator = locatorName;
        this.riddenAimDistance = distance;
        return this;
    }

    @Nullable
    public String getRiddenAimLocator() {
        return this.riddenAimLocator;
    }

    public double getRiddenAimDistance() {
        return this.riddenAimDistance;
    }

    /** Horizontal reach beyond the user's body edge; zero keeps geometry-based aiming. */
    @NotNull
    public CreatureMoveBuilder setRiddenHorizontalRange(double range) {
        this.checkIfLocked();
        if (range <= 0D) throw new IllegalArgumentException("The horizontal aim range must be positive!");
        this.riddenHorizontalRange = range;
        return this;
    }

    public double getRiddenHorizontalRange() {
        return this.riddenHorizontalRange;
    }

    /**
     * Get validity based on if some params are not null
     * */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean isValid() {
        if (this.moveType == null) return false;
        if (this.staminaDrainPerSecond > 0f && this.moveChargeupBuilder == null) return false;
        if (this.moveChargeupBuilder != null) return this.moveChargeupBuilder.isValid();
        return true;
    }

    /**
     * Create a copy of this builder
     * */
    @NotNull
    public CreatureMoveBuilder copy() {
        CreatureMoveBuilder toReturn = new CreatureMoveBuilder();

        toReturn.moveType = this.moveType;
        toReturn.onMoveBeginEffect = this.onMoveBeginEffect;

        toReturn.canUse = this.canUse;
        toReturn.unusableMessage = this.unusableMessage;
        toReturn.movePower = this.movePower;
        toReturn.movePowerMultiplier = this.movePowerMultiplier;
        toReturn.moveCooldown = this.moveCooldown;
        toReturn.staminaCost = this.staminaCost;
        toReturn.staminaDrainPerSecond = this.staminaDrainPerSecond;
        toReturn.moveChargeupBuilder = this.moveChargeupBuilder == null ? null : this.moveChargeupBuilder.copy();
        toReturn.requireFindTargetToUse = this.requireFindTargetToUse;
        toReturn.makesContact = this.makesContact;
        toReturn.useLookBasedFacing = this.useLookBasedFacing;
        toReturn.element = this.element;
        toReturn.elementProvider = this.elementProvider;
        toReturn.elementEffectStrength = this.elementEffectStrength;
        toReturn.onMoveHitEffect = this.onMoveHitEffect;
        toReturn.whileMoveUseEffect = this.whileMoveUseEffect;
        toReturn.onTargetHitEffect = this.onTargetHitEffect;
        toReturn.onBlockHitEffect = this.onBlockHitEffect;
        toReturn.onMoveEndEffect = this.onMoveEndEffect;
        toReturn.useCanStopMovement = this.useCanStopMovement;
        toReturn.preventMovement = this.preventMovement;
        toReturn.phaseTransition = this.phaseTransition;
        toReturn.riddenAimingType = this.riddenAimingType;
        toReturn.riddenCrosshairType = this.riddenCrosshairType;
        toReturn.riddenAimLocator = this.riddenAimLocator;
        toReturn.riddenAimDistance = this.riddenAimDistance;
        toReturn.riddenHorizontalRange = this.riddenHorizontalRange;
        toReturn.riddenPitchBounds = this.riddenPitchBounds;

        return toReturn;
    }

    /**
     * Put this on every setter in builder to protect from post-creation editing
     * */
    protected void checkIfLocked() {
        if (this.locked) throw new IllegalCallerException("A setter for a move builder cannot be called after the move is registered!");
    }

    public enum MoveType {
        PHYSICAL,
        SPECIAL,
        STATUS;

        @NotNull
        public String getTranslatedName() {
            return I18n.format("move.creature.type." + this.name().toLowerCase());
        }
    }

    /**
     * This affects what kind of crosshair will be used when the move is aiming.
     * It affects how many entities or blocks will be hit by a move.
     * */
    public enum RiddenCrosshairType {
        POINT,
        WIDE
    }

    public enum RiddenAimingType {
        RANGED,
        CHARGE,
        TARGETED_MELEE
    }
}
