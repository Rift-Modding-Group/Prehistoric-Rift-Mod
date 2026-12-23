package anightdazingzoroark.prift.api.creature.config;

import com.google.gson.annotations.SerializedName;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * meant for each individual creature that has been registered
 * */
public class RiftCreatureConfig {
    // Null means this older config has not yet received its builder defaults.
    @Nullable
    @SerializedName("spawnRules")
    public List<CreatureSpawnRuleBuilder> spawnRules;

    @Nullable
    @SerializedName("breedingFoods")
    public List<String> breedingFoods;

    //individual tame factor that affects taming effectiveness
    //in addition to level
    @SerializedName("tameFactor")
    public Float tameFactor;

    //target groups or individual entities by their id this creature can target
    //target group prioritized first
    @SerializedName("targetWhitelist")
    public List<String> targetWhitelist = new ArrayList<>();

    //target groups or individual entities by their id this creature cannot target
    @SerializedName("targetBlacklist")
    public List<String> targetBlacklist = new ArrayList<>();

    //target groups or individual entity ids this creature flees from instead of targeting
    @SerializedName("fleeWhitelist")
    public List<String> fleeWhitelist = new ArrayList<>();

    //target groups or individual entity ids excluded from configured fleeing
    @SerializedName("fleeBlacklist")
    public List<String> fleeBlacklist = new ArrayList<>();

    //food groups or individual food items this creature can eat
    //individual food items are prioritized over entries w same itemId in groups
    @SerializedName("foodItemWhitelist")
    public List<Object> foodItemWhitelist = new ArrayList<>();

    //food groups or individual food items this creature cannot eat
    //is strings as... well...
    //food group prioritized first
    @SerializedName("foodItemBlacklist")
    public List<String> foodItemBlacklist = new ArrayList<>();
}
