package anightdazingzoroark.prift.api.creature.builder;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.AbstractPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.BooleanPropertyValue;
import anightdazingzoroark.riftlib.nbtStorageUser.propertyValue.IntegerPropertyValue;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.RayTraceResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.Map;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.BiFunction;

public class RiftCreatureBuilder extends AbstractCreatureBuilder<RiftCreatureBuilder> {
    private String creatureName;
    private List<CreatureSpawnRuleBuilder> spawnRules = List.of();
    private final Map<String, CreaturePhaseBuilder> creaturePhaseBuilderMap = new LinkedHashMap<>();
    @Nullable
    private Map<String, AbstractPropertyValue<?>> propertyValueMap;
    @Nullable
    private Consumer<ICreature> updateEffect;
    private Map<String, BiFunction<ICreature, DamageSource, Double>> hitboxTagDamageInfo;
    private float fleeSearchDistance = 16f;
    @Nullable
    private BiPredicate<ICreature, EntityLivingBase> fleePredicate;
    private boolean setPanicOnHit;
    @Nullable
    private CometDive cometDive;

    @Nullable
    private Breeding breeding;
    private List<String> breedingFoods = List.of();

    public RiftCreatureBuilder setBreeding(@NotNull Breeding breeding, @NotNull String... foods) {
        this.checkIfLocked();
        this.breeding = breeding;
        this.breedingFoods = List.of(foods);
        return this;
    }

    @Nullable
    public Breeding getBreeding() {
        return this.breeding;
    }

    @NotNull
    public List<String> getBreedingFoods() {
        return this.breedingFoods;
    }

    /** Set the default natural spawning rules for this species. */
    public RiftCreatureBuilder setSpawnRules(@NotNull CreatureSpawnRuleBuilder... spawnRules) {
        this.checkIfLocked();
        this.spawnRules = List.of(spawnRules);
        return this;
    }

    @NotNull
    public List<CreatureSpawnRuleBuilder> getSpawnRules() {
        return this.spawnRules;
    }

    /**
     * Set the name of the species of the creature, is to be required
     * */
    public RiftCreatureBuilder setName(String name) {
        this.checkIfLocked();

        this.creatureName = name;
        return this;
    }

    public String getName() {
        return this.creatureName;
    }

    public String getLocalizedName() {
        return I18n.format("entity."+this.creatureName+".name");
    }

    /**
     * Make the creature flee matching nearby entities while the predicate is satisfied.
     * The predicate can include conditions such as health and whether a herder is currently solitary.
     */
    public RiftCreatureBuilder setFleeBehavior(float searchDistance, @NotNull BiPredicate<ICreature, EntityLivingBase> fleePredicate) {
        this.checkIfLocked();
        if (searchDistance <= 0f) throw new IllegalArgumentException("Flee search distance must be greater than 0!");

        this.fleeSearchDistance = searchDistance;
        this.fleePredicate = fleePredicate;
        return this;
    }

    public float getFleeSearchDistance() {
        return this.fleeSearchDistance;
    }

    @Nullable
    public BiPredicate<ICreature, EntityLivingBase> getFleePredicate() {
        return this.fleePredicate;
    }

    /**
     * Make the creature panic when hit, like most vanilla animals
     * */
    public RiftCreatureBuilder setPanicOnHit() {
        this.checkIfLocked();

        this.setPanicOnHit = true;
        return this;
    }

    public boolean getPanicOnHit() {
        return this.setPanicOnHit;
    }

    /**
     * A creature's "phase" implies change in appearance, usable moves, and stats
     * Creatures can change between phases depending on different things
     * The builder that is used to define the creature is treated as a phase called ""
     * */
    public RiftCreatureBuilder addPhase(@NotNull String phaseName, @NotNull CreaturePhaseBuilder phaseBuilder) {
        this.checkIfLocked();

        if (phaseName.isBlank()) throw new IllegalArgumentException("A named phase cannot be blank");
        if (this.creaturePhaseBuilderMap.containsValue(phaseBuilder)) {
            throw new IllegalArgumentException("A phase builder can only be registered once");
        }
        this.creaturePhaseBuilderMap.put(phaseName, phaseBuilder.setPhaseName(phaseName));
        phaseBuilder.defaultPhase = this;
        return this;
    }

    public Map<String, CreaturePhaseBuilder> getPhaseBuilderMaps() {
        return Collections.unmodifiableMap(this.creaturePhaseBuilderMap);
    }

    //-----for additional values to this creature. they do sync from server to client, but they do not persist.-----
    public RiftCreatureBuilder registerIntegerValue(@NotNull String name, int initVal) {
        this.checkIfLocked();

        if (this.propertyValueMap == null) this.propertyValueMap = new HashMap<>();
        this.propertyValueMap.put(name, new IntegerPropertyValue(name, initVal));
        return this;
    }

    public RiftCreatureBuilder registerBooleanValue(@NotNull String name, boolean initVal) {
        this.checkIfLocked();

        if (this.propertyValueMap == null) this.propertyValueMap = new HashMap<>();
        this.propertyValueMap.put(name, new BooleanPropertyValue(name, initVal));
        return this;
    }

    @Nullable
    public Map<String, AbstractPropertyValue<?>> getPropertyValueMap() {
        return this.propertyValueMap;
    }

    //-----additional values end here-----
    /**
     * Update effects are extra stuff that happens with the creature every tick
     * */
    public RiftCreatureBuilder setUpdateEffect(@NotNull Consumer<ICreature> onUpdate) {
        this.checkIfLocked();

        this.updateEffect = onUpdate;
        return this;
    }

    @Nullable
    public Consumer<ICreature> getUpdateEffect() {
        return this.updateEffect;
    }

    /**
     * Set hitbox information on the creature
     * */
    public RiftCreatureBuilder setHitboxInformation() {
        this.checkIfLocked();

        this.hitboxTagDamageInfo = Map.of();
        return this;
    }

    public RiftCreatureBuilder setHitboxInformation(@NotNull Map<String, BiFunction<ICreature, DamageSource, Double>> hitboxTagDamageInfo) {
        this.checkIfLocked();

        this.hitboxTagDamageInfo = hitboxTagDamageInfo;
        return this;
    }

    @Nullable
    public Map<String, BiFunction<ICreature, DamageSource, Double>> getHitboxInformation() {
        return this.hitboxTagDamageInfo;
    }

    /**
     * Enables a crash landing on invasion and a single telegraphed dive at low health in the wild.
     * Mostly for the Cryodrakon
     * */
    @NotNull
    public RiftCreatureBuilder setCometDive(float healthFraction, int radius, @NotNull BiConsumer<ICreature, RayTraceResult> onImpact) {
        this.checkIfLocked();
        this.cometDive = new CometDive(healthFraction, radius, onImpact);
        return this;
    }

    @Nullable
    public CometDive getCometDive() {
        return this.cometDive;
    }

    public record CometDive(float healthFraction, int radius, @NotNull BiConsumer<ICreature, RayTraceResult> onImpact) {}
}
