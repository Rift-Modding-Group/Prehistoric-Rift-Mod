package anightdazingzoroark.prift.api.creature.builder.detectionRule;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry.MoveDefinition;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil.HitboxSample;
import anightdazingzoroark.riftlib.core.IAnimatable;
import anightdazingzoroark.riftlib.core.builder.Animation;
import anightdazingzoroark.riftlib.core.snapshot.BoneSnapshot;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import anightdazingzoroark.riftlib.model.AnimatedGeoModel;
import anightdazingzoroark.riftlib.model.ServerModelRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

/**
 * Predicts contact with tagged hitboxes at an animation's hit cue.
 * */
public class AnimatedHitboxDetectionRule extends DetectionRule {
    @NotNull
    private final String hitboxTag;
    @NotNull
    private final BiConsumer<ICreature, EntityLivingBase> preparePose;
    private boolean useVanillaMeleeFallback;

    /** Tagged attackers predict their animation; untagged single-hitbox attackers use vanilla melee reach. */
    public AnimatedHitboxDetectionRule(@NotNull HitboxTagAttackGeometry geometry) {
        this(geometry.hitboxTag(), geometry.preparePose());
        this.useVanillaMeleeFallback = true;
    }

    /**
     * Predicts the existing tagged geometry at the owning move's animation hit cue.
     * preparePose sets only prediction variables and must not start the move or its effects.
     */
    public AnimatedHitboxDetectionRule(@NotNull String hitboxTag, @NotNull Consumer<ICreature> preparePose) {
        this(hitboxTag, (creature, target) -> preparePose.accept(creature));
    }

    public AnimatedHitboxDetectionRule(@NotNull String hitboxTag, @NotNull BiConsumer<ICreature, EntityLivingBase> preparePose) {
        this.hitboxTag = hitboxTag;
        this.preparePose = preparePose;
    }

    @NotNull
    public String getHitboxTag() {
        return this.hitboxTag;
    }

    @Override
    public boolean targetWithinRange(@NotNull ICreature creature, @NotNull EntityLivingBase target) {
        if (!target.isEntityAlive()) return false;
        if (this.usesVanillaMeleeFallback(creature)) {
            double reach = creature.getSize()[0] * 2D;
            return creature.getPositionVector().squareDistanceTo(target.getPositionVector()) <= reach * reach + target.width;
        }

        AttackPreview preview = this.createPreview(creature, target);
        if (preview == null) return false;
        float modelYaw = creature.getModelYaw();
        if (creature.getCurrentMove().isEmpty()) modelYaw = creature.getLookBasedAttackYaw(target);
        List<AxisAlignedBB> targets = getTargetBounds(target);
        return preview.bounds(creature.getPositionVector(), modelYaw).stream()
                .anyMatch(bounds -> targets.stream().anyMatch(box -> box.intersects(bounds)));
    }

    @Nullable
    public AttackPreview createPreview(@NotNull ICreature user, @Nullable EntityLivingBase target) {
        if (this.usesVanillaMeleeFallback(user)) return null;
        AbstractCreatureBuilder<?> configuration = user.getPhaseConfiguration(user.getPhase());
        if (configuration == null) return null;

        MoveDefinition definition = configuration.getDetectionOwners().get(this);
        if (definition == null) return null;

        ICreature data = user;
        List<String> animationSuffixes = CreatureMoveUtil.getPreviewAnimationNames(user, definition.name());

        //once the move starts, prediction must keep its captured aim.
        if (user.getCurrentMove().isEmpty()) {
            double previousPreview = user.getAnimationVariable("preview_move_index");
            int moveIndex = new ArrayList<>(configuration.getMoveDefinitions().keySet()).indexOf(definition.name());
            user.setAnimationVariable("preview_move_index", moveIndex + 1);
            this.preparePose.accept(user, target);
            user.setAnimationVariable("preview_move_index", previousPreview);
        }
        List<AnimatedBoundingBox> hitboxes = data.getAnimatedBoundingBoxesByTag().get(this.getHitboxTag());
        if (hitboxes == null || hitboxes.isEmpty() || data.getBoneSnapshotCollection().isEmpty()) return null;

        if (!(data.asEntityLivingBase() instanceof IAnimatable<?> animatable)) return null;
        AnimatedGeoModel<?> model = ServerModelRegistry.getServerModel(animatable);
        if (model == null) return null;
        List<Animation> animations = new ArrayList<>();
        for (String suffix : animationSuffixes) {
            Animation animation = model.getAnimations(suffix, animatable);
            if (animation == null) return null;
            animations.add(animation);
        }

        Map<AnimatedBoundingBox, List<Map<String, BoneSnapshot>>> poses = new HashMap<>();
        for (HitboxSample sample : CreatureMoveUtil.getHitboxSamples(user, definition.moveBuilder(), animations, hitboxes)) {
            Map<String, BoneSnapshot> pose = data.sampleAnimationPose(sample.animation(), sample.tick());
            for (AnimatedBoundingBox hitbox : sample.hitboxes()) {
                poses.computeIfAbsent(hitbox, key -> new ArrayList<>()).add(pose);
            }
        }
        if (poses.isEmpty()) return null;
        return new AttackPreview(poses, data.getAnimationScale());
    }

    private boolean usesVanillaMeleeFallback(@NotNull ICreature creature) {
        return this.useVanillaMeleeFallback && !creature.hasCollisionHitboxes()
                && creature.getAnimatedBoundingBoxesByTag().getOrDefault(this.hitboxTag, List.of()).isEmpty();
    }

    @NotNull
    public static List<AxisAlignedBB> getTargetBounds(@NotNull EntityLivingBase target) {
        List<AxisAlignedBB> targetBounds = new ArrayList<>();
        if (target instanceof IEntityMultiPart) {
            Entity[] parts = target.getParts();
            if (parts != null) {
                for (Entity part : parts) {
                    if (part instanceof MultiPartEntityPart) targetBounds.add(part.getEntityBoundingBox());
                }
            }
        }
        if (targetBounds.isEmpty()) {
            if (target instanceof ICreature creature) targetBounds.add(creature.getCombatBounds());
            else targetBounds.add(target.getEntityBoundingBox());
        }

        return targetBounds;
    }

    public record AttackPreview(@NotNull Map<AnimatedBoundingBox, List<Map<String, BoneSnapshot>>> poses, float scale) {
        @NotNull
        public List<AxisAlignedBB> bounds(@NotNull Vec3d position, float yaw) {
            List<AxisAlignedBB> bounds = new ArrayList<>();
            for (Map.Entry<AnimatedBoundingBox, List<Map<String, BoneSnapshot>>> hitbox : this.poses.entrySet()) {
                for (Map<String, BoneSnapshot> pose : hitbox.getValue()) {
                    bounds.add(hitbox.getKey().getWorldSpaceBounds(this.scale, yaw, position, pose));
                }
            }
            return bounds;
        }
    }
}
