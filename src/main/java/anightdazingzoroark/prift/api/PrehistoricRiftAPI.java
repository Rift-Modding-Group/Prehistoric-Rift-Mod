package anightdazingzoroark.prift.api;

import net.minecraft.entity.Entity;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Entry point for various prehistoric rift utils.
 * */
public class PrehistoricRiftAPI {
    @NotNull
    private static Provider provider = new UnavailableProvider();

    public static final String MODID = "prift";

    private PrehistoricRiftAPI() {
        throw new UnsupportedOperationException("Utility class");
    }

    @ApiStatus.Internal
    public static void registerProvider(@NotNull Provider newProvider) {
        if (!(provider instanceof UnavailableProvider)) {
            throw new IllegalStateException("The Prehistoric Rift API provider is already registered");
        }
        provider = Objects.requireNonNull(newProvider, "newProvider");
    }

    /**
     * Applies bleeding for a duration in ticks.
     * */
    public static void applyBleed(@Nullable Entity entity, int duration, int amplifier) {
        provider.applyBleed(entity, duration, amplifier);
    }

    /**
     * Applies snowed for a duration in ticks.
     * */
    public static void applySnowed(@Nullable Entity entity, int duration) {
        provider.applySnowed(entity, duration);
    }

    /**
     * Flashes the given living entity if it faces the source and has line of sight.
     * Callers select targets and enforce any move range. Call on the server thread.
     */
    public static void applyFlashbang(@NotNull Entity source, @Nullable Entity hitEntity) {
        provider.applyFlashbang(source, hitEntity);
    }

    @ApiStatus.Internal
    public interface Provider {
        void applyBleed(@Nullable Entity entity, int duration, int amplifier);

        void applySnowed(@Nullable Entity entity, int duration);

        void applyFlashbang(@NotNull Entity source, @Nullable Entity hitEntity);
    }

    private static class UnavailableProvider implements Provider {
        @Override
        public void applyBleed(@Nullable Entity entity, int duration, int amplifier) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applySnowed(@Nullable Entity entity, int duration) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applyFlashbang(@NotNull Entity source, @Nullable Entity hitEntity) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }
    }
}
