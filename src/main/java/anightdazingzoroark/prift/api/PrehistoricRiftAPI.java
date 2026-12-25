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
     * Checks whether the entity belongs to a configured target group.
     * Unknown groups return false.
     */
    public static boolean entityInTargetGroup(@NotNull Entity entity, @NotNull String group) {
        return provider.entityInTargetGroup(entity, group);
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

    /** Encases a living entity in ice for the given number of ticks. Zero clears the freeze. */
    public static void applyFreeze(@Nullable Entity entity, int duration) {
        provider.applyFreeze(entity, duration);
    }

    /**
     * Applies level I paralysis for the given number of ticks.
     * */
    public static void applyParalysis(@Nullable Entity entity, int duration) {
        applyParalysis(entity, duration, 0);
    }

    /**
     * Applies paralysis for the given number of ticks with a zero-based amplifier.
     * */
    public static void applyParalysis(@Nullable Entity entity, int duration, int amplifier) {
        provider.applyParalysis(entity, duration, amplifier);
    }

    /**
     * Applies defense down for the given number of ticks with a zero-based amplifier.
     * */
    public static void applyDefenseDown(@Nullable Entity entity, int duration, int amplifier) {
        provider.applyDefenseDown(entity, duration, amplifier);
    }

    /**
     * Stuns a living entity for the given number of ticks.
     * */
    public static void applyStun(@Nullable Entity entity, int duration) {
        provider.applyStun(entity, duration);
    }

    /**
     * Binds a mob to a creature on the server. Callers select eligible mobs.
     * The mob follows the creature, shares its target and dies if the creature disappears.
     */
    public static void applyHypnosis(@NotNull ICreature hypnotizer, @Nullable Entity entity) {
        provider.applyHypnosis(hypnotizer, entity);
    }

    public static boolean isHypnotized(@Nullable Entity entity) {
        return provider.isHypnotized(entity);
    }

    /**
     * Checks for living mobs hypnotized by this creature anywhere in its loaded world on the server.
     */
    public static boolean hasHypnotizedMobs(@NotNull ICreature hypnotizer) {
        return provider.hasHypnotizedMobs(hypnotizer);
    }

    /**
     * Returns the hypnotizer if it is loaded in the entity's world.
     * */
    @Nullable
    public static ICreature getHypnotizer(@Nullable Entity entity) {
        return provider.getHypnotizer(entity);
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
        boolean entityInTargetGroup(@NotNull Entity entity, @NotNull String group);

        void applyBleed(@Nullable Entity entity, int duration, int amplifier);

        void applySnowed(@Nullable Entity entity, int duration);

        void applyFreeze(@Nullable Entity entity, int duration);

        void applyParalysis(@Nullable Entity entity, int duration, int amplifier);

        void applyDefenseDown(@Nullable Entity entity, int duration, int amplifier);

        void applyStun(@Nullable Entity entity, int duration);

        void applyHypnosis(@NotNull ICreature hypnotizer, @Nullable Entity entity);

        boolean isHypnotized(@Nullable Entity entity);

        boolean hasHypnotizedMobs(@NotNull ICreature hypnotizer);

        @Nullable
        ICreature getHypnotizer(@Nullable Entity entity);

        void applyFlashbang(@NotNull Entity source, @Nullable Entity hitEntity);

        void applyTerrainRockHitEffect(@NotNull Element element, @Nullable ICreature source, @Nullable Entity target);
    }

    private static class UnavailableProvider implements Provider {
        @Override
        public boolean entityInTargetGroup(@NotNull Entity entity, @NotNull String group) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applyBleed(@Nullable Entity entity, int duration, int amplifier) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applyFreeze(@Nullable Entity entity, int duration) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applySnowed(@Nullable Entity entity, int duration) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applyParalysis(@Nullable Entity entity, int duration, int amplifier) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applyDefenseDown(@Nullable Entity entity, int duration, int amplifier) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applyStun(@Nullable Entity entity, int duration) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public void applyHypnosis(@NotNull ICreature hypnotizer, @Nullable Entity entity) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public boolean isHypnotized(@Nullable Entity entity) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        public boolean hasHypnotizedMobs(@NotNull ICreature hypnotizer) {
            throw new IllegalStateException("Prehistoric Rift has not initialized its API provider");
        }

        @Override
        @Nullable
        public ICreature getHypnotizer(@Nullable Entity entity) {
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
