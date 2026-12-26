package anightdazingzoroark.prift.server.entity.creature.info;

import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry.MoveDefinition;
import anightdazingzoroark.prift.api.creature.CreatureMoveResult;
import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.server.effect.RiftParalysisEffect;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.creature.RiftCreatureRegistry;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeType;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder.MoveRule;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DetectionRule;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.server.entity.creatureMoves.moveResult.MoveResult;
import anightdazingzoroark.prift.server.entity.creatureMoves.CreatureMoveHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
* A creature's moves are to be stored and managed here
* */
public class CreatureMoveStorage {
    //creature builder will be used to determine the moves
    private RiftCreatureBuilder creatureType;
    private final Map<String, List<String>> learnedMoves = new HashMap<>();
    private final Map<String, List<String>> moveBanks = new HashMap<>();
    private final Map<String, EnumSet<CreatureMoveResult>> disabledAttackActions = new HashMap<>();
    private int checkedLevelupLevel = -1;
    //cooldowns of the moves that are used
    private final Map<String, Integer> moveCooldowns = new HashMap<>();
    private final Map<String, Integer> moveMaximumCooldowns = new HashMap<>();
    // Only the equipped rules are stable. Eligibility is evaluated against live state each tick.
    private static final SelectionRule[] NO_RULES = new SelectionRule[0];
    @Nullable
    private List<ImmutablePair<String, CreatureMoveBuilder>> equippedMoves;
    @Nullable
    private SelectionRule[] selectionRules;
    @NotNull
    private SelectionRule[] targetlessRules = NO_RULES;
    private final List<ImmutablePair<MoveRule, Integer>> eligibleMoves = new ArrayList<>();
    private final List<String> selectedNames = new ArrayList<>();
    @Nullable
    private MoveRule repeatedAiMoveRule;
    private int remainingAiMoveUses;
    //the phase of the creature that has this
    @NotNull
    private String creaturePhase = "";
    //the name of the move that is currently being used
    @NotNull
    private String currentMove = "";
    @NotNull
    private String currentMovePhase = "";
    private long currentMoveUseId;
    @Nullable
    private ChargeupPhase currentMoveChargeupPhase;
    private int currentMoveChargeUpTicks;
    private int currentMoveReleaseTicks;
    private int currentMoveBuildup;
    public boolean currentMoveHitTarget;
    private boolean currentMoveHitEffectFired;
    private boolean currentMoveEndEffectFired;
    private boolean currentMoveReleaseRequested;

    // Only live server creatures attach listeners. Client countdowns and saved creatures stay local.
    @NotNull
    private Runnable storageChanged = () -> {};
    @NotNull
    private Consumer<ActiveMove> activeMoveChanged = move -> {};

    //-----initialization stuff starts here-----
    /**
     * to be used upon initialization
     * */
    public void setCreatureUser(@Nullable RiftCreatureBuilder creatureUser) {
        boolean changed = this.creatureType != creatureUser;
        if (changed) {
            this.resetAiMoveRepeats();
            this.invalidateMoveSelection();
            this.learnedMoves.clear();
            this.moveBanks.clear();
            this.disabledAttackActions.clear();
            this.checkedLevelupLevel = -1;
            this.creaturePhase = "";
            this.clearCurrentMove();
        }
        this.creatureType = creatureUser;
        if (creatureUser != null) {
            this.learnedMoves.putIfAbsent("", creatureUser.getSpawnMoves());
            creatureUser.getPhaseBuilderMaps().forEach((name, phase) -> this.learnedMoves.putIfAbsent(name, phase.getSpawnMoves()));
        }
        if (changed) this.storageChanged.run();
    }

    /**
     * validate initialization
     * */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean isInitialized() {
        return this.creatureType != null;
    }
    //-----initialization stuff ends here-----

    //-----manage currently usable moves-----
    /**
     * Update list of usable moves. To be ticked on creature it is attached to
     * */
    public void updateUsableMoves(@NotNull RiftCreature creature, @Nullable EntityLivingBase target) {
        this.eligibleMoves.clear();
        if (!this.isInitialized() || !this.currentMove.isEmpty()) return;

        if (this.selectionRules == null) {
            AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(this.creaturePhase);
            if (configuration == null) return;
            List<SelectionRule> all = new ArrayList<>();
            List<SelectionRule> targetless = new ArrayList<>();
            for (MoveRule rule : configuration.getMoveRules()) {
                if (!this.isAttackActionEnabled(this.creaturePhase, rule.moveResult())) continue;
                MoveRuleBuilder policy = rule.moveRuleBuilder();
                CreatureMoveBuilder move = null;
                if (rule.moveResult() == CreatureMoveResult.USE_MOVE) {
                    move = this.getUsableMoveBuilder(this.creaturePhase, policy.getMoveName());
                    if (move == null) continue;
                }

                List<DetectionRule> detection = policy.getDetectionRules();
                // Contact and animated attacks may approach before checking their range.
                if (move != null && move.getRequireFindTargetToUse() && !policy.getDontPathToTarget()
                        && (move.getMakesContact() || detection.stream().anyMatch(AnimatedHitboxDetectionRule.class::isInstance))) {
                    detection = List.of();
                }
                int tier = move != null && policy.getMoveCategory() == MoveCategory.STATUS ? 0 : 1;
                boolean needsStamina = MoveResult.valueOf(rule.moveResult().name()).staminaConsumption(move) > 0f;
                SelectionRule candidate = new SelectionRule(ImmutablePair.of(rule, tier), move, needsStamina, detection);
                all.add(candidate);
                if (move != null && !move.getRequireFindTargetToUse() && detection.isEmpty()) targetless.add(candidate);
            }
            this.selectionRules = all.toArray(NO_RULES);
            this.targetlessRules = targetless.toArray(NO_RULES);
        }

        SelectionRule[] candidates = target != null && target.isEntityAlive() ? this.selectionRules : this.targetlessRules;
        if (candidates.length == 0 || creature.isBeingRidden() || creature.isStaggered()) return;
        this.selectedNames.clear();
        MoveCategory[] categories = null;
        int bestTier = 1;
        boolean exhausted = creature.getStamina() <= 0f;
        for (SelectionRule candidate : candidates) {
            int tier = candidate.choice().getRight();
            if (tier > bestTier || exhausted && candidate.needsStamina()) continue;
            MoveRule rule = candidate.choice().getLeft();
            MoveRuleBuilder policy = rule.moveRuleBuilder();
            String name = policy.getMoveName();
            if (this.moveCooldowns.containsKey(name)) continue;
            // Alternative rules give a named move only one chance in the random pool.
            if (candidate.move() != null && this.selectedNames.contains(name)) continue;
            if (tier != 0) {
                if (categories == null) {
                    categories = this.getMoveConfiguration(this.creaturePhase).getMoveSelector()
                            .getMoveCategorySelector().apply(creature, target);
                }
                boolean matches = false;
                for (MoveCategory category : categories) {
                    if (category == policy.getMoveCategory()) {
                        matches = true;
                        break;
                    }
                }
                if (!matches) continue;
            }
            if (!policy.getPriorityPredicate().apply(creature, target)) continue;
            if (candidate.move() != null && !candidate.move().getCanUse().apply(creature)) continue;
            if (!candidate.detection().isEmpty()
                    && !CreatureMoveHelper.targetMatchesAnyDetectionRule(candidate.detection(), creature, target)) continue;
            if (rule.moveResult() == CreatureMoveResult.LEAP
                    && creature.getCreaturePathNavigate().hasSafeDownwardWalkingPathTo(target)) continue;

            if (candidate.move() != null) {
                this.selectedNames.add(name);
                if (this.repeatedAiMoveRule != null && this.repeatedAiMoveRule.moveRuleBuilder().getMoveName().equals(name)) {
                    this.repeatedAiMoveRule = rule;
                }
            }
            if (tier < bestTier) {
                this.eligibleMoves.clear();
                bestTier = tier;
            }
            this.eligibleMoves.add(candidate.choice());
        }
    }

    @Nullable
    public ImmutablePair<MoveRule, Integer> getBestMoveRuleUnmounted(@Nullable MoveRule preferredMoveRule) {
        if (this.eligibleMoves.isEmpty()) return null;
        if (this.eligibleMoves.size() == 1) return this.eligibleMoves.getFirst();
        ImmutablePair<MoveRule, Integer> preferred = null;
        for (int i = 0; i < this.eligibleMoves.size(); i++) {
            ImmutablePair<MoveRule, Integer> choice = this.eligibleMoves.get(i);
            if (this.remainingAiMoveUses > 0 && choice.getLeft().equals(this.repeatedAiMoveRule)) return choice;
            if (choice.getLeft().equals(preferredMoveRule)) preferred = choice;
        }
        if (preferred != null) return preferred;
        return this.eligibleMoves.get(ThreadLocalRandom.current().nextInt(this.eligibleMoves.size()));
    }

    /**
     * Record a paid AI move start, after pathing and stamina checks have succeeded.
     * Approaches do not advance an offensive repeat sequence.
     */
    public void recordAiMoveUse(@NotNull MoveRuleBuilder rule) {
        if (this.repeatedAiMoveRule != null && this.remainingAiMoveUses > 0
                && this.repeatedAiMoveRule.moveRuleBuilder().getMoveName().equals(rule.getMoveName())) {
            this.remainingAiMoveUses--;
            if (this.remainingAiMoveUses == 0) this.repeatedAiMoveRule = null;
        }
        else {
            this.remainingAiMoveUses = rule.getAdditionalAIUses();
            if (this.remainingAiMoveUses > 0) {
                this.repeatedAiMoveRule = new MoveRule(CreatureMoveResult.USE_MOVE, rule);
            }
            else this.repeatedAiMoveRule = null;
        }
    }

    public void resetAiMoveRepeats() {
        this.repeatedAiMoveRule = null;
        this.remainingAiMoveUses = 0;
    }


    /**
     * This is to be used by creatures when on their own
     * */
    @NotNull
    public List<ImmutablePair<String, CreatureMoveBuilder>> getUsableMoves() {
        return this.getUsableMoves(this.creaturePhase);
    }

    @NotNull
    public List<ImmutablePair<String, CreatureMoveBuilder>> getUsableMoves(@NotNull String phase) {
        boolean currentPhase = phase.equals(this.creaturePhase);
        if (currentPhase && this.equippedMoves != null) return this.equippedMoves;
        AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
        if (configuration == null) return List.of();
        Map<String, MoveDefinition> definitions = configuration.getMoveDefinitions();
        List<ImmutablePair<String, CreatureMoveBuilder>> moves = java.util.stream.Stream.concat(
                        this.learnedMoves.getOrDefault(phase, configuration.getSpawnMoves()).stream(),
                        configuration.getLockedMoves().stream())
                .filter(definitions::containsKey)
                .map(name -> ImmutablePair.of(name, definitions.get(name).moveBuilder())).toList();
        if (currentPhase) this.equippedMoves = moves;
        return moves;
    }

    @NotNull
    public List<String> getMoveBank() {
        return this.getMoveBank(this.creaturePhase);
    }

    @NotNull
    public List<String> getMoveBank(@NotNull String phase) {
        return this.moveBanks.getOrDefault(phase, List.of());
    }

    @NotNull
    public String getCreaturePhase() {
        return this.creaturePhase;
    }

    /** Add every eligible levelup move without changing the equipped slots. */
    public boolean unlockLevelupMoves(int level) {
        if (!this.isInitialized() || level == this.checkedLevelupLevel) return false;
        boolean changed = false;
        for (String phase : this.learnedMoves.keySet()) {
            AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
            if (configuration == null) continue;
            List<String> equipped = this.learnedMoves.get(phase);
            List<String> bank = new ArrayList<>(this.moveBanks.getOrDefault(phase, List.of()));
            for (Map.Entry<Integer, List<String>> entry : configuration.getLevelupMoves().entrySet()) {
                if (entry.getKey() > level) continue;
                for (String name : entry.getValue()) {
                    if (configuration.getMoveDefinitions().containsKey(name) && !configuration.getLockedMoves().contains(name)
                            && !equipped.contains(name) && !bank.contains(name)) {
                        bank.add(name);
                        changed = true;
                    }
                }
            }
            this.moveBanks.put(phase, List.copyOf(bank));
        }
        this.checkedLevelupLevel = level;
        if (changed) this.storageChanged.run();
        return changed;
    }

    /** Exchange two occupied slots without changing the number of equipped moves. */
    public boolean swapMoves(boolean sourceBank, int sourceIndex, boolean destinationBank, int destinationIndex) {
        return this.swapMoves(this.creaturePhase, sourceBank, sourceIndex, destinationBank, destinationIndex);
    }

    public boolean swapMoves(@NotNull String phase, boolean sourceBank, int sourceIndex, boolean destinationBank, int destinationIndex) {
        AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
        if (configuration == null) return false;
        if (!this.isInitialized() || !this.currentMove.isEmpty() || sourceIndex < 0 || destinationIndex < 0) return false;
        List<String> equipped = new ArrayList<>(this.getUsableMoves(phase).stream().map(ImmutablePair::getKey).toList());
        List<String> bank = new ArrayList<>(this.getMoveBank(phase));
        List<String> source = sourceBank ? bank : equipped;
        List<String> destination = destinationBank ? bank : equipped;
        if (sourceIndex >= source.size() || destinationIndex >= destination.size()) return false;
        if (sourceBank == destinationBank && sourceIndex == destinationIndex) return false;
        String move = source.get(sourceIndex);
        String replacement = destination.get(destinationIndex);
        if (configuration.getLockedMoves().contains(move) || configuration.getLockedMoves().contains(replacement)) return false;
        source.set(sourceIndex, replacement);
        destination.set(destinationIndex, move);
        this.setMoves(phase, equipped);
        this.moveBanks.put(phase, List.copyOf(bank));
        return true;
    }

    private void invalidateMoveSelection() {
        this.equippedMoves = null;
        this.selectionRules = null;
        this.targetlessRules = NO_RULES;
        this.eligibleMoves.clear();
        this.selectedNames.clear();
    }

    /** Replace an individual's moves without modifying its species or shared move definitions. */
    public void setMoves(@NotNull List<String> moves) {
        this.setMoves(this.creaturePhase, moves);
    }

    public void setMoves(@NotNull String phase, @NotNull List<String> moves) {
        AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
        if (configuration == null) throw new IllegalArgumentException("Unknown creature phase: " + phase);
        List<String> interchangeableMoves = moves.stream().filter(name -> !configuration.getLockedMoves().contains(name)).toList();
        if (interchangeableMoves.size() != configuration.getMaximumMoveSlots()) {
            throw new IllegalArgumentException("Every interchangeable move slot must be filled");
        }
        if (moves.stream().distinct().count() != moves.size()) {
            throw new IllegalArgumentException("A creature cannot hold duplicate moves");
        }
        for (String name : moves) {
            if (!configuration.getMoveDefinitions().containsKey(name) || configuration.getMoveAnimations(name).isEmpty()) {
                throw new IllegalArgumentException("Move has no definition or animation mapping for this creature: " + name);
            }
        }
        List<String> previousMoves = this.learnedMoves.getOrDefault(phase, configuration.getSpawnMoves());
        if (phase.equals(this.currentMovePhase) && !this.currentMove.isEmpty() && !interchangeableMoves.equals(previousMoves)) {
            throw new IllegalStateException("The active move must finish before equipped moves can change");
        }
        if (phase.equals(this.creaturePhase) && !interchangeableMoves.equals(previousMoves)) {
            this.resetAiMoveRepeats();
            this.invalidateMoveSelection();
        }
        List<String> bank = new ArrayList<>(this.moveBanks.getOrDefault(phase, List.of()));
        for (String name : previousMoves) {
            if (!interchangeableMoves.contains(name) && !configuration.getLockedMoves().contains(name) && !bank.contains(name)) bank.add(name);
        }
        bank.removeAll(interchangeableMoves);
        bank.removeAll(configuration.getLockedMoves());
        this.moveBanks.put(phase, List.copyOf(bank));
        this.learnedMoves.put(phase, interchangeableMoves);
        this.storageChanged.run();
    }

    public int getMaximumMoveSlots() {
        return this.getMaximumMoveSlots(this.creaturePhase);
    }

    public int getMaximumMoveSlots(@NotNull String phase) {
        AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
        return configuration == null ? 0 : configuration.getMaximumMoveSlots() + configuration.getLockedMoves().size();
    }

    public void setCreaturePhase(@NotNull String phase) {
        if (this.getMoveConfiguration(phase) == null) throw new IllegalArgumentException("Unknown creature phase: " + phase);
        if (phase.equals(this.creaturePhase)) return;
        this.resetAiMoveRepeats();
        this.invalidateMoveSelection();
        this.creaturePhase = phase;
        this.storageChanged.run();
    }

    @Nullable
    public AbstractCreatureBuilder<?> getMoveConfiguration(@NotNull String phase) {
        if (!this.isInitialized()) return null;
        if (phase.isEmpty()) return this.creatureType;
        return this.creatureType.getPhaseBuilderMaps().get(phase);
    }

    @Nullable
    public CreatureMoveBuilder getMoveBuilderCurrentMove() {
        if (this.currentMove.isEmpty()) return null;
        return this.getUsableMoveBuilder(this.currentMovePhase, this.currentMove);
    }

    @Nullable
    public CreatureMoveBuilder getUsableMoveBuilder(@NotNull String moveName) {
        String phase = !this.currentMove.isEmpty() && moveName.equals(this.currentMove) ? this.currentMovePhase : this.creaturePhase;
        return this.getUsableMoveBuilder(phase, moveName);
    }

    @Nullable
    public CreatureMoveBuilder getUsableMoveBuilder(@NotNull String phaseName, @NotNull String moveName) {
        AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phaseName);
        if (configuration == null || !configuration.getLockedMoves().contains(moveName)
                && !this.learnedMoves.getOrDefault(phaseName, configuration.getSpawnMoves()).contains(moveName)) return null;
        MoveDefinition definition = configuration.getMoveDefinitions().get(moveName);
        return definition == null ? null : definition.moveBuilder();
    }

    //-----currently used move management-----
    //---general moves---
    @NotNull
    public String getCurrentMove() {
        return this.currentMove;
    }

    @NotNull
    public String getCurrentMovePhase() {
        return this.currentMovePhase;
    }

    public long getCurrentMoveUseId() {
        return this.currentMoveUseId;
    }

    public boolean currentMoveMatches(@NotNull String moveName) {
        return this.currentMoveMatches(moveName, null);
    }

    public boolean currentMoveMatches(@NotNull String moveName, @Nullable ChargeupPhase phase) {
        return this.currentMove.equals(moveName) && this.currentMoveChargeupPhase == phase;
    }

    public int getCurrentMoveBuildup() {
        return this.currentMoveBuildup;
    }

    /**
     * Set the move that the creature holding this class will use
     * */
    public void setCurrentMove(@NotNull String moveName) {
        if (moveName.isEmpty()) this.clearCurrentMove();
        else {
            this.currentMoveUseId++;
            this.currentMove = moveName;
            this.currentMovePhase = this.creaturePhase;
            this.currentMoveChargeUpTicks = 0;
            this.currentMoveReleaseTicks = 0;
            this.currentMoveBuildup = 0;
            this.currentMoveHitTarget = false;
            this.currentMoveHitEffectFired = false;
            this.currentMoveEndEffectFired = false;
            this.currentMoveReleaseRequested = false;

            CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
            CreatureMoveChargeupBuilder chargeupBuilder = currentMoveBuilder == null ? null : currentMoveBuilder.getMoveChargeupBuilder();
            this.currentMoveChargeupPhase = chargeupBuilder == null ? null : ChargeupPhase.PREWINDUP;
            this.activeMoveChanged.accept(this.getActiveMove());
        }
    }

    /**
     * Used to update the move as it's being used
     * */
    public void tickCurrentMove(@NotNull RiftCreature creature, @Nullable EntityLivingBase target) {
        if (this.currentMove.isEmpty()) return;
        if (RiftParalysisEffect.getSpeedMultiplier(creature) < 1D
                && creature.ticksExisted % RiftParalysisEffect.ACTION_INTERVAL_TICKS != 0) return;

        CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
        if (currentMoveBuilder == null) this.clearCurrentMove();
        else {
            //well
            if (this.currentMoveChargeupPhase != ChargeupPhase.FINISHING
                    && currentMoveBuilder.getWhileMoveUseEffect() != null) {
                currentMoveBuilder.getWhileMoveUseEffect().accept(creature, target);
            }

            //chargeup stuff
            CreatureMoveChargeupBuilder chargeupBuilder = currentMoveBuilder.getMoveChargeupBuilder();
            if (chargeupBuilder == null || this.currentMoveChargeupPhase == null) return;

            boolean manualRelease = this.currentMoveReleaseRequested && !chargeupBuilder.getRequireFullCharge();
            if (manualRelease || this.currentMoveBuildup >= chargeupBuilder.getMaxChargeUp() && chargeupBuilder.getReleaseOnEndWindup()) {
                if (chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_THEN_RELEASE && this.currentMoveChargeupPhase == ChargeupPhase.WINDUP) {
                    this.finishCurrentMoveChargeupPhase(creature);
                    return;
                }
                if (chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_WHILE_USE && this.currentMoveChargeupPhase == ChargeupPhase.RELEASING) {
                    this.finishCurrentMoveUse(creature);
                    return;
                }
            }

            if (this.currentMoveChargeupPhase == ChargeupPhase.RELEASING) {
                this.currentMoveReleaseTicks++;
                if (chargeupBuilder.getReleaseDuringUseEffect() != null) {
                    chargeupBuilder.getReleaseDuringUseEffect().accept(creature, this.currentMoveBuildup, creature.getAttackTarget());
                }
                if (chargeupBuilder.getReleaseDuration() > 0
                        && this.currentMoveReleaseTicks >= chargeupBuilder.getReleaseDuration()) {
                    this.finishCurrentMoveUse(creature);
                    return;
                }
            }

            if (chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_THEN_RELEASE && this.currentMoveChargeupPhase == ChargeupPhase.WINDUP) {
                this.addCurrentMoveBuildup(creature, chargeupBuilder);
                if (this.currentMoveBuildup >= chargeupBuilder.getMaxChargeUp()) {
                    this.finishCurrentMoveChargeupPhase(creature);
                }
            }
            else if (chargeupBuilder.getChargeType() == ChargeType.CHARGE_UP_WHILE_USE && this.currentMoveChargeupPhase == ChargeupPhase.RELEASING) {
                this.addCurrentMoveBuildup(creature, chargeupBuilder);
                if (this.currentMoveBuildup >= chargeupBuilder.getMaxChargeUp()) {
                    this.finishCurrentMoveUse(creature);
                }
            }
        }
    }

    public void requestCurrentMoveRelease() {
        if (this.currentMove.isEmpty()) return;
        this.currentMoveReleaseRequested = true;
    }

    public boolean shouldCancelCurrentMoveForMissingTarget(@NotNull RiftCreature creature) {
        if (this.currentMove.isEmpty()) return false;
        if (this.currentMoveChargeupPhase == ChargeupPhase.FINISHING) return false;

        CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
        if (currentMoveBuilder == null) return true;
        if (!currentMoveBuilder.getRequireFindTargetToUse()) return false;
        if (creature.isBeingRidden()) return false;
        // A sustained rush keeps drilling along its captured heading after its target dies.
        if (this.currentMoveChargeupPhase == ChargeupPhase.RELEASING
                && creature.getRushState().move().equals(this.currentMove)
                && !creature.getRushState().stopOnImpact()) return false;

        EntityLivingBase target = creature.getAttackTarget();
        return target == null || !target.isEntityAlive();
    }

    public void finishCurrentMoveUse(@NotNull RiftCreature creature) {
        if (this.currentMove.isEmpty()) return;

        CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
        if (currentMoveBuilder == null) this.clearCurrentMove();
        else {
            CreatureMoveChargeupBuilder chargeupBuilder = currentMoveBuilder.getMoveChargeupBuilder();
            if (chargeupBuilder == null || this.currentMoveChargeupPhase == null) return;
            if (this.currentMoveChargeupPhase == ChargeupPhase.FINISHING) return;

            if (this.currentMoveChargeupPhase == ChargeupPhase.RELEASING) {
                this.runChargeupPhaseEndEffect(creature, chargeupBuilder, ChargeupPhase.RELEASING);
            }
            this.currentMoveChargeupPhase = ChargeupPhase.FINISHING;
            this.activeMoveChanged.accept(this.getActiveMove());
        }
    }

    //---specifically for chargeup moves---
    public void finishCurrentMoveChargeupPhase(@NotNull RiftCreature creature) {
        if (this.currentMove.isEmpty() || this.currentMoveChargeupPhase == null) return;

        CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
        CreatureMoveChargeupBuilder chargeupBuilder = currentMoveBuilder == null ? null : currentMoveBuilder.getMoveChargeupBuilder();
        if (currentMoveBuilder == null || chargeupBuilder == null) this.clearCurrentMove();
        else {
            ChargeupPhase finishedPhase = this.currentMoveChargeupPhase;
            this.runChargeupPhaseEndEffect(creature, chargeupBuilder, finishedPhase);
            if (this.currentMoveChargeupPhase != finishedPhase) return;

            if (finishedPhase == ChargeupPhase.PREWINDUP) {
                this.currentMoveChargeupPhase = ChargeupPhase.WINDUP;
                if (chargeupBuilder.getWindupStartEffect() != null) {
                    chargeupBuilder.getWindupStartEffect().accept(creature);
                }
            }
            else if (finishedPhase == ChargeupPhase.WINDUP) {
                if (chargeupBuilder.getCanRotateWhileCharging()) {
                    float bodyYaw = creature.getAnimationData().getModelYaw();
                    creature.rotationYaw = bodyYaw;
                    creature.prevRotationYaw = bodyYaw;
                    creature.renderYawOffset = bodyYaw;
                    creature.prevRenderYawOffset = bodyYaw;
                    creature.rotationYawHead = bodyYaw;
                    creature.prevRotationYawHead = bodyYaw;
                }
                this.currentMoveChargeupPhase = ChargeupPhase.PRERELEASING;
            }
            else if (finishedPhase == ChargeupPhase.PRERELEASING) {
                this.runCurrentMoveHitEffect(creature, currentMoveBuilder);
                this.currentMoveChargeupPhase = ChargeupPhase.RELEASING;
            }
            else if (finishedPhase == ChargeupPhase.RELEASING) this.currentMoveChargeupPhase = ChargeupPhase.FINISHING;
            this.activeMoveChanged.accept(this.getActiveMove());
        }
    }

    public void finishCurrentMoveChargeupPhase(@NotNull RiftCreature creature, @NotNull ChargeupPhase expectedPhase) {
        if (this.currentMoveChargeupPhase != expectedPhase) return;
        this.finishCurrentMoveChargeupPhase(creature);
    }

    private void runChargeupPhaseEndEffect(
            @NotNull RiftCreature creature,
            @NotNull CreatureMoveChargeupBuilder chargeupBuilder,
            @NotNull ChargeupPhase finishedPhase
    ) {
        if (finishedPhase == ChargeupPhase.WINDUP && chargeupBuilder.getWindupEndEffect() != null) {
            chargeupBuilder.getWindupEndEffect().accept(creature, this.currentMoveChargeUpTicks);
        }
        else if (finishedPhase == ChargeupPhase.PRERELEASING && chargeupBuilder.getPrereleaseEndEffect() != null) {
            chargeupBuilder.getPrereleaseEndEffect().accept(creature);
        }
        else if (finishedPhase == ChargeupPhase.RELEASING && chargeupBuilder.getReleaseEndEffect() != null) {
            chargeupBuilder.getReleaseEndEffect().accept(creature);
        }
    }

    public int getCurrentMoveChargeUpTicks() {
        return this.currentMoveChargeUpTicks;
    }

    public boolean hasCurrentMoveEndEffectFired() {
        return this.currentMoveEndEffectFired;
    }

    public void markCurrentMoveEndEffectFired() {
        this.currentMoveEndEffectFired = true;
    }

    public boolean canRunCurrentMoveHitEffect() {
        if (this.currentMove.isEmpty()) return false;

        CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
        if (currentMoveBuilder == null) return false;

        CreatureMoveChargeupBuilder chargeupBuilder = currentMoveBuilder.getMoveChargeupBuilder();
        if (chargeupBuilder == null) return true;
        if (this.currentMoveHitEffectFired) return false;

        return this.currentMoveChargeupPhase == ChargeupPhase.PRERELEASING || this.currentMoveChargeupPhase == ChargeupPhase.RELEASING;
    }

    public boolean isWindingUp() {
        return this.currentMoveChargeupPhase == ChargeupPhase.WINDUP;
    }

    public void runCurrentMoveHitEffect(@NotNull RiftCreature creature) {
        CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
        if (currentMoveBuilder == null) return;
        this.runCurrentMoveHitEffect(creature, currentMoveBuilder);
    }

    private void runCurrentMoveHitEffect(@NotNull RiftCreature creature, @NotNull CreatureMoveBuilder currentMoveBuilder) {
        if (this.currentMoveHitEffectFired) return;

        this.currentMoveHitEffectFired = true;
        if (currentMoveBuilder.getOnMoveHitEffect() != null) currentMoveBuilder.getOnMoveHitEffect().accept(creature);
    }

    public void resetCurrentMove(@NotNull RiftCreature creature) {
        //put on cooldown first
        CreatureMoveBuilder currentMoveBuilder = this.getMoveBuilderCurrentMove();
        CreatureMoveChargeupBuilder chargeupBuilder = currentMoveBuilder == null ? null : currentMoveBuilder.getMoveChargeupBuilder();
        if (currentMoveBuilder != null && (!currentMoveBuilder.getMakesContact() || this.currentMoveHitTarget
                || currentMoveBuilder.getRiddenAimingType() == CreatureMoveBuilder.RiddenAimingType.CHARGE
                || chargeupBuilder != null && currentMoveBuilder.getMoveCooldown() != null)
        ) {
            //calculate the cooldown first
            int cooldown;
            if (currentMoveBuilder.getMoveCooldown() != null) {
                cooldown = Math.max(0, currentMoveBuilder.getMoveCooldown().apply(creature));
            }
            else if (chargeupBuilder != null) {
                double cooldownMultiplier = Math.max(0D, chargeupBuilder.getCooldownMultiplier().apply(creature));
                cooldown = (int) Math.ceil(this.currentMoveChargeUpTicks * cooldownMultiplier);
            }
            else {
                cooldown = 0;
            }
            if (cooldown > 0) {
                this.setMoveCooldown(this.currentMove, cooldown);
            }
        }

        //now reset
        this.clearCurrentMove();
        creature.setRecoilDamage(null);
    }

    private void addCurrentMoveBuildup(@NotNull RiftCreature creature, @NotNull CreatureMoveChargeupBuilder chargeupBuilder) {
        if (chargeupBuilder.getWindupEffect() != null) chargeupBuilder.getWindupEffect().accept(creature, this.currentMoveBuildup);
        if (this.currentMoveBuildup >= chargeupBuilder.getMaxChargeUp()) return;
        this.currentMoveChargeUpTicks++;
        this.currentMoveBuildup = Math.min(chargeupBuilder.getMaxChargeUp(), this.currentMoveBuildup + 1);
        this.activeMoveChanged.accept(this.getActiveMove());
    }

    private void clearCurrentMove() {
        boolean wasActive = !this.currentMove.isEmpty();
        this.currentMove = "";
        this.currentMovePhase = "";
        this.currentMoveChargeupPhase = null;
        this.currentMoveChargeUpTicks = 0;
        this.currentMoveReleaseTicks = 0;
        this.currentMoveBuildup = 0;
        this.currentMoveHitTarget = false;
        this.currentMoveHitEffectFired = false;
        this.currentMoveEndEffectFired = false;
        this.currentMoveReleaseRequested = false;
        if (wasActive) this.activeMoveChanged.accept(this.getActiveMove());
    }

    //-------move cooldown management-------
    public void setMoveCooldown(@NotNull String moveName, int cooldown) {
        if (cooldown <= 0) {
            if (this.moveCooldowns.remove(moveName) == null) return;
            this.moveMaximumCooldowns.remove(moveName);
            this.storageChanged.run();
            return;
        }
        this.moveCooldowns.put(moveName, cooldown);
        this.moveMaximumCooldowns.put(moveName, cooldown);
        this.storageChanged.run();
    }

    public int moveCurrentCooldown(String moveName) {
        if (!this.moveCooldowns.containsKey(moveName)) return 0;
        return this.moveCooldowns.get(moveName);
    }

    public int moveMaximumCooldown(String moveName) {
        if (!this.moveMaximumCooldowns.containsKey(moveName)) return this.moveCurrentCooldown(moveName);
        return this.moveMaximumCooldowns.get(moveName);
    }

    public void tickCooldowns() {
        this.tickCooldowns(1L);
    }

    public void tickCooldowns(long elapsedTicks) {
        if (elapsedTicks <= 0 || this.moveCooldowns.isEmpty()) return;
        this.moveCooldowns.replaceAll((move, remaining) -> (int) Math.max(0L, remaining - elapsedTicks));
        if (this.moveCooldowns.values().removeIf(remaining -> remaining <= 0)) {
            this.moveMaximumCooldowns.keySet().retainAll(this.moveCooldowns.keySet());
            this.storageChanged.run();
        }
    }

    //-------for nbt related stuff-------
    public NBTTagCompound getAsNBT() {
        NBTTagCompound toReturn = new NBTTagCompound();

        //-----for creature move user-----
        toReturn.setString("MoveUser", this.creatureType == null ? "" : this.creatureType.getName());

        NBTTagCompound movesNBT = new NBTTagCompound();
        this.learnedMoves.forEach((phase, moves) -> {
            NBTTagList names = new NBTTagList();
            moves.forEach(name -> names.appendTag(new NBTTagString(name)));
            movesNBT.setTag(phase, names);
        });
        toReturn.setTag("LearnedMoves", movesNBT);
        NBTTagCompound banksNBT = new NBTTagCompound();
        this.moveBanks.forEach((phase, moves) -> {
            NBTTagList names = new NBTTagList();
            moves.forEach(name -> names.appendTag(new NBTTagString(name)));
            banksNBT.setTag(phase, names);
        });
        toReturn.setTag("MoveBanks", banksNBT);
        if (!this.disabledAttackActions.isEmpty()) {
            NBTTagCompound disabled = new NBTTagCompound();
            this.disabledAttackActions.forEach((phase, actions) -> {
                NBTTagCompound flags = new NBTTagCompound();
                actions.forEach(action -> flags.setBoolean(action.name(), true));
                disabled.setTag(phase, flags);
            });
            toReturn.setTag("DisabledAttackActions", disabled);
        }
        toReturn.setString("CreaturePhase", this.creaturePhase);

        //-----for move cooldowns-----
        NBTTagList cooldownList = new NBTTagList();
        for (Map.Entry<String, Integer> cooldownEntry : this.moveCooldowns.entrySet()) {
            NBTTagCompound cooldownNBT = new NBTTagCompound();
            cooldownNBT.setString("Move", cooldownEntry.getKey());
            cooldownNBT.setInteger("Remaining", cooldownEntry.getValue());
            cooldownNBT.setInteger("Maximum", this.moveMaximumCooldown(cooldownEntry.getKey()));
            cooldownList.appendTag(cooldownNBT);
        }
        toReturn.setTag("MoveCooldowns", cooldownList);

        //final append
        return toReturn;
    }

    public void readFromNBT(@NotNull NBTTagCompound nbtTagCompound) {
        this.resetAiMoveRepeats();
        this.invalidateMoveSelection();
        this.learnedMoves.clear();
        this.moveBanks.clear();
        this.disabledAttackActions.clear();
        this.checkedLevelupLevel = -1;
        this.moveCooldowns.clear();
        this.moveMaximumCooldowns.clear();

        //-----for creature move user-----
        String creatureTypeName = nbtTagCompound.getString("MoveUser");
        this.creatureType = creatureTypeName.isEmpty() ? null : RiftCreatureRegistry.getCreatureBuilder(creatureTypeName);

        this.creaturePhase = nbtTagCompound.getString("CreaturePhase");
        if (this.getMoveConfiguration(this.creaturePhase) == null) this.creaturePhase = "";
        if (this.creatureType != null) {
            this.setCreatureUser(this.creatureType);
            NBTTagCompound disabled = nbtTagCompound.getCompoundTag("DisabledAttackActions");
            for (String phase : disabled.getKeySet()) {
                AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
                if (configuration == null) continue;
                NBTTagCompound flags = disabled.getCompoundTag(phase);
                for (MoveRule rule : configuration.getMoveRules()) {
                    CreatureMoveResult action = rule.moveResult();
                    if (action != CreatureMoveResult.USE_MOVE && flags.getBoolean(action.name())) {
                        this.disabledAttackActions.computeIfAbsent(phase, key -> EnumSet.noneOf(CreatureMoveResult.class)).add(action);
                    }
                }
            }
            NBTTagCompound movesNBT = nbtTagCompound.getCompoundTag("LearnedMoves");
            for (String phase : movesNBT.getKeySet()) {
                AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
                if (configuration == null) continue;
                NBTTagList names = movesNBT.getTagList(phase, 8);
                List<String> moves = new ArrayList<>();
                for (int index = 0; index < names.tagCount() && moves.size() < configuration.getMaximumMoveSlots(); index++) {
                    String name = names.getStringTagAt(index);
                    if (configuration.getMoveDefinitions().containsKey(name) && !configuration.getLockedMoves().contains(name)
                            && !moves.contains(name)) moves.add(name);
                }
                // Older saves could leave slots empty. Restore starting moves before filtering the bank.
                for (String name : configuration.getSpawnMoves()) {
                    if (moves.size() >= configuration.getMaximumMoveSlots()) break;
                    if (!moves.contains(name)) moves.add(name);
                }
                this.learnedMoves.put(phase, List.copyOf(moves));
            }
            NBTTagCompound banksNBT = nbtTagCompound.getCompoundTag("MoveBanks");
            for (String phase : banksNBT.getKeySet()) {
                AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
                if (configuration == null) continue;
                List<String> equipped = this.learnedMoves.getOrDefault(phase, configuration.getSpawnMoves());
                List<String> bank = new ArrayList<>();
                NBTTagList names = banksNBT.getTagList(phase, 8);
                for (int index = 0; index < names.tagCount(); index++) {
                    String name = names.getStringTagAt(index);
                    if (configuration.getMoveDefinitions().containsKey(name) && !configuration.getLockedMoves().contains(name)
                            && !equipped.contains(name) && !bank.contains(name)) bank.add(name);
                }
                this.moveBanks.put(phase, List.copyOf(bank));
            }
        }

        //-----for move cooldowns-----
        NBTTagList cooldownList = nbtTagCompound.getTagList("MoveCooldowns", 10);
        for (int index = 0; index < cooldownList.tagCount(); index++) {
            NBTTagCompound cooldownNBT = cooldownList.getCompoundTagAt(index);
            String moveName = cooldownNBT.getString("Move");
            int remaining = Math.max(0, cooldownNBT.getInteger("Remaining"));
            int maximum = Math.max(remaining, cooldownNBT.getInteger("Maximum"));
            if (moveName.isEmpty() || remaining == 0) continue;
            this.moveCooldowns.put(moveName, remaining);
            this.moveMaximumCooldowns.put(moveName, maximum);
        }
        this.storageChanged.run();
    }

    public void setSyncListeners(@NotNull Runnable storageChanged, @NotNull Consumer<ActiveMove> activeMoveChanged) {
        this.storageChanged = storageChanged;
        this.activeMoveChanged = activeMoveChanged;
    }

    @NotNull
    public ActiveMove getActiveMove() {
        return new ActiveMove(this.currentMove, this.currentMovePhase, this.currentMoveUseId,
                this.currentMoveChargeupPhase, this.currentMoveChargeUpTicks, this.currentMoveBuildup);
    }

    public void setActiveMove(@NotNull ActiveMove move) {
        this.currentMove = move.name();
        this.currentMovePhase = move.phase();
        this.currentMoveUseId = move.useId();
        this.currentMoveChargeupPhase = move.chargePhase();
        this.currentMoveChargeUpTicks = move.chargeTicks();
        this.currentMoveBuildup = move.buildup();
    }

    // Metadata can be queued while the server continues ticking. Never copy listeners or AI state.
    @NotNull
    public static CreatureMoveStorage copyForSync(@NotNull CreatureMoveStorage source) {
        CreatureMoveStorage copy = new CreatureMoveStorage();
        copy.creatureType = source.creatureType;
        copy.creaturePhase = source.creaturePhase;
        // Both maps contain immutable lists.
        copy.learnedMoves.putAll(source.learnedMoves);
        copy.moveBanks.putAll(source.moveBanks);
        source.disabledAttackActions.forEach((phase, actions) -> copy.disabledAttackActions.put(phase, actions.clone()));
        copy.moveCooldowns.putAll(source.moveCooldowns);
        copy.moveMaximumCooldowns.putAll(source.moveMaximumCooldowns);
        return copy;
    }

    public boolean isAttackActionEnabled(@NotNull String phase, @NotNull CreatureMoveResult action) {
        EnumSet<CreatureMoveResult> disabled = this.disabledAttackActions.get(phase);
        return disabled == null || !disabled.contains(action);
    }

    public void setAttackActionEnabled(@NotNull String phase, @NotNull CreatureMoveResult action, boolean enabled) {
        if (action == CreatureMoveResult.USE_MOVE || this.isAttackActionEnabled(phase, action) == enabled) return;
        AbstractCreatureBuilder<?> configuration = this.getMoveConfiguration(phase);
        if (configuration == null || configuration.getMoveRules().stream().noneMatch(rule -> rule.moveResult() == action)) return;
        if (enabled) {
            EnumSet<CreatureMoveResult> disabled = this.disabledAttackActions.get(phase);
            disabled.remove(action);
            if (disabled.isEmpty()) this.disabledAttackActions.remove(phase);
        }
        else this.disabledAttackActions.computeIfAbsent(phase, key -> EnumSet.noneOf(CreatureMoveResult.class)).add(action);
        if (this.creaturePhase.equals(phase)) this.invalidateMoveSelection();
        this.storageChanged.run();
    }

    private record SelectionRule(@NotNull ImmutablePair<MoveRule, Integer> choice, @Nullable CreatureMoveBuilder move,
                                 boolean needsStamina, @NotNull List<DetectionRule> detection) {}

    public record ActiveMove(
            @NotNull String name, @NotNull String phase, long useId,
            @Nullable ChargeupPhase chargePhase, int chargeTicks, int buildup
    ) {}
}
