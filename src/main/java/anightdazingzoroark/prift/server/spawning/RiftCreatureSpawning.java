package anightdazingzoroark.prift.server.spawning;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureConfig;
import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.MapGenStructureData;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;

public class RiftCreatureSpawning {
    private final Map<WorldServer, Queue<ChunkPos>> pendingChunks = new HashMap<>();

    @SubscribeEvent
    public void onChunkLoad(@NotNull ChunkEvent.Load event) {
        if (event.getWorld() instanceof WorldServer world) {
            Queue<ChunkPos> chunks = this.pendingChunks.computeIfAbsent(world, key -> new ArrayDeque<>());
            if (chunks.size() < 1024) chunks.add(event.getChunk().getPos());
        }
    }

    @SubscribeEvent
    public void onWorldUnload(@NotNull WorldEvent.Unload event) {
        this.pendingChunks.remove(event.getWorld());
    }

    @SubscribeEvent
    public void onWorldTick(@NotNull TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer world)) return;
        Queue<ChunkPos> chunks = this.pendingChunks.get(world);
        if (!world.getGameRules().getBoolean("doMobSpawning")) {
            if (chunks != null) chunks.clear();
            return;
        }
        if (world.playerEntities.isEmpty()) return;
        if (chunks != null && !chunks.isEmpty() && world.getTotalWorldTime() % 20 == 0) {
            ChunkPos pos = chunks.remove();
            Chunk chunk = world.getChunkProvider().getLoadedChunk(pos.x, pos.z);
            if (chunk != null) this.attemptChunk(world, chunk);
        }
        int sampleInterval = Math.max(1, RiftGeneralConfig.spawning.interval / 20);
        if (world.getTotalWorldTime() % sampleInterval != 0) return;
        int viewDistance = world.getMinecraftServer().getPlayerList().getViewDistance();
        double maxDistance = Math.clamp(RiftGeneralConfig.spawning.playerRadius + 16D, 64D, viewDistance * 16D);
        int radius = Math.max(1, (int) Math.ceil(maxDistance / 16D));
        for (EntityPlayer player : world.playerEntities) {
            int chunkX = (player.getPosition().getX() >> 4) + world.rand.nextInt(radius * 2 + 1) - radius;
            int chunkZ = (player.getPosition().getZ() >> 4) + world.rand.nextInt(radius * 2 + 1) - radius;
            Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
            if (chunk != null) this.attemptChunk(world, chunk);
        }
    }

    private void attemptChunk(@NotNull WorldServer world, @NotNull Chunk chunk) {
        for (int attempt = 0; attempt < 10; attempt++) {
            int x = chunk.x * 16 + world.rand.nextInt(16);
            int z = chunk.z * 16 + world.rand.nextInt(16);
            int height = Math.clamp(chunk.getHeight(new BlockPos(x, 0, z)) + 16, 1, world.getHeight());
            BlockPos pos;
            if (attempt % 2 == 0) pos = world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
            else pos = new BlockPos(x, world.rand.nextInt(height), z);
            double playerRadius = RiftGeneralConfig.spawning.playerRadius;
            double maxDistance = Math.clamp(playerRadius + 16D, 64D, world.getMinecraftServer().getPlayerList().getViewDistance() * 16D);
            if (world.playerEntities.stream().anyMatch(player -> this.isWithin(
                    player.posX, player.posY, player.posZ, pos.getX(), pos.getY(), pos.getZ(), playerRadius))) continue;
            if (world.playerEntities.stream().noneMatch(player -> this.isWithin(
                    player.posX, player.posY, player.posZ, pos.getX(), pos.getY(), pos.getZ(), maxDistance))) continue;
            Biome biome = world.getBiome(pos);
            int time = (int) (world.getWorldTime() % 24000L);
            Boolean clearSky = null;
            for (CreatureSpawnRuleBuilder.SpawnCategory category : CreatureSpawnRuleBuilder.SpawnCategory.values()) {
                List<Map.Entry<String, CreatureSpawnRuleBuilder>> eligible = new ArrayList<>();
                long totalWeight = 0;
                for (String creatureName : RiftCreatureRegistry.getCreatureNames()) {
                    RiftCreatureConfig config = ServerProxy.jsonConfigParser.getCreatureConfig(creatureName);
                    if (config == null || config.spawnRules == null) continue;
                    for (CreatureSpawnRuleBuilder rule : config.spawnRules) {
                        if (rule == null || rule.getWeight() <= 0 || category != rule.getCategory()
                                || rule.getSpawnAmntRange() == null || rule.getSpawnAmntRange().length != 2
                                || rule.getTimeRange() == null || rule.getTimeRange().length != 2
                                || rule.getYLevelRange() == null || rule.getYLevelRange().length != 2
                                || rule.getBiomes() == null || rule.getSpawnBlocksWhitelist() == null || rule.getSpawnBlocksBlacklist() == null
                                || rule.getStructures() == null || rule.getSeasons() == null || rule.getGamestages() == null
                                || Arrays.stream(rule.getSpawnAmntRange()).anyMatch(Objects::isNull) || Arrays.stream(rule.getTimeRange()).anyMatch(Objects::isNull)
                                || Arrays.stream(rule.getYLevelRange()).anyMatch(Objects::isNull) || rule.getBiomes().stream().anyMatch(Objects::isNull)
                                || rule.getSpawnBlocksWhitelist().stream().anyMatch(Objects::isNull) || rule.getSpawnBlocksBlacklist().stream().anyMatch(Objects::isNull)
                                || rule.getStructures().stream().anyMatch(Objects::isNull)
                                || (Loader.isModLoaded(RiftInitialize.SERENE_SEASONS_MOD_ID) && !rule.getSeasons().isEmpty())
                                || (Loader.isModLoaded(RiftInitialize.GAME_STAGES_MOD_ID) && !rule.getGamestages().isEmpty())
                                || rule.getSpawnAmntRange()[0] < 1 || rule.getSpawnAmntRange()[1] > 256
                                || rule.getSpawnAmntRange()[1] < rule.getSpawnAmntRange()[0]
                                || rule.getDensityLimit() <= 0 || time < rule.getTimeRange()[0] || time > rule.getTimeRange()[1]
                                || !this.matchesHeight(rule.getYLevelRange(), pos.getY(), world.getHeight(), world.getSeaLevel())
                                || world.provider.getDimension() != rule.getDimensionId() || (rule.getInRain() && !world.isRaining())) continue;
                        boolean included = false;
                        boolean excluded = false;
                        for (String biomeRule : rule.getBiomes()) {
                            boolean negative = biomeRule.startsWith("-");
                            String value = negative ? biomeRule.substring(1) : biomeRule;
                            boolean matches = value.equalsIgnoreCase("all")
                                    || (value.startsWith("biome:") && biome.getRegistryName() != null && value.substring(6).equalsIgnoreCase(biome.getRegistryName().toString()))
                                    || (value.startsWith("tag:") && BiomeDictionary.getTypes(biome).stream().anyMatch(type -> type.getName().equalsIgnoreCase(value.substring(4))));
                            if (matches && negative) excluded = true;
                            if (matches && !negative) included = true;
                        }
                        if (!included || excluded) continue;
                        Material material = world.getBlockState(pos).getMaterial();
                        IBlockState below = world.getBlockState(pos.down());
                        boolean land = rule.getOnLand() && (this.matchesBlock(below, Arrays.asList(RiftGeneralConfig.spawning.spawnBlocks)) || this.matchesBlock(below, rule.getSpawnBlocksWhitelist()))
                                && !this.matchesBlock(below, rule.getSpawnBlocksBlacklist());
                        if (!this.matches(land, rule.getInWater(), rule.getInAir(), material)) continue;
                        if (rule.getMustSeeSky()) {
                            if (clearSky == null) {
                                clearSky = true;
                                for (int y = pos.getY(); y < world.getHeight(); y++) {
                                    Material above = world.getBlockState(new BlockPos(x, y, z)).getMaterial();
                                    if (above != Material.AIR && above != Material.LEAVES && above != Material.PLANTS && above != Material.VINE && above != Material.GLASS && above != Material.WATER) {
                                        clearSky = false;
                                        break;
                                    }
                                }
                            }
                            if (!clearSky) continue;
                        }
                        if (!rule.getStructures().isEmpty()) {
                            boolean found = false;
                            for (String structure : rule.getStructures()) {
                                MapGenStructureData data = (MapGenStructureData) world.getPerWorldStorage().getOrLoadData(MapGenStructureData.class, structure);
                                if (data == null) continue;
                                NBTTagCompound tags = data.getTagCompound();
                                for (String key : tags.getKeySet()) {
                                    NBTBase tag = tags.getTag(key);
                                    if (tag instanceof NBTTagCompound compound && compound.hasKey("ChunkX") && compound.hasKey("ChunkZ")
                                            && compound.getInteger("ChunkX") == chunk.x && compound.getInteger("ChunkZ") == chunk.z) found = true;
                                }
                            }
                            if (!found) continue;
                        }
                        BlockPos spawn = world.getSpawnPoint();
                        double dx = x - spawn.getX();
                        double dz = z - spawn.getZ();
                        if (world.provider.getDimension() == 0 && world.getTotalWorldTime() < 24000L * RiftGeneralConfig.spawning.dangerDays
                                && dx * dx + dz * dz <= (double) RiftGeneralConfig.spawning.dangerRadius * RiftGeneralConfig.spawning.dangerRadius
                                && Arrays.asList(RiftGeneralConfig.spawning.dangerousCreatures).contains("prift:" + creatureName)) continue;
                        eligible.add(Map.entry(creatureName, rule));
                        totalWeight += rule.getWeight();
                    }
                }
                if (totalWeight <= 0) continue;
                long choice = world.rand.nextLong(totalWeight);
                Map.Entry<String, CreatureSpawnRuleBuilder> selected = null;
                for (Map.Entry<String, CreatureSpawnRuleBuilder> entry : eligible) {
                    choice -= entry.getValue().getWeight();
                    if (choice < 0) {
                        selected = entry;
                        break;
                    }
                }
                if (selected == null) continue;
                CreatureSpawnRuleBuilder rule = selected.getValue();
                int count = rule.getSpawnAmntRange()[0] + world.rand.nextInt(rule.getSpawnAmntRange()[1] - rule.getSpawnAmntRange()[0] + 1);
                boolean spawned = false;
                for (int i = 0; i < count; i++) {
                    int groupX = i == 0 ? x : x + world.rand.nextInt(9) - 4;
                    int groupZ = i == 0 ? z : z + world.rand.nextInt(9) - 4;
                    BlockPos groupPos = new BlockPos(groupX, pos.getY(), groupZ);
                    if (!world.isBlockLoaded(groupPos) || world.getBiome(groupPos) != biome) continue;
                    Material groupMaterial = world.getBlockState(groupPos).getMaterial();
                    IBlockState groupBelow = world.getBlockState(groupPos.down());
                    boolean groupLand = rule.getOnLand() && (this.matchesBlock(groupBelow, Arrays.asList(RiftGeneralConfig.spawning.spawnBlocks))
                            || this.matchesBlock(groupBelow, rule.getSpawnBlocksWhitelist())) && !this.matchesBlock(groupBelow, rule.getSpawnBlocksBlacklist());
                    if (!this.matches(groupLand, rule.getInWater(), rule.getInAir(), groupMaterial)) continue;
                    if (rule.getMustSeeSky()) {
                        boolean clear = true;
                        for (int y = groupPos.getY(); y < world.getHeight(); y++) {
                            Material above = world.getBlockState(new BlockPos(groupX, y, groupZ)).getMaterial();
                            if (above != Material.AIR && above != Material.LEAVES && above != Material.PLANTS && above != Material.VINE && above != Material.GLASS && above != Material.WATER) {
                                clear = false;
                                break;
                            }
                        }
                        if (!clear) continue;
                    }
                    if (world.playerEntities.stream().anyMatch(player -> this.isWithin(
                            player.posX, player.posY, player.posZ, groupPos.getX(), groupPos.getY(), groupPos.getZ(), playerRadius))) continue;
                    RiftCreature creature = RiftCreatureRegistry.createCreature(world, selected.getKey());
                    creature.setPosition(groupX + 0.5, pos.getY(), groupZ + 0.5);
                    List<RiftCreature> nearby = world.getEntitiesWithinAABB(RiftCreature.class, creature.getEntityBoundingBox().grow(64), other -> !other.isTamed());
                    String name = selected.getKey();
                    if (nearby.stream().filter(other -> other.getCreatureName().equals(name)).count() >= rule.getDensityLimit()
                            || nearby.stream().anyMatch(other -> !other.getCreatureName().equals(name) && this.isWithin(
                                    other.posX, other.posY, other.posZ, creature.posX, creature.posY, creature.posZ, 24D))
                            || !world.getCollisionBoxes(creature, creature.getEntityBoundingBox()).isEmpty()
                            || !world.checkNoEntityCollision(creature.getEntityBoundingBox())
                            || (!rule.getInWater() && world.containsAnyLiquid(creature.getEntityBoundingBox()))) continue;
                    boolean fits = true;
                    for (BlockPos block : BlockPos.getAllInBox(new BlockPos(creature.getEntityBoundingBox().minX, creature.getEntityBoundingBox().minY, creature.getEntityBoundingBox().minZ),
                            new BlockPos(creature.getEntityBoundingBox().maxX - 0.001, creature.getEntityBoundingBox().maxY - 0.001, creature.getEntityBoundingBox().maxZ - 0.001))) {
                        Material space = world.getBlockState(block).getMaterial();
                        if (rule.getInWater() && groupMaterial == Material.WATER) {
                            if (space != Material.WATER) fits = false;
                        }
                        else if (space != Material.AIR && space != Material.PLANTS && space != Material.VINE) fits = false;
                    }
                    if (!fits) continue;
                    creature.onInitialSpawn(world.getDifficultyForLocation(groupPos), null);
                    if (world.spawnEntity(creature)) {
                        spawned = true;
                        if (RiftGeneralConfig.spawning.logSpawns) RiftInitialize.logger.info("Spawned {} at {}", name, groupPos);
                    }
                }
                if (spawned) return;
            }
        }
    }

    public boolean matchesHeight(@NotNull Object[] range, int y, int worldHeight, int seaLevel) {
        if (range.length != 2) return false;
        for (int i = 0; i < 2; i++) {
            Object value = range[i];
            int bound;
            if (value instanceof Number number && number.doubleValue() == number.intValue()) {
                bound = number.intValue();
            }
            else if (value instanceof String name) {
                switch (name) {
                    case "MAX_WORLD_HEIGHT" -> bound = worldHeight;
                    case "SEA_LEVEL" -> bound = seaLevel;
                    default -> {
                        return false;
                    }
                }
            }
            else return false;
            if (i == 0 && y < bound) return false;
            if (i == 1 && y > bound) return false;
        }
        return true;
    }

    public boolean isWithin(double x1, double y1, double z1, double x2, double y2, double z2, double radius) {
        double x = x1 - x2;
        double y = y1 - y2;
        double z = z1 - z2;
        return x * x + y * y + z * z <= radius * radius;
    }

    public boolean matches(boolean suitableLand, boolean inWater, boolean inAir, @NotNull Material material) {
        return suitableLand && !material.isLiquid()
                || inWater && material == Material.WATER
                || inAir && material == Material.AIR;
    }

    private boolean matchesBlock(@NotNull IBlockState state, @NotNull List<String> entries) {
        for (String entry : entries) {
            String[] parts = entry.split(":");
            if (parts.length < 2 || state.getBlock().getRegistryName() == null) continue;
            if (!state.getBlock().getRegistryName().toString().equals(parts[0] + ":" + parts[1])) continue;
            if (parts.length == 2 || parts[2].equals("-1") || parts[2].equals(Integer.toString(state.getBlock().getMetaFromState(state)))) return true;
        }
        return false;
    }
}
