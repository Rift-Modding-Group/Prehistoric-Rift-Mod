package anightdazingzoroark.prift.server.config;

import anightdazingzoroark.prift.RiftInitialize;
import net.minecraftforge.common.config.Config;

@SuppressWarnings("WeakerAccess")
@Config(modid = RiftInitialize.MODID, name = RiftInitialize.MODID+"/general")
public class RiftGeneralConfig {
    @Config.Name("Creature Settings")
    @Config.Comment("Settings specific to creatures from the mod")
    public static final Creatures creatures = new Creatures();

    @Config.Name("Creature Spawning")
    @Config.Comment("Settings specific to creature spawning in the mod")
    public static final Spawning spawning = new Spawning();

    @Config.Name("Invasions")
    @Config.Comment("All eligible dimensions share one invasion schedule.")
    public static final Invasions invasions = new Invasions();

    @Config.Name("World Generation Settings")
    @Config.Comment("Settings specific to world generation in the mod")
    public static final WorldGen worldGen = new WorldGen();

    @Config.Name("Other Settings")
    @Config.Comment("Miscellaneous settings")
    public static final Other other = new Other();

    public static class Creatures {
        @Config.Name("Distance-based AI optimization")
        @Config.Comment({
                "Reduce idle decisions for wild creatures beyond 32, 64 and 96 blocks",
                "from the nearest living non-spectator player. Active combat is unaffected."
        })
        public boolean distanceBasedAI = true;

        @Config.Name("Distance-based creature animations")
        @Config.Comment({
                "Client only. Reuse distant creature poses and geometry between animation updates.",
                "Beyond 32 blocks update once per tick, beyond 64 blocks every other tick.",
                "Riders, active moves and phase transitions keep full animation rates."
        })
        public boolean distanceBasedAnimations = true;

        @Config.Name("Quick egg hatch")
        @Config.Comment("Eggs hatch in five seconds at any temperature. Sacs still require water.")
        public boolean quickEggHatch = false;

        @Config.Name("Mobs killed by wild creatures don't drop loot")
        @Config.Comment({
                "This is here to ensure that lag from frequent item",
                "drops from mobs killed by wild creatures won't occur.",
                "Disable at your own risk."
        })
        public boolean creatureKillNoLoot = true;

        @Config.Name("Maximum Creature Level")
        @Config.Comment({
                "Maximum level that a creature can reach",
                "Note that the mod has been scaled for a maximum level of 10",
                "Anything higher can cause some... issues..."
        })
        @Config.RangeInt(min = 1)
        public int maxLevel = 10;

        @Config.Name("Creature Level-Up Factor")
        @Config.Comment({
                "Level-Up factor that affects how much xp is required for all creatures",
                "to level up. Higher values means more XP required"
        })
        @Config.RangeInt(min = 1)
        public int levelUpFactor = 100;

        @Config.Name("Creature Box Revival Time")
        @Config.Comment("World-time seconds required to revive a boxed creature. 0 or negative revives immediately.")
        @Config.RangeInt(min = 0)
        public int boxRevivalTimeSeconds = 300;
    }

    public static class Spawning {
        @Config.Name("Spawning Interval")
        @Config.Comment("Ticks between natural spawning attempts around players.")
        @Config.RangeInt(min = 1)
        public int interval = 1200;

        @Config.Name("Wild Creature Limit Per Player")
        @Config.Comment({
                "Maximum wild creatures per spawn group near each player.",
                "Counts creatures within 128 blocks horizontally, expanding for larger spawn distances. Set to 0 to disable natural spawning."
        })
        @Config.RangeInt(min = 0)
        public int wildCreatureLimit = 16;

        @Config.Name("Minimum Distance From Players")
        @Config.Comment({
                "Minimum distance a spot has to be from a player so that a wild",
                "creature can spawn there."
        })
        @Config.RangeInt(min = 0)
        public int playerRadius = 24;

        @Config.Name("Dangerous Creature Protection Radius")
        @Config.Comment({
                "The distance from the world spawn for dangerous creatures to not spawn",
                "in for a certain number of days."
        })
        @Config.RangeInt(min = 0)
        public int dangerRadius = 1024;

        @Config.Name("Days Before Dangerous Creatures Spawn Near World Spawn")
        @Config.Comment({
                "How many days it will take until dangerous creatures can start spawning."
        })
        @Config.RangeInt(min = 0)
        public int dangerDays = 3;

        @Config.Name("Dangerous Creatures")
        @Config.Comment({
                "Creatures here will be marked as dangerous, and thus will not spawn within a",
                "specific area for a certain number of days."
        })
        public String[] dangerousCreatures = {"prift:tyrannosaurus", "prift:utahraptor", "prift:megapiranha", "prift:sarcosuchus", "prift:direwolf", "prift:baryonyx", "prift:dilophosaurus", "prift:direbear"};

        @Config.Name("Universal Spawn Blocks")
        @Config.Comment({
                "Blocks that creatures can spawn on top of are to be defined here.",
                "Block identifiers followed by metadata; -1 matches all metadata values."
        })
        public String[] spawnBlocks = {
                "minecraft:grass:0", "minecraft:dirt:-1", "minecraft:gravel:0", "minecraft:sand:-1",
                "minecraft:stone:-1", "minecraft:stained_hardened_clay:-1", "minecraft:snow:-1",
                "minecraft:snow_layer:-1", "biomesoplenty:grass:-1", "biomesoplenty:dirt:-1",
                "biomesoplenty:mud:-1", "biomesoplenty:white_sand:-1", "biomesoplenty:dried_sand:-1",
                "biomesoplenty:ash_block:-1", "biomesoplenty:hard_ice:-1"
        };

        @Config.Name("Log Creature Spawns")
        @Config.Comment("Output creature spawns to the log.")
        public boolean logSpawns = false;
    }

    public static class Invasions {
        @Config.Name("Days Between Invasions")
        @Config.Comment("Minecraft days between invasions, measured by the Overworld calendar.")
        @Config.RangeInt(min = 1)
        public int intervalDays = 30;

        @Config.Name("Invading Creatures")
        @Config.Comment("Creature IDs eligible to invade. Leave empty to disable invasions.")
        public String[] creatures = {"prift:cryodrakon"};

        @Config.Name("Dimension Blacklist")
        @Config.Comment({
                "Dimension IDs where invasions cannot start."
        })
        public int[] dimensionBlacklist = {};
    }

    public static class WorldGen {
        @Config.Name("Rifted Stone Mound Spawn Weight")
        @Config.Comment({
                "Percentage chance per Overworld chunk to attempt a Rifted Stone mound.",
                "Higher values make mounds more likely. 0 disables generation; 100 attempts one in every chunk.",
                "The default weight of 10 gives a 10% chance per chunk.",
                "Mounds only generate on suitable dry terrain with room for the entire mound inside the chunk."
        })
        @Config.RangeInt(min = 0, max = 100)
        public int riftedMoundWeight = 10;

        @Config.Name("Rifted Stone Mound Biomes")
        @Config.Comment({
                "Biomes where Rifted Stone mounds can generate.",
                "Entries containing a colon are biome identifiers, such as minecraft:forest.",
                "Other entries are biome dictionary tags, such as FOREST.",
                "The exact entry \"all\" allows every biome."
        })
        public String[] riftedMoundBiomes = {"all"};

        @Config.Name("Smokenut Bush Generation Weight")
        @Config.Comment({
                "Percentage chance per Overworld chunk to attempt a smokenut bush patch.",
                "Higher values make patches more likely. 0 disables generation; 100 attempts one in every chunk.",
                "The default weight of 13 gives a 13% chance per chunk.",
                "Patches only generate in configured biomes on suitable ground."
        })
        @Config.RangeInt(min = 0, max = 100)
        public int smokenutBushWeight = 13;

        @Config.Name("Smokenut Bush Biomes")
        @Config.Comment({
                "Biomes where smokenut bushes can generate.",
                "Entries containing a colon are biome identifiers, such as minecraft:forest.",
                "Other entries are biome dictionary tags, such as FOREST.",
                "The exact entry \"all\" allows every biome."
        })
        public String[] smokenutBushBiomes = {"FOREST"};

        @Config.Name("Smokenut Bush Concentration")
        @Config.Comment("The number of nearby placement attempts made for each smokenut bush patch.")
        @Config.RangeInt(min = 0, max = 64)
        public int smokenutBushConcentration = 8;
    }

    public static class Other {
        @Config.Name("Let Arthropods drop Hemolymph and Chitin")
        @Config.Comment("Arthropods outside Prehistoric Rift drop 1–3 chitin and 1–3 hemolymph. Burning arthropods drop cooked hemolymph.")
        public boolean dropHemolymph = true;

        @Config.Name("Show Discord join message when opening a world")
        @Config.Comment({
                "Send to anyone who joins the world in chat a message",
                "linking to the official Rift Modding Discord server.",
                "Setting this to false will make me sad :("
        })
        public boolean showJoinDiscordMessage = true;
    }
}
