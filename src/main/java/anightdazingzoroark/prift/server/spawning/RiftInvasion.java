package anightdazingzoroark.prift.server.spawning;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.entity.creature.RiftCometDiveHelper.Flight;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import net.minecraft.block.material.Material;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.management.PlayerList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.FakePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class RiftInvasion extends WorldSavedData {
    private static final String NAME = RiftInitialize.MODID + "_invasions";
    public static final long LIFETIME = 12000L;
    public static final int LEVEL_BONUS = 3;
    public static final double PURSUIT_RANGE_SQ = 64D * 64D;
    private long lastInvasionDay;

    public RiftInvasion(@NotNull String name) {
        super(name);
    }

    public static boolean canHunt(@Nullable EntityPlayer player) {
        return player != null && canTriggerInvasion(player) && !player.capabilities.disableDamage;
    }

    public static void tick(@NotNull WorldServer overworld) {
        if (overworld.getMinecraftServer().getPlayerList().getPlayers().isEmpty() || RiftGeneralConfig.invasions.creatures.length == 0) return;
        MapStorage storage = overworld.getPerWorldStorage();
        RiftInvasion schedule = (RiftInvasion) storage.getOrLoadData(RiftInvasion.class, NAME);
        if (schedule == null) {
            schedule = new RiftInvasion(NAME);
            storage.setData(NAME, schedule);
        }
        long day = overworld.getWorldTime() / 24000L;
        if (!schedule.isDue(day, RiftGeneralConfig.invasions.intervalDays)) return;
        if (start(overworld) == StartResult.STARTED) {
            schedule.lastInvasionDay = day;
            schedule.markDirty();
        }
    }

    @NotNull
    public static StartResult start(@NotNull WorldServer overworld) {
        String prefix = RiftInitialize.MODID + ":";
        List<String> species = Arrays.stream(RiftGeneralConfig.invasions.creatures)
                .map(String::trim)
                .map(id -> id.startsWith(prefix) ? id.substring(prefix.length()) : id)
                .filter(RiftCreatureRegistry::hasCreatureBuilder)
                .filter(id -> !RiftCreatureRegistry.PLACEHOLDER_CREATURE.equals(id))
                .distinct().toList();
        if (species.isEmpty()) return StartResult.NO_INVADERS;
        PlayerList players = overworld.getMinecraftServer().getPlayerList();
        List<EntityPlayerMP> candidates = players.getPlayers().stream()
                .filter(RiftInvasion::canTriggerInvasion)
                .filter(player -> {
                    int dimensionId = player.world.provider.getDimension();
                    for (int blockedId : RiftGeneralConfig.invasions.dimensionBlacklist) {
                        if (blockedId == dimensionId) return false;
                    }
                    return true;
                })
                .toList();
        if (candidates.isEmpty()) return StartResult.NO_PLAYERS;
        EntityPlayerMP player = candidates.get(overworld.rand.nextInt(candidates.size()));
        WorldServer world = player.getServerWorld();
        String name = species.get(world.rand.nextInt(species.size()));
        RiftCreature invader = RiftCreatureRegistry.createCreature(world, name);
        Flight arrival = null;
        if (invader.getCreatureType().getCometDive() != null) {
            for (int attempt = 0; attempt < 32; attempt++) {
                double angle = world.rand.nextDouble() * Math.TAU;
                double radius = world.rand.nextInt(12, 21);
                BlockPos site = new BlockPos(player.posX + Math.cos(angle) * radius, player.posY,
                        player.posZ + Math.sin(angle) * radius);
                Flight candidate = invader.getCometDiveHelper().plan(invader, new Vec3d(site).add(0.5D, 1D, 0.5D), null);
                if (candidate == null || Math.abs(candidate.landing.y - player.posY) > 12D) continue;
                if (arrival == null || candidate.apex.y - candidate.landing.y > arrival.apex.y - arrival.landing.y) {
                    arrival = candidate;
                }
                if (arrival.apex.y - arrival.landing.y >= 64D) break;
            }
        }
        Vec3d spawn;
        if (arrival != null) spawn = arrival.apex;
        else {
            // Confined spaces with no usable dive column still allow the normal invasion.
            BlockPos pos = findPosition(invader, player);
            if (pos == null) return StartResult.SPAWN_FAILED;
            spawn = new Vec3d(pos).add(0.5D, 0D, 0.5D);
        }
        invader.setLocationAndAngles(spawn.x, spawn.y, spawn.z, world.rand.nextFloat() * 360f, 0f);
        invader.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(spawn)), new Spawn(player.getUniqueID(), arrival));
        if (!world.spawnEntity(invader)) return StartResult.SPAWN_FAILED;

        players.sendMessage(new TextComponentTranslation("reminder.invasion", new TextComponentTranslation("entity." + name + ".name")));
        return StartResult.STARTED;
    }

    public boolean isDue(long day, int intervalDays) {
        return day - this.lastInvasionDay >= Math.max(1, intervalDays);
    }

    /**
     * Search loaded space near the player's elevation, including caves and dimensions with a roof.
     * */
    @Nullable
    public static BlockPos findPosition(@NotNull RiftCreature invader, @NotNull EntityPlayer player) {
        World world = player.world;
        CreatureNavigationBuilder navigation = invader.getNavigationBuilder();
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle = world.rand.nextDouble() * Math.TAU;
            double radius = world.rand.nextInt(24, 41);
            int lift = navigation.getCanFly() ? world.rand.nextInt(6, 13) : 0;
            BlockPos center = new BlockPos(player.posX + Math.cos(angle) * radius, player.posY + lift, player.posZ + Math.sin(angle) * radius);
            if (!world.isAreaLoaded(center, 4)) continue;
            for (int step = 0; step <= 24; step++) {
                int offset = step % 2 == 0 ? step / 2 : -(step + 1) / 2;
                BlockPos pos = center.up(offset);
                if (pos.getY() < 1 || pos.getY() + invader.height >= world.getActualHeight()) continue;
                boolean water = world.getBlockState(pos).getMaterial() == Material.WATER;
                if (water && !navigation.getCanSwim()) continue;
                if (!water && !navigation.getCanFly() && (!navigation.getCanWalk() || !world.getBlockState(pos.down()).isTopSolid())) continue;
                AxisAlignedBB bounds = invader.getEntityBoundingBox().offset(
                        pos.getX() + 0.5D - invader.posX, pos.getY() - invader.posY, pos.getZ() + 0.5D - invader.posZ
                );
                if (!world.getWorldBorder().contains(bounds) || !world.getCollisionBoxes(invader, bounds).isEmpty()
                        || !world.checkNoEntityCollision(bounds) || !water && world.containsAnyLiquid(bounds)) continue;
                return pos;
            }
        }
        return null;
    }

    @Override
    public void readFromNBT(@NotNull NBTTagCompound compound) {
        this.lastInvasionDay = compound.getLong("LastInvasionDay");
    }

    @Override
    @NotNull
    public NBTTagCompound writeToNBT(@NotNull NBTTagCompound compound) {
        compound.setLong("LastInvasionDay", this.lastInvasionDay);
        return compound;
    }

    private static boolean canTriggerInvasion(@NotNull EntityPlayer player) {
        return player.isEntityAlive() && !player.isSpectator() && !(player instanceof FakePlayer);
    }

    public static void depart(@NotNull RiftCreature invader) {
        if (!invader.isInvader() || !invader.isEntityAlive() || !(invader.world instanceof WorldServer world)) return;
        world.getMinecraftServer().getPlayerList().sendMessage(new TextComponentTranslation(
                "reminder.invasion_ended", new TextComponentTranslation("entity." + invader.getCreatureName() + ".name")
        ));
        invader.setDead();
    }

    public enum StartResult {
        STARTED, NO_INVADERS, NO_PLAYERS, SPAWN_FAILED
    }

    public record Spawn(@NotNull UUID player, @Nullable Flight arrival) implements IEntityLivingData {}
}
