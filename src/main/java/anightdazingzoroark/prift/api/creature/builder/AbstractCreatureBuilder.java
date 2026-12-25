package anightdazingzoroark.prift.api.creature.builder;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry;
import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry.MoveDefinition;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;
import anightdazingzoroark.prift.api.creature.CreatureMoveResult;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DetectionRule;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.api.util.QuadConsumer;
import anightdazingzoroark.prift.api.util.TriConsumer;
import anightdazingzoroark.riftlib.particle.ParticleBuilder;
import anightdazingzoroark.riftlib.util.TriFunction;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Function;

//this class defines creature information
public abstract class AbstractCreatureBuilder<T extends AbstractCreatureBuilder<T>> {
    //extremely important
    protected boolean locked;
    @Nullable
    protected AbstractCreatureBuilder<?> defaultPhase;

    //all the following variables are required and must not be null, validated in isValid()
    private Map<RiftCreatureEnums.Stats, Double> stats;
    private Element[] element;
    private RiftCreatureEnums.CreatureCategory creatureCategory;
    private RiftCreatureEnums.CreatureDiet creatureDiet;
    private int[] spawnEggColors;
    private float[] scaleRangeForAge;
    private String tributeItemPartName;
    @NotNull
    private Map<String, MoveDefinition> moves = Map.of();
    @NotNull
    private Map<DetectionRule, MoveDefinition> detectionOwners = Map.of();
    @NotNull
    private List<ImmutablePair<String, CreatureMoveBuilder>> orderedMoves = List.of();
    @NotNull
    private List<CreatureMoveSelectorBuilder.MoveRule> moveRules = List.of();

    private Map<String, MoveDefinition> resolvedMoves = Map.of();
    private Map<DetectionRule, MoveDefinition> resolvedDetectionOwners = Map.of();
    private List<CreatureMoveSelectorBuilder.MoveRule> resolvedMoveRules = List.of();
    @Nullable
    private Integer maximumMoveSlots;
    @Nullable
    private MoveHotbarMeter moveHotbarMeter;
    @Nullable
    private List<String> spawnMoves;
    @Nullable
    private List<String> lockedMoves;
    @Nullable
    private Map<Integer, List<String>> levelupMoves;
    private final Map<String, List<String>> moveAnimations = new LinkedHashMap<>();
    @Nullable
    private Double defaultMoveFadeOutSeconds;
    private final Map<String, Double> moveFadeOutSeconds = new HashMap<>();
    private final Map<String, Map<ChargeupPhase, List<String>>> chargeupMoveAnimations = new LinkedHashMap<>();
    @Nullable
    private CreatureNavigationBuilder navigation;
    @Nullable
    private Boolean preventMovement;
    @Nullable
    private Boolean preventLookingAround;
    @Nullable
    private Map<String, Function<ICreature, Boolean>> setupAnimations;
    @Nullable
    private String phaseEntryAnimation;
    @Nullable
    private QuadConsumer<ICreature, EntityLivingBase, Float, Boolean> onDamageDealt;

    //the following can be left alone
    private float[] mainHitboxSize;
    private Integer maxFallHeight;
    private BiFunction<ICreature, EntityLivingBase, Boolean> retaliateWhenAttacked;
    private Boolean rememberPlayerAttacker;
    private Boolean isNocturnal;
    private Boolean canBeKnockedBack;
    private Boolean flopOnLand;
    private String[] breathableBlocks;
    private Boolean isHerder;
    private Integer maxHerdSize;
    private Integer daysUntilAdult;
    private Boolean fallCreatesImpact;
    private Boolean fallSlowly;
    private Boolean leapDealsContactDamage;
    private Integer leapBasePower;
    private Integer leapCooldown;
    private Integer sprintBasePower;
    private Integer maxSprintTicks;
    private Boolean breakBlocksOnSprint;
    @Nullable
    private TriConsumer<ICreature, Integer, RayTraceResult> onSprintHitEffect;
    private Integer burrowBasePower;
    private Integer burrowCooldown;
    private Integer sprintCooldown;
    @Nullable
    private CreatureDomesticationBuilder domestication;
    private CreatureMoveSelectorBuilder moveSelector = new CreatureMoveSelectorBuilder();
    private boolean moveSelectorConfigured;
    @Nullable
    private Map<String, Integer> blockBreakLevelMap;
    @Nullable
    private Map<String, Object> particles;
    @NotNull
    private Map<String, Function<ICreature, Boolean>> particleConditions = new HashMap<>();
    @Nullable
    private List<String> blockBreakAnimations;
    private List<String> defaultTargetWhitelist;
    private List<String> defaultTargetBlacklist;
    @Nullable
    private BiFunction<ICreature, EntityLivingBase, Boolean> additionalTargetPredicate;
    @Nullable
    private List<String> defaultFleeWhitelist;
    @Nullable
    private List<String> defaultFleeBlacklist;
    private List<Object> defaultFoodItemWhitelist;
    private List<String> defaultFoodItemBlacklist;
    @Nullable
    private List<TriFunction<ICreature, EntityPlayer, EnumHand, Boolean>> interactions;

    @SuppressWarnings("unchecked")
    protected T getThis() {
        return (T) this;
    }

    /**
     * This locks this object so that when accessing any instances of this, it can never be modified ever
     * */
    public void lock() {
        if (this.locked) return;
        if (this.getMoveSelector().getMoveCategorySelector() == null) {
            throw new IllegalArgumentException("A creature move category selector is required");
        }
        if (this.getSpawnMoves().size() > this.getMaximumMoveSlots()) {
            throw new IllegalArgumentException("Spawn moves exceed the maximum move slots");
        }
        for (String name : this.moveAnimations.keySet()) {
            if (CreatureMoveRegistry.getMove(name) == null) {
                throw new IllegalArgumentException("Unknown registered move: " + name);
            }
        }
        for (String name : this.getSpawnMoves()) {
            if (this.getLockedMoves().contains(name)) throw new IllegalArgumentException("Locked moves must be separate from spawn moves: " + name);
            if (!this.getMoveDefinitions().containsKey(name) || this.getMoveAnimations(name).isEmpty()) {
                throw new IllegalArgumentException("Spawn move has no definition or animation mapping: " + name);
            }
        }
        for (String name : this.getLockedMoves()) {
            if (!this.getMoveDefinitions().containsKey(name) || this.getMoveAnimations(name).isEmpty()) {
                throw new IllegalArgumentException("Locked move has no definition or animation mapping: " + name);
            }
        }
        for (Map.Entry<Integer, List<String>> entry : this.getLevelupMoves().entrySet()) {
            for (String name : entry.getValue()) {
                if (this.getLockedMoves().contains(name)) throw new IllegalArgumentException("Locked moves cannot be levelup moves: " + name);
                if (!this.getMoveDefinitions().containsKey(name) || this.getMoveAnimations(name).isEmpty()) {
                    throw new IllegalArgumentException("Levelup move at level " + entry.getKey()
                            + " has no definition or animation mapping: " + name);
                }
            }
        }
        for (CreatureMoveSelectorBuilder.MoveRule rule : this.moveRules) {
            if (rule.moveResult() == CreatureMoveResult.USE_MOVE && !this.getMoveDefinitions().containsKey(rule.moveRuleBuilder().getMoveName())) {
                throw new IllegalArgumentException("No move is registered for rule " + rule.moveRuleBuilder().getMoveName());
            }
        }
        if (this instanceof RiftCreatureBuilder creature) {
            for (CreaturePhaseBuilder phase : creature.getPhaseBuilderMaps().values()) {
                phase.lock();
            }
        }
        if (this.domestication != null) this.domestication.lock();
        for (MoveDefinition move : this.moves.values()) {
            if (!move.moveBuilder().isValid()) throw new IllegalArgumentException("Invalid move: " + move.name());
        }
        for (String name : this.chargeupMoveAnimations.keySet()) {
            MoveDefinition move = this.getMoveDefinitions().get(name);
            if (move == null || move.moveBuilder().getMoveChargeupBuilder() == null) {
                throw new IllegalArgumentException("Charge phase animations require a mapped chargeup move: " + name);
            }
        }
        this.resolvedMoves = this.getMoveDefinitions();
        this.resolvedDetectionOwners = this.getDetectionOwners();
        this.resolvedMoveRules = this.getMoveRules();
        this.moves.values().forEach(move -> move.moveBuilder().lock());
        this.moveSelector = new CreatureMoveSelectorBuilder()
                .setMoveCategorySelector(this.getMoveSelector().getMoveCategorySelector())
                .setMoveRules(this.resolvedMoveRules);
        this.moveSelector.lock();
        this.locked = true;
    }

    /**
     * Called on the server for positive damage after mitigation.
     * Receives the attacker, target, damage amount, and whether the attack made contact.
     * */
    @NotNull
    public T setOnDamageDealt(@NotNull QuadConsumer<ICreature, EntityLivingBase, Float, Boolean> effect) {
        this.checkIfLocked();
        this.onDamageDealt = effect;
        return this.getThis();
    }

    @Nullable
    public QuadConsumer<ICreature, EntityLivingBase, Float, Boolean> getOnDamageDealt() {
        if (this.onDamageDealt == null && this.defaultPhase != null) return this.defaultPhase.getOnDamageDealt();
        return this.onDamageDealt;
    }

    /**
     * One-shot animation played when switching into this phase, including returning to default.
     * */
    @NotNull
    public T setPhaseEntryAnimation(@NotNull String animation) {
        this.checkIfLocked();
        this.phaseEntryAnimation = animation;
        return this.getThis();
    }

    @Nullable
    public String getPhaseEntryAnimation() {
        return this.phaseEntryAnimation;
    }

    /**
     * Set the stats of the creature.
     * Stats are to be on a scale of 0.5-10 with steps of 0.5
     * and will be represented as stars on most UIs
     * */
    public T setStats(double health, double meleeAttack, double elementalAttack, double stamina, double speed) {
        this.checkIfLocked();

        this.stats = Map.of(
                RiftCreatureEnums.Stats.HEALTH, health,
                RiftCreatureEnums.Stats.MELEE_DAMAGE, meleeAttack,
                RiftCreatureEnums.Stats.SPECIAL_DAMAGE, elementalAttack,
                RiftCreatureEnums.Stats.STAMINA, stamina,
                RiftCreatureEnums.Stats.SPEED, speed
        );
        return this.getThis();
    }

    public Map<RiftCreatureEnums.Stats, Double> getStats() {
        if (this.stats == null && this.defaultPhase != null) return this.defaultPhase.getStats();
        return this.stats;
    }

    /**
     * Set the element of this creature, make it mono element
     * */
    public T setCreatureElement(@NotNull Element element) {
        this.checkIfLocked();

        this.element = new Element[]{element};
        return this.getThis();
    }

    /**
     * Same as above, but for dual element
     * */
    public T setCreatureElement(@NotNull Element primaryElement, @NotNull Element secondaryElement) {
        this.checkIfLocked();

        this.element = new Element[]{primaryElement, secondaryElement};
        return this.getThis();
    }

    public Element[] getElement() {
        if (this.element == null && this.defaultPhase != null) return this.defaultPhase.getElement();
        return this.element;
    }

    /**
     * Set category of the species
     * */
    public T setCreatureCategory(@NotNull RiftCreatureEnums.CreatureCategory creatureCategory) {
        this.checkIfLocked();

        this.creatureCategory = creatureCategory;
        return this.getThis();
    }

    public RiftCreatureEnums.CreatureCategory getCreatureCategory() {
        if (this.creatureCategory == null && this.defaultPhase != null) return this.defaultPhase.getCreatureCategory();
        return this.creatureCategory;
    }

    /**
     * Set diet of the species
     * */
    public T setCreatureDiet(@NotNull RiftCreatureEnums.CreatureDiet creatureDiet) {
        this.checkIfLocked();

        this.creatureDiet = creatureDiet;
        return this.getThis();
    }

    public RiftCreatureEnums.CreatureDiet getCreatureDiet() {
        if (this.creatureDiet == null && this.defaultPhase != null) return this.defaultPhase.getCreatureDiet();
        return this.creatureDiet;
    }

    /**
     * Set the colors of the spawn egg for the creature
     * */
    public T setSpawnEggColors(int background, int foreground) {
        this.checkIfLocked();

        this.spawnEggColors = new int[]{background, foreground};
        return this.getThis();
    }

    public int[] getSpawnEggColors() {
        if (this.spawnEggColors == null && this.defaultPhase != null) return this.defaultPhase.getSpawnEggColors();
        return this.spawnEggColors == null ? null : this.spawnEggColors.clone();
    }

    /**
     * Set the range of values for a creature to be scaled by based on their age
     * So babies will be smol, adults will be big
     * */
    public T setScaleRangeForAge(float min, float max) {
        this.checkIfLocked();

        this.scaleRangeForAge = new float[]{min, max};
        return this.getThis();
    }

    public float[] getScaleRangeForAge() {
        if (this.scaleRangeForAge == null && this.defaultPhase != null) return this.defaultPhase.getScaleRangeForAge();
        return this.scaleRangeForAge == null ? null : this.scaleRangeForAge.clone();
    }

    /**
     * "Tribute" items are simply body parts of a creature
     * They're mostly trophies as of now, but will be useful soon...
     * */
    public T setTributeItemPartName(@NotNull String name) {
        this.checkIfLocked();

        this.tributeItemPartName = name;
        return this.getThis();
    }

    public String getTributeItemPartName() {
        if (this.tributeItemPartName == null && this.defaultPhase != null) return this.defaultPhase.getTributeItemPartName();
        return this.tributeItemPartName;
    }

    /**
     * Ordered spawn moves. An individual's current moves are stored separately.
     * */
    @NotNull
    public List<ImmutablePair<String, CreatureMoveBuilder>> getMoves() {
        return java.util.stream.Stream.concat(this.getSpawnMoves().stream(), this.getLockedMoves().stream())
                .map(name -> new ImmutablePair<>(name, this.getMoveDefinitions().get(name).moveBuilder())).toList();
    }

    @NotNull
    public Map<String, MoveDefinition> getMoveDefinitions() {
        if (this.locked) return this.resolvedMoves;
        Map<String, MoveDefinition> definitions = new LinkedHashMap<>();
        if (this.defaultPhase != null) definitions.putAll(this.defaultPhase.getMoveDefinitions());
        for (String name : this.moveAnimations.keySet()) {
            MoveDefinition definition = CreatureMoveRegistry.getMove(name);
            if (definition != null) definitions.put(name, definition);
        }
        definitions.putAll(this.moves);
        return java.util.Collections.unmodifiableMap(definitions);
    }

    /**
     * Keys identify detector instances, rather than comparing detector values.
     * */
    @NotNull
    public Map<DetectionRule, MoveDefinition> getDetectionOwners() {
        if (this.locked) return this.resolvedDetectionOwners;
        return CreatureMoveUtil.indexDetectionOwners(this.getMoveDefinitions());
    }

    /**
     * Ordered AI policies, including sprint and leap policies without a named move.
     * */
    @NotNull
    public List<CreatureMoveSelectorBuilder.MoveRule> getMoveRules() {
        if (this.locked) return this.resolvedMoveRules;
        List<CreatureMoveSelectorBuilder.MoveRule> rules = new ArrayList<>();
        for (MoveDefinition definition : this.getMoveDefinitions().values()) {
            for (MoveRuleBuilder rule : definition.rules()) {
                rules.add(new CreatureMoveSelectorBuilder.MoveRule(CreatureMoveResult.USE_MOVE, rule));
            }
        }
        List<CreatureMoveSelectorBuilder.MoveRule> policies = this.moveRules;
        if (!this.moveSelectorConfigured && this.defaultPhase != null) policies = this.defaultPhase.getMoveRules();
        for (CreatureMoveSelectorBuilder.MoveRule rule : policies) {
            if (rule.moveResult() != CreatureMoveResult.USE_MOVE) rules.add(rule);
        }
        return List.copyOf(rules);
    }

    /**
     * The number of interchangeable moves an individual may hold, excluding locked moves.
     * */
    public T setMaximumMoveSlots(int maximumMoveSlots) {
        this.checkIfLocked();
        if (maximumMoveSlots < 0) throw new IllegalArgumentException("Maximum move slots cannot be negative");
        this.maximumMoveSlots = maximumMoveSlots;
        return this.getThis();
    }

    public int getMaximumMoveSlots() {
        if (this.maximumMoveSlots == null && this.defaultPhase != null) return this.defaultPhase.getMaximumMoveSlots();
        return this.maximumMoveSlots == null ? this.orderedMoves.size() : this.maximumMoveSlots;
    }

    /**
     * Replace the move hotbar separator with a meter for a client-synced integer property.
     * The color is RGB (0xRRGGBB).
     */
    public T setMoveHotbarMeter(@NotNull String property, int minimum, int maximum, int color) {
        this.checkIfLocked();
        if (property.isBlank()) throw new IllegalArgumentException("A move hotbar meter requires a property name");
        if (minimum >= maximum) throw new IllegalArgumentException("Meter maximum must exceed its minimum");
        this.moveHotbarMeter = new MoveHotbarMeter(property, minimum, maximum, color);
        return this.getThis();
    }

    @Nullable
    public MoveHotbarMeter getMoveHotbarMeter() {
        if (this.moveHotbarMeter == null && this.defaultPhase != null) return this.defaultPhase.getMoveHotbarMeter();
        return this.moveHotbarMeter;
    }

    public record MoveHotbarMeter(@NotNull String property, int minimum, int maximum, int color) {}

    /**
     * Assign moves to the creature that it will always spawn with
     * */
    public T setSpawnMoves(@NotNull String... moves) {
        this.checkIfLocked();
        List<String> names = List.of(moves);
        if (names.stream().distinct().count() != names.size()) {
            throw new IllegalArgumentException("Spawn moves cannot contain duplicates");
        }
        this.spawnMoves = names;
        return this.getThis();
    }

    @NotNull
    public List<String> getSpawnMoves() {
        if (this.spawnMoves != null) return this.spawnMoves;
        if (this.defaultPhase != null) return this.defaultPhase.getSpawnMoves();
        return this.orderedMoves.stream().map(ImmutablePair::getKey).toList();
    }

    /**
     * Always-equipped moves outside the normal slot allowance.
     * */
    public T setLockedMoves(@NotNull String... moves) {
        this.checkIfLocked();
        List<String> names = List.of(moves);
        if (names.stream().anyMatch(String::isBlank) || names.stream().distinct().count() != names.size()) {
            throw new IllegalArgumentException("Locked move names must be nonblank and unique");
        }
        this.lockedMoves = names;
        return this.getThis();
    }

    @NotNull
    public List<String> getLockedMoves() {
        if (this.lockedMoves != null) return this.lockedMoves;
        if (this.defaultPhase != null) return this.defaultPhase.getLockedMoves();
        return List.of();
    }

    /**
     * Replace the level-to-moves schedule for future levelup learning.
     * Multiple moves may be assigned to one level, in the supplied list order.
     * The schedule is independent of spawn moves and maximum equipped move slots;
     * setting it does not teach or equip any moves.
     * */
    public T setLevelupMoves(@NotNull Map<Integer, List<String>> levelupMoves) {
        this.checkIfLocked();

        Map<Integer, List<String>> movesByLevel = new TreeMap<>();
        for (Map.Entry<Integer, List<String>> entry : levelupMoves.entrySet()) {
            if (entry.getKey() < 1) throw new IllegalArgumentException("Levelup move levels must be at least 1");
            List<String> names = List.copyOf(entry.getValue());
            if (names.stream().anyMatch(String::isBlank)) {
                throw new IllegalArgumentException("Levelup move names cannot be blank");
            }
            if (names.stream().distinct().count() != names.size()) {
                throw new IllegalArgumentException("Levelup moves cannot contain duplicates at level " + entry.getKey());
            }
            movesByLevel.put(entry.getKey(), names);
        }
        this.levelupMoves = Collections.unmodifiableMap(movesByLevel);
        return this.getThis();
    }

    /**
     * Immutable schedule in ascending level order, with immutable move lists.
     * */
    @NotNull
    public Map<Integer, List<String>> getLevelupMoves() {
        if (this.levelupMoves == null && this.defaultPhase != null) return this.defaultPhase.getLevelupMoves();
        return this.levelupMoves == null ? Map.of() : this.levelupMoves;
    }

    /**
     * Each setup animation loops while its own condition holds in the active phase.
     */
    public T setSetupAnimations(@NotNull Map<String, Function<ICreature, Boolean>> animations) {
        this.checkIfLocked();
        if (animations.keySet().stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Setup animation names cannot be blank");
        }
        this.setupAnimations = Map.copyOf(animations);
        return this.getThis();
    }

    @NotNull
    public Map<String, Function<ICreature, Boolean>> getSetupAnimations() {
        if (this.setupAnimations == null && this.defaultPhase != null) return this.defaultPhase.getSetupAnimations();
        return this.setupAnimations == null ? Map.of() : this.setupAnimations;
    }

    /**
     * Disable idle head turns and the look animation while preserving move aiming.
     */
    public T setPreventLookingAround() {
        this.checkIfLocked();
        this.preventLookingAround = true;
        return this.getThis();
    }

    public boolean getPreventLookingAround() {
        if (this.preventLookingAround == null && this.defaultPhase != null) return this.defaultPhase.getPreventLookingAround();
        return Boolean.TRUE.equals(this.preventLookingAround);
    }

    /**
     * Stop all movement while this phase is active, including movement from rider input.
     * */
    public T setPreventMovement() {
        this.checkIfLocked();
        this.preventMovement = true;
        return this.getThis();
    }

    public boolean getPreventMovement() {
        if (this.preventMovement == null && this.defaultPhase != null) return this.defaultPhase.getPreventMovement();
        return Boolean.TRUE.equals(this.preventMovement);
    }

    /**
     * Map a shared move to this creature's animation suffixes (or complete animation names).
     * */
    public T setMoveAnimations(@NotNull String moveName, @NotNull String... animations) {
        this.checkIfLocked();
        if (animations.length == 0 || java.util.Arrays.stream(animations).anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("A move requires at least one animation");
        }
        this.moveAnimations.put(moveName, List.of(animations));
        return this.getThis();
    }

    @NotNull
    public List<String> getMoveAnimations(@NotNull String moveName) {
        List<String> animations = this.moveAnimations.get(moveName);
        if (animations == null && this.defaultPhase != null) return this.defaultPhase.getMoveAnimations(moveName);
        return animations == null ? List.of() : animations;
    }

    /**
     * Set the fade after the named moves. Omit the names to set the default for this phase.
     */
    public T setMoveFadeOutSeconds(double seconds, @NotNull String... moveNames) {
        this.checkIfLocked();
        if (seconds < 0D) throw new IllegalArgumentException("Move fade duration cannot be negative");
        if (moveNames.length == 0) this.defaultMoveFadeOutSeconds = seconds;
        for (String moveName : moveNames) this.moveFadeOutSeconds.put(moveName, seconds);
        return this.getThis();
    }

    public double getMoveFadeOutSeconds(@NotNull String moveName) {
        Double seconds = this.moveFadeOutSeconds.getOrDefault(moveName, this.defaultMoveFadeOutSeconds);
        if (seconds != null) return seconds;
        return this.defaultPhase == null ? 0.15D : this.defaultPhase.getMoveFadeOutSeconds(moveName);
    }

    @NotNull
    public List<String> getMoveAnimations(@NotNull String moveName, @NotNull ChargeupPhase phase) {
        Map<ChargeupPhase, List<String>> phases = this.chargeupMoveAnimations.get(moveName);
        if (phases == null && this.defaultPhase != null) phases = this.defaultPhase.chargeupMoveAnimations.get(moveName);
        if (phases != null && phases.containsKey(phase)) return phases.get(phase);
        return this.getMoveAnimations(moveName).stream().map(name -> name + "_" + phase.name().toLowerCase()).toList();
    }

    /**
     * Set main hitbox size, which for now manage collisions with entity
     * */
    public T setMainHitboxSize(float width, float height) {
        this.checkIfLocked();

        this.mainHitboxSize = new float[]{width, height};
        return this.getThis();
    }

    public float[] getMainHitboxSize() {
        if (this.mainHitboxSize == null && this.defaultPhase != null) return this.defaultPhase.getMainHitboxSize();
        return this.mainHitboxSize == null ? new float[]{1f, 1f} : this.mainHitboxSize.clone();
    }

    /**
     * Set how many blocks this creature can safely fall. Any further and
     * it will take standard minecraft fall damage
     * */
    public T setMaxFallHeight(int maxFallHeight) {
        this.checkIfLocked();
        if (this.getFallSlowly()) {
            //todo: replace w logger
            System.out.println("This creature is set to fall slowly! This will be ignored");
            return this.getThis();
        }
        if (maxFallHeight < 0) throw new IllegalArgumentException("Maximum fall height cannot be negative!");

        this.maxFallHeight = maxFallHeight;
        return this.getThis();
    }

    public int getMaxFallHeight() {
        if (this.maxFallHeight == null && this.defaultPhase != null) return this.defaultPhase.getMaxFallHeight();
        return this.maxFallHeight == null ? 3 : this.maxFallHeight;
    }

    /**
     * Makes this creature create a damaging impact ray when it lands after falling.
     * */
    public T setFallCreatesImpact() {
        return this.setFallCreatesImpact(true);
    }

    public T setFallCreatesImpact(boolean value) {
        this.checkIfLocked();
        if (value && this.getFallSlowly()) {
            //todo: replace w logger
            System.out.println("This creature is set to fall slowly! This will be ignored");
            return this.getThis();
        }

        this.fallCreatesImpact = value;
        return this.getThis();
    }

    public boolean getFallCreatesImpact() {
        if (this.fallCreatesImpact == null && this.defaultPhase != null) return this.defaultPhase.getFallCreatesImpact();
        return Boolean.TRUE.equals(this.fallCreatesImpact);
    }

    /**
     * Make it so that this creature falls down slowly similar to vanilla chickens
     * and be immune to fall damage
     * */
    public T setFallSlowly() {
        return this.setFallSlowly(true);
    }

    public T setFallSlowly(boolean value) {
        this.checkIfLocked();

        this.fallSlowly = value;
        if (value) this.fallCreatesImpact = false;
        return this.getThis();
    }

    public boolean getFallSlowly() {
        if (this.fallSlowly == null && this.defaultPhase != null) return this.defaultPhase.getFallSlowly();
        return Boolean.TRUE.equals(this.fallSlowly);
    }

    /**
     * Enable damage on entity contact when the creature is leaping.
     */
    public T setLeapDealsContactDamage() {
        return this.setLeapDealsContactDamage(10);
    }

    public T setLeapDealsContactDamage(int basePower) {
        this.checkIfLocked();
        this.leapDealsContactDamage = true;
        this.leapBasePower = basePower;
        return this.getThis();
    }

    public boolean getLeapDealsContactDamage() {
        if (this.leapDealsContactDamage == null && this.defaultPhase != null) return this.defaultPhase.getLeapDealsContactDamage();
        return Boolean.TRUE.equals(this.leapDealsContactDamage);
    }

    public int getLeapBasePower() {
        if (this.leapBasePower == null && this.defaultPhase != null) return this.defaultPhase.getLeapBasePower();
        return this.leapBasePower == null ? 10 : this.leapBasePower;
    }

    /**
     * Set the cooldown for leaping.
     */
    public T setLeapCooldown(int leapCooldown) {
        this.checkIfLocked();
        this.leapCooldown = leapCooldown;
        return this.getThis();
    }

    public int getLeapCooldown() {
        if (this.leapCooldown == null && this.defaultPhase != null) return this.defaultPhase.getLeapCooldown();
        return this.leapCooldown == null ? 300 : this.leapCooldown;
    }

    /**
     * Set the base power of this creature's sprint attack. By default it's 10.
     * */
    public T setSprintBasePower(int sprintBasePower) {
        this.checkIfLocked();

        this.sprintBasePower = sprintBasePower;
        return this.getThis();
    }

    public int getSprintBasePower() {
        if (this.sprintBasePower == null && this.defaultPhase != null) return this.defaultPhase.getSprintBasePower();
        return this.sprintBasePower == null ? 10 : this.sprintBasePower;
    }

    /**
     * Sets the time limit for AI and ridden sprints. Defaults to 60 ticks.
     * */
    @NotNull
    public T setMaxSprintTicks(int ticks) {
        this.checkIfLocked();
        if (ticks < 1) throw new IllegalArgumentException("Sprint duration must be positive");
        this.maxSprintTicks = ticks;
        return this.getThis();
    }

    public int getMaxSprintTicks() {
        if (this.maxSprintTicks == null && this.defaultPhase != null) return this.defaultPhase.getMaxSprintTicks();
        return this.maxSprintTicks == null ? 60 : this.maxSprintTicks;
    }

    /**
     * Controls automatic block breaking during sprints. Custom impact effects still run.
     * */
    @NotNull
    public T setBreakBlocksOnSprint(boolean value) {
        this.checkIfLocked();
        this.breakBlocksOnSprint = value;
        return this.getThis();
    }

    public boolean getBreakBlocksOnSprint() {
        if (this.breakBlocksOnSprint == null && this.defaultPhase != null) return this.defaultPhase.getBreakBlocksOnSprint();
        return this.breakBlocksOnSprint == null || this.breakBlocksOnSprint;
    }

    /**
     * Runs on the server once per living target after damage and knockback, and once
     * per continuous solid block contact. Receives the creature, elapsed sprint ticks
     * including the impact tick, and the hit result.
     */
    @NotNull
    public T setOnSprintHitEffect(@NotNull TriConsumer<ICreature, Integer, RayTraceResult> effect) {
        this.checkIfLocked();
        this.onSprintHitEffect = effect;
        return this.getThis();
    }

    @Nullable
    public TriConsumer<ICreature, Integer, RayTraceResult> getOnSprintHitEffect() {
        if (this.onSprintHitEffect == null && this.defaultPhase != null) return this.defaultPhase.getOnSprintHitEffect();
        return this.onSprintHitEffect;
    }

    /** Set the power of the Neutral burrow emergence attack. Defaults to 10. */
    @NotNull
    public T setBurrowBasePower(int basePower) {
        this.checkIfLocked();
        if (basePower < 0) throw new IllegalArgumentException("Burrow base power cannot be negative!");
        this.burrowBasePower = basePower;
        return this.getThis();
    }

    public int getBurrowBasePower() {
        if (this.burrowBasePower == null && this.defaultPhase != null) return this.defaultPhase.getBurrowBasePower();
        return this.burrowBasePower == null ? 10 : this.burrowBasePower;
    }

    @NotNull
    public T setBurrowCooldown(int ticks) {
        this.checkIfLocked();
        if (ticks < 0) throw new IllegalArgumentException("Burrow cooldown cannot be negative!");
        this.burrowCooldown = ticks;
        return this.getThis();
    }

    public int getBurrowCooldown() {
        if (this.burrowCooldown == null && this.defaultPhase != null) return this.defaultPhase.getBurrowCooldown();
        return this.burrowCooldown == null ? 300 : this.burrowCooldown;
    }

    /**
     * Set the cooldown for when this creature sprints, by default its 300 ticks or 15 seconds
     * */
    public T setSprintCooldown(int sprintCooldown) {
        this.checkIfLocked();

        this.sprintCooldown = sprintCooldown;
        return this.getThis();
    }

    public int getSprintCooldown() {
        if (this.sprintCooldown == null && this.defaultPhase != null) return this.defaultPhase.getSprintCooldown();
        return this.sprintCooldown == null ? 300 : this.sprintCooldown;
    }

    /**
     * Add an interaction checked before the standard creature interactions.
     * Return true when handled, or false to continue to the next interaction.
     * Called on both sides; callbacks must guard server-only changes.
     * */
    @NotNull
    public T addInteraction(@NotNull TriFunction<ICreature, EntityPlayer, EnumHand, Boolean> interaction) {
        this.checkIfLocked();
        if (this.interactions == null) this.interactions = new ArrayList<>();
        this.interactions.add(interaction);
        return this.getThis();
    }

    @NotNull
    public List<TriFunction<ICreature, EntityPlayer, EnumHand, Boolean>> getInteractions() {
        if (this.interactions == null && this.defaultPhase != null) return this.defaultPhase.getInteractions();
        if (this.interactions == null) return List.of();
        return List.copyOf(this.interactions);
    }

    /**
     * Make creature fight back if attacked
     * */
    public T setRetaliateWhenAttacked() {
        this.checkIfLocked();

        return this.setRetaliateWhenAttacked((creature, target) -> true);
    }

    public T setRetaliateWhenAttacked(@NotNull BiFunction<ICreature, EntityLivingBase, Boolean> retaliateWhenAttacked) {
        this.checkIfLocked();
        this.retaliateWhenAttacked = retaliateWhenAttacked;
        return this.getThis();
    }

    @Nullable
    public BiFunction<ICreature, EntityLivingBase, Boolean> getRetaliateWhenAttacked() {
        if (this.retaliateWhenAttacked == null && this.defaultPhase != null) return this.defaultPhase.getRetaliateWhenAttacked();
        return this.retaliateWhenAttacked;
    }

    /**
     * If this creature retaliates when attacked, setting this will make it so that when a player
     * attacks this, they will remember that player and always be hostile to them.
     * */
    public T setRememberPlayerAttacker() {
        this.checkIfLocked();
        this.rememberPlayerAttacker = true;
        return this.getThis();
    }

    public boolean getRememberPlayerAttacker() {
        if (this.rememberPlayerAttacker == null && this.defaultPhase != null) return this.defaultPhase.getRememberPlayerAttacker();
        return Boolean.TRUE.equals(this.rememberPlayerAttacker);
    }

    /**
     * Make creature nocturnal
     * */
    public T setIsNocturnal() {
        this.checkIfLocked();

        this.isNocturnal = true;
        return this.getThis();
    }

    public boolean getIsNocturnal() {
        if (this.isNocturnal == null && this.defaultPhase != null) return this.defaultPhase.getIsNocturnal();
        return Boolean.TRUE.equals(this.isNocturnal);
    }

    /**
     * Make it so the creature can be knocked back
     * */
    public T setCanBeKnockedBack() {
        return this.setCanBeKnockedBack(true);
    }

    public T setCanBeKnockedBack(boolean value) {
        this.checkIfLocked();

        this.canBeKnockedBack = value;
        return this.getThis();
    }

    public boolean getCanBeKnockedBack() {
        if (this.canBeKnockedBack == null && this.defaultPhase != null) return this.defaultPhase.getCanBeKnockedBack();
        return Boolean.TRUE.equals(this.canBeKnockedBack);
    }

    /**
     * Make creature flop on land, effectively making them waterbound
     * */
    public T setFlopOnLand() {
        return this.setFlopOnLand(true);
    }

    public T setFlopOnLand(boolean value) {
        this.checkIfLocked();

        this.flopOnLand = value;
        return this.getThis();
    }

    public boolean getFlopOnLand() {
        if (this.flopOnLand == null && this.defaultPhase != null) return this.defaultPhase.getFlopOnLand();
        return Boolean.TRUE.equals(this.flopOnLand);
    }

    /**
     * Set which blocks a creature can breathe in. If left alone, just air is considered
     * */
    public T setBreathableBlocks(@NotNull String... breathableBlocks) {
        this.checkIfLocked();
        for (String blockName : breathableBlocks) {
            if (blockName.isBlank()) {
                throw new IllegalArgumentException("A breathable block name cannot be null or blank!");
            }
        }

        this.breathableBlocks = breathableBlocks.clone();
        return this.getThis();
    }

    @NotNull
    public String[] getBreathableBlocks() {
        if (this.breathableBlocks == null && this.defaultPhase != null) return this.defaultPhase.getBreathableBlocks();
        return this.breathableBlocks == null ? new String[]{"minecraft:air"} : this.breathableBlocks.clone();
    }

    /**
     * Allows creature to perform herding
     * */
    public T setIsHerder() {
        return this.setIsHerder(4);
    }

    /**
     * Similar to above, but maximum total herd size, including the leader, is defined.
     * */
    public T setIsHerder(int herdSize) {
        this.checkIfLocked();
        if (herdSize < 2) throw new IllegalArgumentException("Maximum herd size must be at least 2!");

        this.isHerder = true;
        this.maxHerdSize = herdSize;
        return this.getThis();
    }

    public boolean isHerder() {
        if (this.isHerder == null && this.defaultPhase != null) return this.defaultPhase.isHerder();
        return Boolean.TRUE.equals(this.isHerder);
    }

    public int getMaxHerdSize() {
        if (this.maxHerdSize == null && this.defaultPhase != null) return this.defaultPhase.getMaxHerdSize();
        return this.maxHerdSize == null ? 0 : this.maxHerdSize;
    }

    /**
     * Set how this creature is domesticated and which features become available after taming.
     * Leaving this unset makes the creature untameable.
     */
    public T setDomestication(@NotNull CreatureDomesticationBuilder domestication) {
        this.checkIfLocked();
        if (!domestication.isValid()) throw new IllegalArgumentException("Creature domestication builder is invalid!");

        this.domestication = domestication;
        return this.getThis();
    }

    @Nullable
    public CreatureDomesticationBuilder getDomestication() {
        if (this.domestication == null && this.defaultPhase != null) return this.defaultPhase.getDomestication();
        return this.domestication;
    }

    /**
     * Set how long the creature spends as a baby
     * */
    public T setDaysUntilAdult(int value) {
        this.checkIfLocked();

        this.daysUntilAdult = value;
        return this.getThis();
    }

    public int getDaysUntilAdult() {
        if (this.daysUntilAdult == null && this.defaultPhase != null) return this.defaultPhase.getDaysUntilAdult();
        return this.daysUntilAdult == null ? 1 : this.daysUntilAdult;
    }

    /**
     * Set how the creature can navigate in the world.
     * */
    public T setNavigation(@NotNull CreatureNavigationBuilder navigation) {
        this.checkIfLocked();

        navigation.lock();
        this.navigation = navigation;
        return this.getThis();
    }

    @NotNull
    public CreatureNavigationBuilder getNavigation() {
        if (this.navigation == null && this.defaultPhase != null) return this.defaultPhase.getNavigation();
        if (this.navigation == null) throw new IllegalStateException("Creature navigation is not configured!");
        return this.navigation;
    }

    /**
     * Set how this creature chooses moves when it is not being controlled by a rider.
     * */
    public T setMoveSelector(@NotNull CreatureMoveSelectorBuilder moveSelector) {
        this.checkIfLocked();

        List<CreatureMoveSelectorBuilder.MoveRule> policies = moveSelector.getMoveRules();
        Map<String, MoveDefinition> moves = CreatureMoveUtil.groupMoveRules(this.moves, policies);
        Map<DetectionRule, MoveDefinition> owners = CreatureMoveUtil.indexDetectionOwners(moves);
        moveSelector.lock();
        this.moveSelectorConfigured = true;
        this.moveSelector = moveSelector;
        this.moves = moves;
        this.detectionOwners = owners;
        this.moveRules = List.copyOf(policies);
        return this.getThis();
    }

    @NotNull
    public CreatureMoveSelectorBuilder getMoveSelector() {
        if (!this.locked && !this.moveSelectorConfigured && this.defaultPhase != null) return this.defaultPhase.getMoveSelector();
        return this.moveSelector;
    }

    /**
     * Set the animation suffixes used to clear blocks independently of moves. One is chosen per use.
     * The blockBreakEffect animation message marks the impact; otherwise blocks break at the end.
     */
    @NotNull
    public T setBlockBreakAnimations(@NotNull String... animations) {
        this.checkIfLocked();
        if (animations.length == 0 || java.util.Arrays.stream(animations).anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Block breaking requires at least one nonblank animation!");
        }

        this.blockBreakAnimations = List.of(animations);
        return this.getThis();
    }

    @NotNull
    public List<String> getBlockBreakAnimations() {
        if (this.blockBreakAnimations == null && this.defaultPhase != null) return this.defaultPhase.getBlockBreakAnimations();
        return this.blockBreakAnimations == null ? List.of() : this.blockBreakAnimations;
    }

    public T addBlockBreakLevel(@NotNull String tool, int level) {
        this.checkIfLocked();

        if (level < 0) throw new IllegalArgumentException("Block Harvest level cannot be negative!");

        if (this.blockBreakLevelMap == null) this.blockBreakLevelMap = new HashMap<>();
        this.blockBreakLevelMap.put(tool, level);
        return this.getThis();
    }

    @Nullable
    public Map<String, Integer> getBlockBreakLevelMap() {
        if (this.blockBreakLevelMap == null && this.defaultPhase != null) return this.defaultPhase.getBlockBreakLevelMap();
        if (this.blockBreakLevelMap == null) return null;
        return Map.copyOf(this.blockBreakLevelMap);
    }

    /**
     * Add a new particle using its identifier from a particle json that will always play on a creature
     * */
    public T addParticle(@NotNull String locator, @NotNull String particleIdentifier) {
        return this.addParticle(locator, particleIdentifier, creature -> true);
    }

    /** Adds a particle identifier that emits while the condition is true. */
    public T addParticle(@NotNull String locator, @NotNull String particleIdentifier,
                         @NotNull Function<ICreature, Boolean> condition) {
        this.checkIfLocked();
        if (this.particles == null) this.particles = new HashMap<>();
        this.particles.put(locator, particleIdentifier);
        this.particleConditions.put(locator, condition);
        return this.getThis();
    }

    /**
     * Add a new particle using a particle builder that will always play on a creature
     * */
    public T addParticle(@NotNull String locator, @NotNull ParticleBuilder particleBuilder) {
        return this.addParticle(locator, particleBuilder, creature -> true);
    }

    /** Adds a particle builder that emits while the condition is true. */
    public T addParticle(@NotNull String locator, @NotNull ParticleBuilder particleBuilder,
                         @NotNull Function<ICreature, Boolean> condition) {
        this.checkIfLocked();
        if (this.particles == null) this.particles = new HashMap<>();
        this.particles.put(locator, particleBuilder);
        this.particleConditions.put(locator, condition);
        return this.getThis();
    }

    @Nullable
    public Map<String, Object> getParticles() {
        if (this.particles == null && this.defaultPhase != null) return this.defaultPhase.getParticles();
        if (this.particles == null) return null;
        return Map.copyOf(this.particles);
    }

    @NotNull
    public Function<ICreature, Boolean> getParticleCondition(@NotNull String locator) {
        if (this.particles == null && this.defaultPhase != null) return this.defaultPhase.getParticleCondition(locator);
        return this.particleConditions.getOrDefault(locator, creature -> true);
    }

    /**
     * Add conditions that targets must meet when the creature searches for targets.
     */
    @NotNull
    public T setAdditionalTargetPredicate(@NotNull BiFunction<ICreature, EntityLivingBase, Boolean> additionalTargetPredicate) {
        this.checkIfLocked();
        this.additionalTargetPredicate = additionalTargetPredicate;
        return this.getThis();
    }

    @NotNull
    public BiFunction<ICreature, EntityLivingBase, Boolean> getAdditionalTargetPredicate() {
        if (this.additionalTargetPredicate == null && this.defaultPhase != null) return this.defaultPhase.getAdditionalTargetPredicate();
        if (this.additionalTargetPredicate == null) return (creature, target) -> true;
        return this.additionalTargetPredicate;
    }

    /**
     * Put a new entry in the whitelist for entities to attack or
     * a list defined in lists.json. This will be the default
     * value in the associated config.
     * */
    public T addDefaultTargetWhitelistEntry(@NotNull String entry) {
        this.checkIfLocked();

        if (this.defaultTargetWhitelist == null) this.defaultTargetWhitelist = new ArrayList<>();
        this.defaultTargetWhitelist.add(entry);

        return this.getThis();
    }

    public boolean hasDefaultTargetWhitelist() {
        return this.getDefaultTargetWhitelist() != null;
    }

    @Nullable
    public List<String> getDefaultTargetWhitelist() {
        if (this.defaultTargetWhitelist == null && this.defaultPhase != null) return this.defaultPhase.getDefaultTargetWhitelist();
        if (this.defaultTargetWhitelist == null) return null;
        return List.copyOf(this.defaultTargetWhitelist);
    }

    /**
     * Put a new entry in the blacklist for entities to attack or
     * a list defined in lists.json. This will be the default
     * value in the associated config.
     * */
    public T addDefaultTargetBlacklistEntry(@NotNull String entry) {
        this.checkIfLocked();

        if (this.defaultTargetBlacklist == null) this.defaultTargetBlacklist = new ArrayList<>();
        this.defaultTargetBlacklist.add(entry);

        return this.getThis();
    }

    public boolean hasDefaultTargetBlacklist() {
        return this.getDefaultTargetBlacklist() != null;
    }

    @Nullable
    public List<String> getDefaultTargetBlacklist() {
        if (this.defaultTargetBlacklist == null && this.defaultPhase != null) return this.defaultPhase.getDefaultTargetBlacklist();
        if (this.defaultTargetBlacklist == null) return null;
        return List.copyOf(this.defaultTargetBlacklist);
    }

    /**
     * Add an entity id or target group as a default flee whitelist entry in the creature config.
     */
    @NotNull
    public T addDefaultFleeWhitelistEntry(@NotNull String entry) {
        this.checkIfLocked();

        if (this.defaultFleeWhitelist == null) this.defaultFleeWhitelist = new ArrayList<>();
        this.defaultFleeWhitelist.add(entry);

        return this.getThis();
    }

    public boolean hasDefaultFleeWhitelist() {
        return this.getDefaultFleeWhitelist() != null;
    }

    @Nullable
    public List<String> getDefaultFleeWhitelist() {
        if (this.defaultFleeWhitelist == null && this.defaultPhase != null) return this.defaultPhase.getDefaultFleeWhitelist();
        if (this.defaultFleeWhitelist == null) return null;
        return List.copyOf(this.defaultFleeWhitelist);
    }

    /**
     * Add an entity id or target group as a default flee blacklist entry in the creature config.
     */
    @NotNull
    public T addDefaultFleeBlacklistEntry(@NotNull String entry) {
        this.checkIfLocked();

        if (this.defaultFleeBlacklist == null) this.defaultFleeBlacklist = new ArrayList<>();
        this.defaultFleeBlacklist.add(entry);

        return this.getThis();
    }

    public boolean hasDefaultFleeBlacklist() {
        return this.getDefaultFleeBlacklist() != null;
    }

    @Nullable
    public List<String> getDefaultFleeBlacklist() {
        if (this.defaultFleeBlacklist == null && this.defaultPhase != null) return this.defaultPhase.getDefaultFleeBlacklist();
        if (this.defaultFleeBlacklist == null) return null;
        return List.copyOf(this.defaultFleeBlacklist);
    }

    /**
     * Put a new entry in the whitelist for food items to consume or
     * a list defined in lists.json. This will be the default value
     * in the associated config.
     * */
    public T addDefaultFoodItemWhitelistEntry(@NotNull RiftCreatureFood entry) {
        this.checkIfLocked();

        if (this.defaultFoodItemWhitelist == null) this.defaultFoodItemWhitelist = new ArrayList<>();
        this.defaultFoodItemWhitelist.add(entry);

        return this.getThis();
    }

    public T addDefaultFoodItemWhitelistEntry(@NotNull String listName) {
        this.checkIfLocked();

        if (this.defaultFoodItemWhitelist == null) this.defaultFoodItemWhitelist = new ArrayList<>();
        this.defaultFoodItemWhitelist.add(listName);

        return this.getThis();
    }

    public boolean hasDefaultFoodItemWhitelist() {
        return this.getDefaultFoodItemWhitelist() != null;
    }

    @Nullable
    public List<Object> getDefaultFoodItemWhitelist() {
        if (this.defaultFoodItemWhitelist == null && this.defaultPhase != null) return this.defaultPhase.getDefaultFoodItemWhitelist();
        if (this.defaultFoodItemWhitelist == null) return null;
        return List.copyOf(this.defaultFoodItemWhitelist);
    }

    /**
     * Put a new entry in the blacklist for food items to consume or
     * a list defined in lists.json. This will be the default value
     * in the associated config.
     * */
    public T addDefaultFoodItemBlacklistEntry(@NotNull String entry) {
        this.checkIfLocked();

        if (this.defaultFoodItemBlacklist == null) this.defaultFoodItemBlacklist = new ArrayList<>();
        this.defaultFoodItemBlacklist.add(entry);

        return this.getThis();
    }

    public boolean hasDefaultFoodItemBlacklist() {
        return this.getDefaultFoodItemBlacklist() != null;
    }

    @Nullable
    public List<String> getDefaultFoodItemBlacklist() {
        if (this.defaultFoodItemBlacklist == null && this.defaultPhase != null) return this.defaultPhase.getDefaultFoodItemBlacklist();
        if (this.defaultFoodItemBlacklist == null) return null;
        return List.copyOf(this.defaultFoodItemBlacklist);
    }

    /**
     * Get validity based on if all params are not null
     * */
    public boolean isValid() {
        return this.getStats() != null
                && this.getElement() != null
                && this.getCreatureCategory() != null
                && this.getCreatureDiet() != null
                && this.getSpawnEggColors() != null
                && this.getScaleRangeForAge() != null
                && this.getMoveSelector().getMoveCategorySelector() != null
                && this.getNavigation().isValid()
                && (this.getDomestication() == null || this.getDomestication().isValid())
                && this.getTributeItemPartName() != null;
    }

    /**
     * Put this on every setter in builder to protect from post-creation editing
     * */
    protected void checkIfLocked() {
        if (this.locked) throw new IllegalCallerException("A setter for a creature builder cannot be called after the creature is created!");
    }
}
