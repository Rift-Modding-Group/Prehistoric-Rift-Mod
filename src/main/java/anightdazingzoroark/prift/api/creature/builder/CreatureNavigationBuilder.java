package anightdazingzoroark.prift.api.creature.builder;

import org.jetbrains.annotations.NotNull;

/**
 * Defines how a creature navigates in the world.
 * */
public class CreatureNavigationBuilder {
    //extremely important
    protected boolean locked;

    private boolean canWalk;

    private boolean canSprint;

    private boolean canClimb;

    private boolean canSwim;
    private double swimSpeed = 1.5D;
    private String[] swimmingBlockWhitelist = new String[0];
    private boolean canFlopAround;

    private boolean canFly;

    private boolean canBurrow;
    private String[] burrowingBlockWhitelist = new String[0];

    private boolean canLeap;
    private double leapHeight;
    private int leapDelay;
    private double leapDistance;

    /**
     * This locks this object so that when accessing any instances of this, it can never be modified ever
     * */
    public void lock() {
        this.locked = true;
    }

    /**
     * Allow land navigation.
     * */
    public CreatureNavigationBuilder setCanWalk() {
        this.checkIfLocked();
        this.canWalk = true;
        return this;
    }

    public boolean getCanWalk() {
        return this.canWalk;
    }

    /**
     * Allow sprinting when ridden or as an AI attack.
     * */
    public CreatureNavigationBuilder setCanSprint() {
        this.checkIfLocked();
        this.canSprint = true;
        return this;
    }

    public boolean getCanSprint() {
        return this.canSprint;
    }

    /**
     * Allow AI routes up solid walls and wall climbing while moving against them when ridden.
     * */
    public CreatureNavigationBuilder setCanClimb() {
        this.checkIfLocked();
        this.canClimb = true;
        return this;
    }

    public boolean getCanClimb() {
        return this.canClimb;
    }

    /**
     * Allows swimming navigation. By default it's just water, but in practice liquids and
     * even solid blocks can be considered.
     * */
    public CreatureNavigationBuilder setCanSwim() {
        return this.setCanSwim("minecraft:water");
    }

    public CreatureNavigationBuilder setCanSwim(@NotNull String... swimmingBlockWhitelist) {
        this.checkIfLocked();
        for (String blockName : swimmingBlockWhitelist) {
            if (blockName == null || blockName.isBlank()) {
                throw new IllegalArgumentException("A swimming block whitelist cannot contain a null or blank name!");
            }
        }

        this.canSwim = true;
        this.swimmingBlockWhitelist = swimmingBlockWhitelist.clone();
        return this;
    }

    public boolean getCanSwim() {
        return this.canSwim;
    }

    /**
     * Set the entity's swim speed multiplier, from 0 to 1024. Defaults to 1.5.
     * */
    @NotNull
    public CreatureNavigationBuilder setSwimSpeed(double swimSpeed) {
        this.checkIfLocked();
        if (swimSpeed >= 0D && swimSpeed <= 1024D) {
            this.swimSpeed = swimSpeed;
        }
        else throw new IllegalArgumentException("Swim speed must be between 0 and 1024!");
        return this;
    }

    public double getSwimSpeed() {
        return this.swimSpeed;
    }

    @NotNull
    public String[] getSwimmingBlockWhitelist() {
        return this.swimmingBlockWhitelist.clone();
    }

    /**
     * Only works on swimming creatures that do not have land movement
     * Makes it so that when in a place it cant swim in, it will flop about
     * */
    public CreatureNavigationBuilder setCanFlopAround() {
        this.checkIfLocked();
        this.canFlopAround = true;
        return this;
    }

    public boolean getCanFlopAround() {
        return this.canFlopAround;
    }

    /**
     * Allow navigation through flight.
     * */
    public CreatureNavigationBuilder setCanFly() {
        this.checkIfLocked();
        this.canFly = true;
        return this;
    }

    public boolean getCanFly() {
        return this.canFly;
    }

    /** Allow burrowing through every block state of the listed registry names. */
    @NotNull
    public CreatureNavigationBuilder setCanBurrow(@NotNull String... burrowingBlockWhitelist) {
        this.checkIfLocked();
        if (burrowingBlockWhitelist == null || burrowingBlockWhitelist.length == 0) {
            throw new IllegalArgumentException("Burrowing requires at least one block registry name!");
        }
        for (String blockName : burrowingBlockWhitelist) {
            if (blockName == null || blockName.isBlank()) {
                throw new IllegalArgumentException("A burrowing block whitelist cannot contain a null or blank name!");
            }
        }
        this.canBurrow = true;
        this.burrowingBlockWhitelist = burrowingBlockWhitelist.clone();
        return this;
    }

    public boolean getCanBurrow() {
        return this.canBurrow;
    }

    @NotNull
    public String[] getBurrowingBlockWhitelist() {
        return this.burrowingBlockWhitelist.clone();
    }

    /**
     * Allow walking pathfinding to cross obstacles and gaps which require a full leap
     * This also allows the player to make the creature jump when riding them.
     * */
    public CreatureNavigationBuilder setCanLeap(double leapHeight, int leapDelay, double leapDistance) {
        this.checkIfLocked();
        if (leapHeight <= 1D) {
            throw new IllegalArgumentException("Leap height must be greater than one block!");
        }
        if (leapDelay < 0) throw new IllegalArgumentException("Leap delay cannot be negative!");
        if (leapDistance <= 0D) {
            throw new IllegalArgumentException("Leap distance must be positive!");
        }

        this.canLeap = true;
        this.leapHeight = leapHeight;
        this.leapDelay = leapDelay;
        this.leapDistance = leapDistance;
        return this;
    }

    public boolean getCanLeap() {
        return this.canLeap;
    }

    public double getLeapHeight() {
        return this.leapHeight;
    }

    public int getLeapDelay() {
        return this.leapDelay;
    }

    public double getLeapDistance() {
        return this.leapDistance;
    }

    /**
     * A creature needs at least one primary way to navigate.
     * */
    public boolean isValid() {
        return (this.canWalk || this.canClimb || this.canSwim || this.canFly || this.canBurrow) && (!this.canLeap || this.canWalk);
    }

    /**
     * Put this on every setter in builder to protect from post-creation editing
     * */
    protected void checkIfLocked() {
        if (this.locked) {
            throw new IllegalCallerException("A setter for a creature navigation builder cannot be called after the navigation is registered!");
        }
    }
}
