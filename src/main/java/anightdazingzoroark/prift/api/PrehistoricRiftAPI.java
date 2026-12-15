package anightdazingzoroark.prift.api;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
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

    /**
     * Selects a rock move's element from the terrain at the creature's feet.
     * */
    @NotNull
    public static Element getTerrainElement(@NotNull ICreature creature) {
        AxisAlignedBB bounds = creature.getEntityBoundingBox();
        double x = (bounds.minX + bounds.maxX) / 2D;
        double z = (bounds.minZ + bounds.maxZ) / 2D;
        World world = creature.getEntityWorld();
        Block feet = world.getBlockState(new BlockPos(x, bounds.minY + 0.05D, z)).getBlock();
        Block support = world.getBlockState(new BlockPos(x, bounds.minY - 0.05D, z)).getBlock();
        if (feet == Blocks.SNOW_LAYER || feet == Blocks.SNOW || support == Blocks.SNOW_LAYER || support == Blocks.SNOW) return Element.ICE;
        if (support == Blocks.NETHERRACK || support == Blocks.MAGMA) return Element.FIRE;
        return Element.EARTH;
    }

    /**
     * Applies terrain-based rock attacks' snow chance or burn effect to an unrelated living target.
     * */
    public static void applyTerrainRockHitEffect(@NotNull Element element, @Nullable ICreature source, @Nullable Entity target) {
        provider.applyTerrainRockHitEffect(element, source, target);
    }

    @ApiStatus.Internal
    public interface Provider {
        void applyBleed(@Nullable Entity entity, int duration, int amplifier);

        void applySnowed(@Nullable Entity entity, int duration);

        void applyFlashbang(@NotNull Entity source, @Nullable Entity hitEntity);

        void applyTerrainRockHitEffect(@NotNull Element element, @Nullable ICreature source, @Nullable Entity target);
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

        @Override
        public void applyTerrainRockHitEffect(@NotNull Element element, @Nullable ICreature source, @Nullable Entity target) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }
    }
}
