package anightdazingzoroark.prift.api.util;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import anightdazingzoroark.prift.api.creature.CreatureMoveResult;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreaturePhaseBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry.MoveDefinition;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder.MoveRule;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DetectionRule;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.BoundingBoxDetectionRule;
import anightdazingzoroark.riftlib.core.builder.Animation;
import anightdazingzoroark.riftlib.core.keyframe.EventKeyFrame;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Shared move declarations, animation bindings, and AI policy indexes.
 * */
public class CreatureMoveUtil {
    /** Use tagged offense hitboxes or a vanilla-style target strike at the animation's hit cue. */
    public static void attackWithGeometry(
            @NotNull ICreature creature, @NotNull HitboxTagAttackGeometry geometry,
            int lifetime
    ) {
        if (creature.hasCollisionHitboxes()) {
            if (creature.hasAttackGeometry(geometry)) {
                creature.createOffenseHitboxesByTag(geometry.hitboxTag(), lifetime);
            }
            return;
        }

        Entity target = creature.getAttackTarget();
        if (creature.getControllingPassenger() != null) {
            RayTraceResult crosshair = creature.getCrosshairTargets();
            if (crosshair != null) {
                if (crosshair.typeOfHit != RayTraceResult.Type.ENTITY) return;
                target = crosshair.entityHit;
            }
            else {
                Vec3d position = creature.getPositionVector();
                Vec3d facing = Vec3d.fromPitchYaw(0f, creature.getAnimationData().getModelYaw());
                double reach = creature.getSize()[0] * 2D;
                target = creature.getEntityWorld().getEntitiesWithinAABB(EntityLivingBase.class, creature.getAreaAroundCreature(reach),
                                candidate -> candidate != null && candidate.isEntityAlive() && !creature.isRelatedToEntity(candidate)
                                        && candidate.getPositionVector().subtract(position).dotProduct(facing) >= 0D
                                        && candidate.getPositionVector().squareDistanceTo(position) <= reach * reach + candidate.width)
                        .stream().min(Comparator.comparingDouble(candidate -> candidate.getPositionVector().squareDistanceTo(position)))
                        .orElse(null);
            }
        }
        if (target == null || !target.isEntityAlive()) return;
        creature.attackEntityWithMove(target);
    }

    private static final Pattern HIT_EFFECT_MESSAGE = Pattern.compile(
            "(?i:function\\.send_message)\\s*\\(\\s*(['\"])moveHitEffect\\1\\s*\\)"
    );

    /** Samples existing detection geometry at the owning move's first animation hit cue. */
    @NotNull
    public static List<HitboxSample> getHitboxSamples(
            @NotNull ICreature creature, @NotNull CreatureMoveBuilder move, @NotNull List<Animation> animations,
            @NotNull List<AnimatedBoundingBox> hitboxes
    ) {
        AbstractCreatureBuilder<?> configuration = creature.getCreatureType();
        if (!creature.getPhase().isEmpty()) configuration = creature.getCreatureType().getPhaseBuilderMaps().get(creature.getPhase());
        if (configuration == null) return List.of();
        MoveDefinition definition = configuration.getMoveDefinitions().values().stream()
                .filter(candidate -> candidate.moveBuilder() == move).findFirst().orElse(null);
        if (definition == null) return List.of();
        List<DetectionRule> rules = definition.rules().stream()
                .flatMap(rule -> rule.getDetectionRules().stream()).toList();
        List<AnimatedBoundingBox> detectionHitboxes = hitboxes.stream().filter(hitbox -> rules.stream().anyMatch(rule -> {
            List<String> tags = Arrays.asList(hitbox.getTags());
            return switch (rule) {
                case AnimatedHitboxDetectionRule animated -> tags.contains(animated.getHitboxTag());
                case BoundingBoxDetectionRule bounds -> {
                    if (bounds.getUseTagName()) yield tags.contains(bounds.getBoundingBoxName());
                    yield hitbox.getName().equals(bounds.getBoundingBoxName());
                }
                default -> false;
            };
        })).toList();
        return getHitEffectSamples(animations, detectionHitboxes);
    }

    /**
     * Reads literal hit messages without evaluating Molang or running move effects.
     * The first cue in playback order matches runtime's once-per-move hit-effect dispatch.
     */
    @NotNull
    public static List<HitboxSample> getHitEffectSamples(
            @NotNull List<Animation> animations, @NotNull List<AnimatedBoundingBox> hitboxes
    ) {
        if (hitboxes.isEmpty()) return List.of();
        for (Animation animation : animations) {
            for (EventKeyFrame.CustomInstructionKeyFrame event : animation.customInstructionKeyFrames.stream()
                    .sorted(Comparator.comparingDouble(EventKeyFrame::getStartTick)).toList()) {
                if (event.getStartTick() < 0D || event.getStartTick() > animation.animationLength) continue;
                boolean hitCue = Arrays.stream(event.instruction.split(";"))
                        .anyMatch(statement -> HIT_EFFECT_MESSAGE.matcher(statement.strip()).matches());
                if (hitCue) return List.of(new HitboxSample(animation, List.copyOf(hitboxes), event.getStartTick()));
            }
        }
        return List.of();
    }

    public record HitboxSample(
            @NotNull Animation animation, @NotNull List<AnimatedBoundingBox> hitboxes, double tick
    ) {}

    /** Select the configured playback variant, or the charge-up sequence, for prediction. */
    @NotNull
    public static List<String> getPreviewAnimationNames(@NotNull ICreature creature, @NotNull String moveName) {
        String movePhase = creature.getPhase();
        if (moveName.equals(creature.getCurrentMove())) movePhase = creature.getCurrentMovePhase();
        AbstractCreatureBuilder<?> configuration = creature.getCreatureType();
        if (!movePhase.isEmpty()) configuration = creature.getCreatureType().getPhaseBuilderMaps().get(movePhase);
        if (configuration == null) return List.of();
        MoveDefinition definition = configuration.getMoveDefinitions().get(moveName);
        if (definition == null) return List.of();
        String animationPhase = movePhase;
        if (definition.moveBuilder().getMoveChargeupBuilder() != null) {
            return Arrays.stream(ChargeupPhase.values())
                    .flatMap(phase -> getAnimationNames(creature, animationPhase, moveName, phase).stream()).toList();
        }
        List<String> names = getAnimationNames(creature, animationPhase, moveName, null);
        if (names.isEmpty()) return List.of();
        int index = 0;
        if (creature.getCurrentMove().equals(moveName)) {
            index = Math.clamp(creature.getCurrentMoveAnimationIndex(), 0, names.size() - 1);
        }
        return List.of(names.get(index));
    }

    /**
     * Resolve the same species animation binding for playback, aiming and hitbox prediction.
     * */
    @NotNull
    public static List<String> getAnimationNames(
            @NotNull ICreature creature, @NotNull String creaturePhase,
            @NotNull String moveName, @Nullable ChargeupPhase chargeupPhase
    ) {
        AbstractCreatureBuilder<?> configuration = creature.getCreatureType();
        if (!creaturePhase.isEmpty()) configuration = creature.getCreatureType().getPhaseBuilderMaps().get(creaturePhase);
        if (configuration == null) return List.of();
        List<String> names;
        if (chargeupPhase == null) names = configuration.getMoveAnimations(moveName);
        else names = configuration.getMoveAnimations(moveName, chargeupPhase);
        if (names.isEmpty() && creature.getAnimationData().getHolder() instanceof ICreature holder && holder != creature) {
            return getAnimationNames(holder, creaturePhase, moveName, chargeupPhase);
        }
        return getAnimationNames(creature.getCreatureType().getName(), configuration, moveName, chargeupPhase);
    }

    @NotNull
    public static List<String> getAnimationNames(@NotNull String creatureName, @NotNull AbstractCreatureBuilder<?> configuration,
                                                @NotNull String moveName, @Nullable ChargeupPhase chargeupPhase) {
        List<String> names;
        if (chargeupPhase == null) names = configuration.getMoveAnimations(moveName);
        else names = configuration.getMoveAnimations(moveName, chargeupPhase);
        String animationSpecies = creatureName;
        if (configuration instanceof CreaturePhaseBuilder phase
                && phase.getHasDifferentAnimations()) {
            animationSpecies += "_" + phase.getPhaseName();
        }
        String prefix = "animation." + animationSpecies + ".";
        return names.stream().map(name -> {
            if (name.startsWith("animation.")) return name;
            return prefix + name;
        }).toList();
    }

    @NotNull
    public static Map<String, MoveDefinition> groupMoveRules(
            @NotNull Map<String, MoveDefinition> declarations, @NotNull List<MoveRule> policies
    ) {
        Map<String, MoveDefinition> moves = new LinkedHashMap<>();
        for (MoveDefinition move : declarations.values()) {
            moves.put(move.name(), new MoveDefinition(move.name(), move.moveBuilder(), List.of()));
        }
        for (MoveRule policy : policies) {
            if (policy.moveResult() != CreatureMoveResult.USE_MOVE) continue;
            MoveRuleBuilder rule = policy.moveRuleBuilder();
            MoveDefinition move = moves.get(rule.getMoveName());
            // Declarations may follow the selector; locking checks any unresolved names.
            if (move == null) continue;
            List<MoveRuleBuilder> rules = new ArrayList<>(move.rules());
            rules.add(rule);
            moves.put(move.name(), new MoveDefinition(move.name(), move.moveBuilder(), rules));
        }
        return Collections.unmodifiableMap(moves);
    }

    @NotNull
    public static Map<DetectionRule, MoveDefinition> indexDetectionOwners(@NotNull Map<String, MoveDefinition> moves) {
        Map<DetectionRule, MoveDefinition> owners = new IdentityHashMap<>();
        for (MoveDefinition move : moves.values()) {
            for (MoveRuleBuilder rule : move.rules()) {
                for (DetectionRule detection : rule.getDetectionRules()) {
                    MoveDefinition previous = owners.putIfAbsent(detection, move);
                    if (previous != null && previous != move) {
                        throw new IllegalArgumentException("A detection rule cannot belong to both " + previous.name() + " and " + move.name());
                    }
                }
            }
        }
        return Collections.unmodifiableMap(owners);
    }
}
