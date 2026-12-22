package anightdazingzoroark.prift.api.creature.builder;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


import java.util.List;

/**
 * Default natural spawning conditions; copied into the creature's config.
 * */
public class CreatureSpawnRuleBuilder {
    private SpawnCategory category = SpawnCategory.LAND;
    private int weight = 0;
    private Integer[] spawnAmntRange = {1, 1};
    private int densityLimit = 0;
    private List<String> spawnBlocksWhitelist = List.of();
    private List<String> spawnBlocksBlacklist = List.of();
    private boolean inRain = false;
    private boolean onLand = false;
    private boolean inWater = false;
    private boolean inAir = false;
    private boolean mustSeeSky = false;
    private Integer[] timeRange = {0, 24000};
    private Object[] yLevelRange = {0, "MAX_WORLD_HEIGHT"};
    private int dimensionId = 0;
    private List<String> biomes = List.of();
    private List<String> structures = List.of();
    private List<String> seasons = List.of();
    private List<String> gamestages = List.of();

    public CreatureSpawnRuleBuilder setCategory(@NotNull SpawnCategory value) {
        this.category = value;
        return this;
    }

    @Nullable
    public SpawnCategory getCategory() {
        return this.category;
    }

    public CreatureSpawnRuleBuilder setWeight(int value) {
        this.weight = value;
        return this;
    }

    public int getWeight() {
        return this.weight;
    }

    public CreatureSpawnRuleBuilder setSpawnAmntRange(int min, int max) {
        this.spawnAmntRange = new Integer[]{min, max};
        return this;
    }

    public Integer[] getSpawnAmntRange() {
        return this.spawnAmntRange;
    }

    public CreatureSpawnRuleBuilder setDensityLimit(int value) {
        this.densityLimit = value;
        return this;
    }

    public int getDensityLimit() {
        return this.densityLimit;
    }

    public CreatureSpawnRuleBuilder setSpawnBlocksWhitelist(@NotNull String... values) {
        this.spawnBlocksWhitelist = java.util.List.of(values);
        return this;
    }

    public java.util.List<String> getSpawnBlocksWhitelist() {
        return this.spawnBlocksWhitelist;
    }

    public CreatureSpawnRuleBuilder setSpawnBlocksBlacklist(@NotNull String... values) {
        this.spawnBlocksBlacklist = java.util.List.of(values);
        return this;
    }

    public java.util.List<String> getSpawnBlocksBlacklist() {
        return this.spawnBlocksBlacklist;
    }

    public CreatureSpawnRuleBuilder setInRain(boolean value) {
        this.inRain = value;
        return this;
    }

    public boolean getInRain() {
        return this.inRain;
    }

    public CreatureSpawnRuleBuilder setOnLand(boolean value) {
        this.onLand = value;
        return this;
    }

    public boolean getOnLand() {
        return this.onLand;
    }

    public CreatureSpawnRuleBuilder setInWater(boolean value) {
        this.inWater = value;
        return this;
    }

    public boolean getInWater() {
        return this.inWater;
    }

    public CreatureSpawnRuleBuilder setInAir(boolean value) {
        this.inAir = value;
        return this;
    }

    public boolean getInAir() {
        return this.inAir;
    }

    public CreatureSpawnRuleBuilder setMustSeeSky(boolean value) {
        this.mustSeeSky = value;
        return this;
    }

    public boolean getMustSeeSky() {
        return this.mustSeeSky;
    }

    public CreatureSpawnRuleBuilder setTimeRange(int min, int max) {
        this.timeRange = new Integer[]{min, max};
        return this;
    }

    public Integer[] getTimeRange() {
        return this.timeRange;
    }

    /**
     * Set inclusive Y bounds as integers or arithmetic expressions using +, -, *, /, parentheses,
     * MAX_WORLD_HEIGHT, and SEA_LEVEL, such as "SEA_LEVEL - 8".
     * */
    public CreatureSpawnRuleBuilder setYLevelRange(@NotNull Object min, @NotNull Object max) {
        for (Object value : new Object[]{min, max}) {
            if (!(value instanceof Integer) && !(value instanceof String)) {
                throw new IllegalArgumentException("Y level bounds must be integers or arithmetic expressions");
            }
        }
        this.yLevelRange = new Object[]{min, max};
        return this;
    }

    public Object[] getYLevelRange() {
        return this.yLevelRange;
    }

    public CreatureSpawnRuleBuilder setDimensionId(int value) {
        this.dimensionId = value;
        return this;
    }

    public int getDimensionId() {
        return this.dimensionId;
    }

    /**
     * Match any entry, excluding entries prefixed with '-'. Join conditions with '&' to require all of them.
     */
    public CreatureSpawnRuleBuilder setBiomes(@NotNull String... values) {
        this.biomes = java.util.List.of(values);
        return this;
    }

    public List<String> getBiomes() {
        return this.biomes;
    }

    public CreatureSpawnRuleBuilder setStructures(@NotNull String... values) {
        this.structures = java.util.List.of(values);
        return this;
    }

    public List<String> getStructures() {
        return this.structures;
    }

    public CreatureSpawnRuleBuilder setSeasons(@NotNull String... values) {
        this.seasons = java.util.List.of(values);
        return this;
    }

    public List<String> getSeasons() {
        return this.seasons;
    }

    public CreatureSpawnRuleBuilder setGamestages(@NotNull String... values) {
        this.gamestages = java.util.List.of(values);
        return this;
    }

    public List<String> getGamestages() {
        return this.gamestages;
    }

    public enum SpawnCategory {
        LAND, WATER, AIR, CAVE
    }
}
