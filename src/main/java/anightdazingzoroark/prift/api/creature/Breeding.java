package anightdazingzoroark.prift.api.creature;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Incubation, gestation and mating cooldowns are measured in seconds.
 * */
public record Breeding(@NotNull Method method, int seconds, float scale, @Nullable EggRequirement requirement, int cooldownSeconds) {
    public Breeding(@NotNull Method method, int seconds, float scale, @Nullable EggRequirement requirement) {
        this(method, seconds, scale, requirement, 600);
    }

    public Breeding {
        if (seconds < 1 || seconds > Integer.MAX_VALUE / 20 || scale <= 0f) {
            throw new IllegalArgumentException("Breeding duration and scale must be positive and fit in ticks");
        }
        if (cooldownSeconds < 0 || cooldownSeconds > Integer.MAX_VALUE / 20) {
            throw new IllegalArgumentException("Mating cooldown must be nonnegative and fit in ticks");
        }
        if ((method == Method.EGG) != (requirement != null)) {
            throw new IllegalArgumentException("Only eggs require an incubation condition");
        }
    }

    public enum Method {
        EGG, SAC, PREGNANCY
    }

    public sealed interface EggRequirement permits Temperature, Habitat {}

    public enum Habitat implements EggRequirement {
        WARM_OR_MILD, COLD_OR_OCEAN;

        public boolean matches(boolean coldOrOcean, int y, boolean underground, boolean wet, @Nullable Temperature surface) {
            boolean deep = underground && y <= 32;
            if (surface != null) coldOrOcean = surface == Temperature.COLD;
            return switch (this) {
                case WARM_OR_MILD -> deep || !coldOrOcean && y < 128 && !wet;
                case COLD_OR_OCEAN -> coldOrOcean && !deep || y >= 128 || wet || surface == Temperature.COLD;
            };
        }
    }

    public enum Temperature implements EggRequirement {
        VERY_COLD, COLD, NEUTRAL, WARM, VERY_WARM;

        /**
         * The supporting block takes priority over the biome temperature.
         * Habitat rules pass a null biome temperature to check only for a block override.
         */
        @Contract("_, !null -> !null")
        @Nullable
        public static Temperature fromEnvironment(@Nullable String blockId, @Nullable Float biomeTemperature) {
            return switch (blockId) {
                case "minecraft:wool", "minecraft:hay_block" -> WARM;
                case "minecraft:ice", "minecraft:snow_layer", "minecraft:snow", "minecraft:packed_ice" -> COLD;
                case null, default -> {
                    if (biomeTemperature == null) yield null;
                    if (biomeTemperature < 0f) yield VERY_COLD;
                    if (biomeTemperature < 0.5f) yield COLD;
                    if (biomeTemperature < 1f) yield NEUTRAL;
                    if (biomeTemperature < 1.5f) yield WARM;
                    yield VERY_WARM;
                }
            };
        }
    }
}
