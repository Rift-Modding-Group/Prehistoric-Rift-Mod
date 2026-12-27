package anightdazingzoroark.prift.server.spawning;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder.SpawnCategory;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureConfig;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.server.config.RiftGeneralConfig;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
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
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RiftCreatureSpawning {
    private static final String SPAWN_CATEGORY = "RiftSpawnCategory";
    private static final Pattern HEIGHT_TOKEN = Pattern.compile("\\G\\s*(MAX_WORLD_HEIGHT|SEA_LEVEL|(?:\\d+(?:\\.\\d*)?|\\.\\d+)|[()+*/-])");
    private final Map<WorldServer, Queue<ChunkPos>> pendingChunks = new HashMap<>();

    public static int spawnLevel(double x, double z, int maxLevel, boolean invader) {
        double level = MathUtil.slopeResult(Math.hypot(x, z), false, 0D, 1024D, 1D, 2D);
        int localLevel = (int) Math.round(Math.clamp(level, 1D, Math.min(10, maxLevel)));
        return invader ? localLevel + RiftInvasion.LEVEL_BONUS : localLevel;
    }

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
        //tick invasions
        if (world.provider.getDimension() == 0 && world.getTotalWorldTime() % 100L == 0L) {
            RiftInvasion.tick(world);
        }
        if (world.playerEntities.isEmpty()) return;
        int sampleInterval = Math.max(1, RiftGeneralConfig.spawning.interval / 20);
        boolean samplePlayers = world.getTotalWorldTime() % sampleInterval == 0;
        ChunkPos pending = null;
        if (chunks != null && world.getTotalWorldTime() % 20 == 0) pending = chunks.poll();
        if ((!samplePlayers && pending == null) || RiftGeneralConfig.spawning.wildCreatureLimit <= 0) return;

        int viewDistance = world.getMinecraftServer().getPlayerList().getViewDistance();
        double maxDistance = Math.clamp(RiftGeneralConfig.spawning.playerRadius + 16D, 64D, viewDistance * 16D);
        // Queued chunks and player samples share each player's remaining slots per category.
        List<SpawnArea> areas = new ArrayList<>();
        for (EntityPlayer player : world.playerEntities) {
            areas.add(new SpawnArea(player.posX, player.posZ, maxDistance, RiftGeneralConfig.spawning.wildCreatureLimit));
        }
        for (Entity entity : world.loadedEntityList) {
            if (entity instanceof RiftCreature creature && creature.isEntityAlive() && !creature.isTamed() && !creature.isNoDespawnRequired()) {
                SpawnCategory category = this.spawnCategory(creature, world.getHeight(), world.getSeaLevel());
                if (category == null) continue;
                for (SpawnArea area : areas) area.count(category, creature.posX, creature.posZ);
            }
        }
        if (areas.stream().allMatch(SpawnArea::isFull)) return;
        if (pending != null) {
            Chunk chunk = world.getChunkProvider().getLoadedChunk(pending.x, pending.z);
            if (chunk != null) this.attemptChunk(world, chunk, areas, maxDistance);
        }
        if (!samplePlayers) return;
        int radius = Math.max(1, (int) Math.ceil(maxDistance / 16D));
        for (SpawnArea area : areas) {
            if (area.isFull()) continue;
            int chunkX = (MathHelper.floor(area.x) >> 4) + world.rand.nextInt(radius * 2 + 1) - radius;
            int chunkZ = (MathHelper.floor(area.z) >> 4) + world.rand.nextInt(radius * 2 + 1) - radius;
            Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
            if (chunk != null) this.attemptChunk(world, chunk, areas, maxDistance);
        }
    }

    private void attemptChunk(@NotNull WorldServer world, @NotNull Chunk chunk, @NotNull List<SpawnArea> areas, double maxDistance) {
        for (int attempt = 0; attempt < 10; attempt++) {
            int x = chunk.x * 16 + world.rand.nextInt(16);
            int z = chunk.z * 16 + world.rand.nextInt(16);
            int height = Math.clamp(chunk.getHeight(new BlockPos(x, 0, z)) + 16, 1, world.getHeight());
            BlockPos pos;
            if (attempt % 2 == 0) pos = world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
            else pos = new BlockPos(x, world.rand.nextInt(height), z);
            IBlockState state = world.getBlockState(pos);
            double spawnY = this.spawnY(world, pos, state);
            double playerRadius = RiftGeneralConfig.spawning.playerRadius;
            if (world.playerEntities.stream().anyMatch(player -> this.isWithin(
                    player.posX, player.posY, player.posZ, pos.getX(), spawnY, pos.getZ(), playerRadius))) continue;
            if (world.playerEntities.stream().noneMatch(player -> this.isWithin(
                    player.posX, player.posY, player.posZ, pos.getX(), spawnY, pos.getZ(), maxDistance))) continue;
            Biome biome = world.getBiome(pos);
            int time = (int) (world.getWorldTime() % 24000L);
            Boolean clearSky = null;
            for (SpawnCategory category : SpawnCategory.values()) {
                if (areas.stream().anyMatch(area -> area.blocksSpawn(category, x + 0.5D, z + 0.5D))) continue;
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
                            boolean matches = true;
                            for (String condition : value.split("&", -1)) {
                                if (!condition.equalsIgnoreCase("all")
                                        && !(condition.startsWith("biome:") && biome.getRegistryName() != null && condition.substring(6).equalsIgnoreCase(biome.getRegistryName().toString()))
                                        && !(condition.startsWith("tag:") && BiomeDictionary.getTypes(biome).stream().anyMatch(type -> type.getName().equalsIgnoreCase(condition.substring(4))))) {
                                    matches = false;
                                    break;
                                }
                            }
                            if (matches && negative) excluded = true;
                            if (matches && !negative) included = true;
                        }
                        if (!included || excluded) continue;
                        IBlockState below = world.getBlockState(pos.down());
                        boolean land = rule.getOnLand() && (this.matchesBlock(below, Arrays.asList(RiftGeneralConfig.spawning.spawnBlocks)) || this.matchesBlock(below, rule.getSpawnBlocksWhitelist()))
                                && !this.matchesBlock(below, rule.getSpawnBlocksBlacklist());
                        if (!this.matches(land, rule.getInWater(), rule.getInAir(), state.getMaterial())) continue;
                        if (rule.getMustSeeSky()) {
                            if (clearSky == null) clearSky = this.hasClearSky(world, pos, world.getHeight());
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
                                && Arrays.asList(RiftGeneralConfig.spawning.dangerousCreatures).contains(RiftInitialize.MODID + ":" + creatureName)) continue;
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
                    if (areas.stream().anyMatch(area -> area.blocksSpawn(category, groupX + 0.5D, groupZ + 0.5D))) continue;
                    BlockPos groupPos = new BlockPos(groupX, pos.getY(), groupZ);
                    if (!world.isBlockLoaded(groupPos) || world.getBiome(groupPos) != biome) continue;
                    IBlockState groupState = world.getBlockState(groupPos);
                    Material groupMaterial = groupState.getMaterial();
                    IBlockState groupBelow = world.getBlockState(groupPos.down());
                    boolean groupLand = rule.getOnLand() && (this.matchesBlock(groupBelow, Arrays.asList(RiftGeneralConfig.spawning.spawnBlocks))
                            || this.matchesBlock(groupBelow, rule.getSpawnBlocksWhitelist())) && !this.matchesBlock(groupBelow, rule.getSpawnBlocksBlacklist());
                    if (!this.matches(groupLand, rule.getInWater(), rule.getInAir(), groupMaterial)) continue;
                    if (rule.getMustSeeSky() && !this.hasClearSky(world, groupPos, world.getHeight())) continue;
                    double groupY = this.spawnY(world, groupPos, groupState);
                    if (world.playerEntities.stream().anyMatch(player -> this.isWithin(
                            player.posX, player.posY, player.posZ, groupPos.getX(), groupY, groupPos.getZ(), playerRadius))) continue;
                    RiftCreature creature = RiftCreatureRegistry.createCreature(world, selected.getKey());
                    creature.setPosition(groupX + 0.5, groupY, groupZ + 0.5);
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
                        else if (!this.isClearSpace(space, groupLand && block.getY() == groupPos.getY())) fits = false;
                    }
                    if (!fits) continue;
                    creature.onInitialSpawn(world.getDifficultyForLocation(groupPos), null);
                    creature.getEntityData().setString(SPAWN_CATEGORY, category.name());
                    if (world.spawnEntity(creature)) {
                        for (SpawnArea area : areas) area.count(category, creature.posX, creature.posZ);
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
            BigDecimal bound;
            if (value instanceof Number number && number.doubleValue() == number.intValue()) {
                bound = BigDecimal.valueOf(number.intValue());
            }
            else if (value instanceof String expression) {
                if (expression.equals("MAX_WORLD_HEIGHT")) bound = BigDecimal.valueOf(worldHeight);
                else if (expression.equals("SEA_LEVEL")) bound = BigDecimal.valueOf(seaLevel);
                else {
                    Matcher tokens = HEIGHT_TOKEN.matcher(expression);
                    ArrayDeque<BigDecimal> values = new ArrayDeque<>();
                    ArrayDeque<Character> operators = new ArrayDeque<>();
                    operators.push('(');
                    boolean expectingValue = true;
                    int depth = 0;
                    int end = 0;
                    try {
                        while (true) {
                            boolean found = tokens.find();
                            String token;
                            if (found) {
                                token = tokens.group(1);
                                end = tokens.end();
                            }
                            else {
                                if (!expression.substring(end).isBlank() || depth != 0) return false;
                                token = ")";
                            }
                            if (token.equals("(") && expectingValue) {
                                operators.push('(');
                                depth++;
                            }
                            else if ((token.equals("+") || token.equals("-")) && expectingValue) {
                                operators.push(token.equals("-") ? 'n' : 'p');
                            }
                            else if (Character.isDigit(token.charAt(0)) || token.charAt(0) == '.'
                                    || token.equals("MAX_WORLD_HEIGHT") || token.equals("SEA_LEVEL")) {
                                if (!expectingValue) return false;
                                if (token.equals("MAX_WORLD_HEIGHT")) values.push(BigDecimal.valueOf(worldHeight));
                                else if (token.equals("SEA_LEVEL")) values.push(BigDecimal.valueOf(seaLevel));
                                else values.push(new BigDecimal(token));
                                expectingValue = false;
                            }
                            else {
                                if (expectingValue || token.equals("(")) return false;
                                char incoming = token.charAt(0);
                                if (incoming == ')' && found && --depth < 0) return false;
                                int precedence = switch (incoming) {
                                    case '*', '/' -> 2;
                                    case '+', '-' -> 1;
                                    default -> 0;
                                };
                                while (!operators.isEmpty() && operators.peek() != '(') {
                                    char operator = operators.peek();
                                    int currentPrecedence = switch (operator) {
                                        case 'n', 'p' -> 3;
                                        case '*', '/' -> 2;
                                        default -> 1;
                                    };
                                    if (incoming != ')' && currentPrecedence < precedence) break;
                                    operators.pop();
                                    BigDecimal right = values.pop();
                                    if (operator == 'n') values.push(right.negate());
                                    else if (operator == 'p') values.push(right);
                                    else {
                                        BigDecimal left = values.pop();
                                        values.push(switch (operator) {
                                            case '+' -> left.add(right);
                                            case '-' -> left.subtract(right);
                                            case '*' -> left.multiply(right);
                                            case '/' -> left.divide(right, MathContext.DECIMAL128);
                                            default -> throw new IllegalArgumentException();
                                        });
                                    }
                                }
                                if (incoming == ')') {
                                    if (operators.isEmpty()) return false;
                                    operators.pop();
                                }
                                else {
                                    operators.push(incoming);
                                    expectingValue = true;
                                }
                            }
                            if (!found) break;
                        }
                        if (values.size() != 1 || !operators.isEmpty()) return false;
                        bound = values.pop();
                    }
                    catch (ArithmeticException | IllegalArgumentException | java.util.NoSuchElementException exception) {
                        return false;
                    }
                }
            }
            else return false;
            int comparison = BigDecimal.valueOf(y).compareTo(bound);
            if (i == 0 && comparison < 0) return false;
            if (i == 1 && comparison > 0) return false;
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

    protected double spawnY(@NotNull IBlockAccess world, @NotNull BlockPos pos, @NotNull IBlockState state) {
        if (state.getMaterial() != Material.SNOW) return pos.getY();
        // The surface search skips snow layers. Stand on their collision surface, not their visual top.
        AxisAlignedBB snow = state.getCollisionBoundingBox(world, pos);
        return snow == null ? pos.getY() : pos.getY() + snow.maxY;
    }

    protected boolean hasClearSky(@NotNull IBlockAccess world, @NotNull BlockPos pos, int height) {
        for (int y = pos.getY(); y < height; y++) {
            Material above = world.getBlockState(new BlockPos(pos.getX(), y, pos.getZ())).getMaterial();
            if (!this.isClearSpace(above, y == pos.getY()) && above != Material.LEAVES
                    && above != Material.GLASS && above != Material.WATER) return false;
        }
        return true;
    }

    protected boolean isClearSpace(@NotNull Material material, boolean atLandSurface) {
        return material == Material.AIR || material == Material.PLANTS || material == Material.VINE
                || atLandSurface && material == Material.SNOW;
    }

    @Nullable
    protected SpawnCategory spawnCategory(@NotNull RiftCreature creature, int worldHeight, int seaLevel) {
        NBTTagCompound data = creature.getEntityData();
        String saved = data.getString(SPAWN_CATEGORY);
        for (SpawnCategory category : SpawnCategory.values()) {
            if (category.name().equals(saved)) return category;
        }

        // Older saves lack the original rule. Prefer a matching height for species with cave variants.
        List<CreatureSpawnRuleBuilder> rules = creature.getCreatureConfig().spawnRules;
        if (rules == null) return null;
        SpawnCategory fallback = null;
        for (CreatureSpawnRuleBuilder rule : rules) {
            if (rule == null || rule.getCategory() == null) continue;
            if (fallback == null) fallback = rule.getCategory();
            if (rule.getYLevelRange() != null && this.matchesHeight(rule.getYLevelRange(), MathHelper.floor(creature.posY), worldHeight, seaLevel)) {
                fallback = rule.getCategory();
                break;
            }
        }
        if (fallback != null) data.setString(SPAWN_CATEGORY, fallback.name());
        return fallback;
    }

    protected static class SpawnArea {
        private final double x;
        private final double z;
        private final double radiusSquared;
        private final EnumMap<SpawnCategory, Integer> remaining = new EnumMap<>(SpawnCategory.class);

        public SpawnArea(double x, double z, double maxDistance, int limit) {
            this.x = x;
            this.z = z;
            // Allow for group members offset by up to four blocks on each axis and block centering.
            double radius = Math.max(128D, maxDistance + 7D);
            this.radiusSquared = radius * radius;
            for (SpawnCategory category : SpawnCategory.values()) this.remaining.put(category, limit);
        }

        private boolean contains(double x, double z) {
            double dx = x - this.x;
            double dz = z - this.z;
            return dx * dx + dz * dz <= this.radiusSquared;
        }

        public void count(@NotNull SpawnCategory category, double x, double z) {
            int slots = this.remaining.get(category);
            if (slots > 0 && this.contains(x, z)) this.remaining.put(category, slots - 1);
        }

        public boolean isFull() {
            return this.remaining.values().stream().allMatch(slots -> slots <= 0);
        }

        public boolean blocksSpawn(@NotNull SpawnCategory category, double x, double z) {
            return this.remaining.get(category) <= 0 && this.contains(x, z);
        }
    }
}
