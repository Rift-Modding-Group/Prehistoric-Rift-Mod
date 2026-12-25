package anightdazingzoroark.prift.api.creature.builder;

import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

//builder to describe domestication for this creature
public class CreatureDomesticationBuilder {
    //extremely important
    protected boolean locked;

    //all the following variables are required and must not be null, validated in isValid()
    private RiftCreatureEnums.TamingMethod tamingMethod;
    private RiftCreatureEnums.LevelupRate levelupRate;

    //can be left alone
    private float tameFactor = 1f;
    private int inventorySize = 27;
    private float ownerFollowDistance = 4f;
    private String controllerRideLocator;
    @Nullable
    private PlatformSaddle platformSaddle;

    /**
     * set le taming method
     * */
    public CreatureDomesticationBuilder setTamingMethod(@NotNull RiftCreatureEnums.TamingMethod tamingMethod) {
        this.checkIfLocked();

        this.tamingMethod = tamingMethod;
        return this;
    }

    public RiftCreatureEnums.TamingMethod getTamingMethod() {
        return this.tamingMethod;
    }

    /**
     * Set how quickly this creature gains levels after being tamed.
     * */
    public CreatureDomesticationBuilder setLevelupRate(@NotNull RiftCreatureEnums.LevelupRate levelupRate) {
        this.checkIfLocked();

        this.levelupRate = levelupRate;
        return this;
    }

    public RiftCreatureEnums.LevelupRate getLevelupRate() {
        return this.levelupRate;
    }

    /**
     * Set the effectiveness of taming with food and tranq bombs
     * Lower value means less effective
     * */
    public CreatureDomesticationBuilder setTameFactor(float value) {
        this.tameFactor = value;
        return this;
    }

    public float getTameFactor() {
        return this.tameFactor;
    }

    /**
     * Set the creature's inventory size
     * */
    public CreatureDomesticationBuilder setInventorySize(int value) {
        this.checkIfLocked();
        if (value < 1) throw new IllegalArgumentException("Creature inventory size must be at least 1!");

        this.inventorySize = value;
        return this;
    }

    public int getInventorySize() {
        return this.inventorySize;
    }

    /**
     * Get the name of the locator on the model that will be used as the locator for riding the creature
     * */
    public CreatureDomesticationBuilder setControllerRideLocator(@NotNull String controllerRideLocator) {
        this.checkIfLocked();

        this.controllerRideLocator = controllerRideLocator;
        return this;
    }

    @Nullable
    public String getControllerRideLocator() {
        return this.controllerRideLocator;
    }


    public CreatureDomesticationBuilder setPlatformSaddle(@NotNull String locator, int maxX, int maxY, int maxZ, int initialX, int initialY, int initialZ) {
        this.checkIfLocked();
        this.platformSaddle = new PlatformSaddle(locator, maxX, maxY, maxZ, initialX, initialY, initialZ);
        return this;
    }

    @Nullable
    public PlatformSaddle getPlatformSaddle() {
        return this.platformSaddle;
    }

    /**
     * Distance in blocks from the creature's position to its owner at which following stops.
     * Defaults to four blocks. Following resumes six blocks farther away.
     * */
    @NotNull
    public CreatureDomesticationBuilder setOwnerFollowDistance(float distance) {
        this.checkIfLocked();
        if (distance <= 0f) {
            throw new IllegalArgumentException("Owner follow distance must be positive!");
        }
        this.ownerFollowDistance = distance;
        return this;
    }

    public float getOwnerFollowDistance() {
        return this.ownerFollowDistance;
    }

    public float getOwnerFollowStartDistance() {
        return this.ownerFollowDistance + 6f;
    }

    public record PlatformSaddle(@NotNull String locator, int maxX, int maxY, int maxZ, int initialX, int initialY, int initialZ) {
        public PlatformSaddle {
            if (locator.isBlank()) throw new IllegalArgumentException("A platform saddle needs a locator");
            if (maxX <= 0 || maxY <= 0 || maxY > 256 || maxZ <= 0
                    || initialX <= 0 || initialY <= 0 || initialZ <= 0
                    || initialX > maxX || initialY > maxY || initialZ > maxZ
            ) {
                throw new IllegalArgumentException("Platform dimensions must be positive and fit inside the maximum bounds");
            }
        }
    }

    /**
     * Get validity based on if all params are not null
     * */
    public boolean isValid() {
        return this.tamingMethod != null && this.levelupRate != null;
    }

    /**
     * Lock this builder after its creature type is registered.
     */
    public void lock() {
        this.locked = true;
    }

    /**
     * Put this on every setter in builder to protect from post-creation editing
     * */
    protected void checkIfLocked() {
        if (this.locked) throw new IllegalCallerException("A setter for a creature domestication builder cannot be called after the creature is created!");
    }
}
