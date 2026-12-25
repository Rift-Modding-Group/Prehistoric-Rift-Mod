package anightdazingzoroark.prift.server.entity.creature;

import anightdazingzoroark.prift.api.creature.ICreatureLookHelper;
import anightdazingzoroark.prift.server.effect.RiftParalysisEffect;
import anightdazingzoroark.riftlib.core.IAnimatable;

import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.api.util.MathUtil;

import anightdazingzoroark.prift.api.creature.CreatureMoveRegistry.MoveDefinition;
import anightdazingzoroark.prift.api.creature.builder.AbstractCreatureBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder.ChargeupPhase;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil.HitboxSample;
import anightdazingzoroark.riftlib.core.keyframe.EventKeyFrame;
import anightdazingzoroark.riftlib.core.processor.IBone;
import anightdazingzoroark.riftlib.core.snapshot.BoneSnapshot;
import anightdazingzoroark.riftlib.core.builder.Animation;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import anightdazingzoroark.riftlib.model.AnimatedGeoModel;
import anightdazingzoroark.riftlib.model.AnimatedLocator;
import anightdazingzoroark.riftlib.model.ServerModelRegistry;
import anightdazingzoroark.riftlib.ray.RiftLibRay;
import anightdazingzoroark.riftlib.util.QuaternionUtils;
import anightdazingzoroark.riftlib.util.VectorUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;

public class CreatureLookHelper implements ICreatureLookHelper {
    @NotNull
    private final RiftCreature creature;

    public CreatureLookHelper(@NotNull RiftCreature creature) {
        this.creature = creature;
    }

    //head pitch min and max bounds
    //todo: replace w something more flexible as not all creatures will use these...
    public static final float HEAD_PITCH_MIN = -15f;
    public static final float HEAD_PITCH_MAX = 15f;
    private static final float FLIGHT_RUSH_PITCH_MIN = -45f;
    private static final float FLIGHT_RUSH_PITCH_MAX = 45f;

    /**
     * Predict a locator's world-space ray from a sampled pose without changing the live animation.
     * Uses the same model-to-world conversion as RiftLibrary's ray emission.
     * */
    @NotNull
    @Override
    public RiftLibRay.RayPose getRayPose(@NotNull AnimatedLocator locator, @NotNull Map<String, BoneSnapshot> pose) {
        return this.getRayPose(locator, pose, this.creature.getPositionVector(), this.creature.getModelYaw());
    }

    /** Locate a move's source without reading or changing its firing direction. */
    @Nullable
    public Vec3d getSourceLocatorPosition(@NotNull String locatorName, float partialTicks) {
        AnimatedLocator locator = this.creature.getAnimatedLocator(locatorName);
        if (locator == null) return null;
        Vec3d modelPosition = locator.getModelSpacePosition();
        return this.getInterpolatedPosition(partialTicks).add(VectorUtils.rotateVectorWithQuaternion(
                new Vec3d(-modelPosition.x, modelPosition.y, -modelPosition.z).scale(this.creature.getAnimationScale() / 16D),
                QuaternionUtils.createYXZQuaternion(0D, -Math.toRadians(this.creature.getModelYaw(partialTicks)), 0D)
        ));
    }

    /**
     * Keep camera framing independent of the live animation's head sway and windup.
     * */
    @Nullable
    public Vec3d getRiddenAimFocusPosition(@NotNull String moveName, float partialTicks, @NotNull Vec3d forward) {
        CreatureMoveBuilder move = getRiddenAimMove(moveName);
        if (move == null || move.getRiddenAimLocator() == null) return null;
        AnimatedLocator locator = this.creature.getAnimatedLocator(move.getRiddenAimLocator());
        if (locator == null || this.creature.getBoneSnapshotCollection().isEmpty()) return null;
        AnimatedGeoModel<?> model = ServerModelRegistry.getServerModel(this.creature.getAnimationAnimatable());
        if (model == null) return null;
        ChargeupPhase phase = move.getMoveChargeupBuilder() == null ? null : ChargeupPhase.RELEASING;
        List<String> names = CreatureMoveUtil.getAnimationNames(this.creature, this.creature.getCurrentMove().isEmpty() ? this.creature.getPhase() : this.creature.getCurrentMovePhase(), moveName, phase);
        if (names.isEmpty()) return null;
        Animation animation = model.getAnimations(names.getFirst(), this.creature.getAnimationAnimatable());
        if (animation == null) return null;

        Entity rider = this.creature.getControllingPassenger();
        if (rider == null) return null;
        double previousPitch = this.creature.getAnimationVariable("head_attack_pitch");
        double previousYaw = this.creature.getAnimationVariable("head_attack_yaw");
        double previousSwing = this.creature.getAnimationVariable("head_attack_swing");
        double previousUpward = this.creature.getAnimationVariable("head_attack_upward");
        float[] bounds = getRiddenAimPitchBounds(moveName);
        double pitch = MathUtil.slopeResult(partialTicks, true, 0D, 1D, rider.prevRotationPitch, rider.rotationPitch);
        double yawChange = MathHelper.wrapDegrees(rider.rotationYaw - rider.prevRotationYaw);
        double yaw = MathUtil.slopeResult(partialTicks, true, 0D, 1D, rider.prevRotationYaw, rider.prevRotationYaw + yawChange);
        boolean burst = phase == null && "straightCreatureRaySource".equals(move.getRiddenAimLocator());
        // Starting a mounted shot aligns the body to the rider before capturing the attack pose.
        double modelYaw = burst ? yaw : this.creature.getModelYaw(partialTicks);
        if (burst) {
            this.creature.setAnimationVariable("head_attack_swing", MathUtil.slopeResult(pitch, true, HEAD_PITCH_MIN, 0D, -1D, 1D));
            this.creature.setAnimationVariable("head_attack_upward", pitch < 0D ? 1D : 0D);
        }
        this.creature.setAnimationVariable("head_attack_pitch", Math.clamp(pitch, bounds[0], bounds[1]));
        this.creature.setAnimationVariable("head_attack_yaw", MathHelper.wrapDegrees(yaw - modelYaw));
        // Uncharged rays can fire after a windup that moves the source, as with tail scrapes.
        double sourceTick = 0D;
        if (phase == null) {
            sourceTick = animation.customInstructionKeyFrames.stream()
                    .filter(event -> event.getStartTick() >= 0D && event.getStartTick() <= animation.animationLength
                            && event.instruction.contains("moveHitEffect"))
                    .mapToDouble(EventKeyFrame::getStartTick).min().orElse(0D);
            if (burst) {
                // The server fires on the first animation update that reaches the hit keyframe.
                double speed = RiftParalysisEffect.getSpeedMultiplier(this.creature);
                sourceTick = Math.min(animation.animationLength, Math.ceil(sourceTick / speed) * speed);
            }
        }
        // RiftLibrary samples keyframes in ticks, but query.anim_time reads the live controller's seconds.
        double previousAnimTime = this.creature.getAnimationData().animTime;
        this.creature.getAnimationData().animTime = sourceTick / 20D;
        // The release pose is sampled at tick zero. Include the active setup layer so the
        // predicted muzzle starts in the same stance as the live model.
        Animation sample = animation;
        if (phase == ChargeupPhase.RELEASING && !this.creature.isEnteringPhase()
                && !this.creature.getPhaseConfiguration().getSetupAnimations().isEmpty()
        ) {
            String name = names.getFirst();
            String prefix = name.substring(0, name.lastIndexOf('.') + 1);
            Animation combined = new Animation();
            this.creature.getPhaseConfiguration().getSetupAnimations().forEach((setupName, condition) -> {
                if (!Boolean.TRUE.equals(condition.apply(this.creature))) return;
                Animation setup = model.getAnimations(prefix + setupName, this.creature.getAnimationAnimatable());
                if (setup != null) combined.boneAnimations.addAll(setup.boneAnimations);
            });
            combined.boneAnimations.addAll(animation.boneAnimations);
            sample = combined;
        }
        Map<String, BoneSnapshot> pose = this.creature.sampleAnimationPose(sample, sourceTick);
        this.creature.getAnimationData().animTime = previousAnimTime;
        this.creature.setAnimationVariable("head_attack_pitch", previousPitch);
        this.creature.setAnimationVariable("head_attack_yaw", previousYaw);
        if (burst) {
            this.creature.setAnimationVariable("head_attack_swing", previousSwing);
            this.creature.setAnimationVariable("head_attack_upward", previousUpward);
        }

        RiftLibRay.RayPose source = this.getRayPose(locator, pose, this.getInterpolatedPosition(partialTicks), modelYaw);
        Vec3d direction = burst ? source.direction() : forward;
        return source.origin().add(direction.scale(move.getRiddenAimDistance()));
    }

    /**
     * Capture the initial ray aim when a move begins.
     */
    @Override
    public void initializeRayLook(@Nullable Entity target, @NotNull String locatorName) {
        this.captureRayLook(target, locatorName, true);
    }

    /**
     * Update ray aim during a move, easing AI corrections from the moving locator.
     */
    @Override
    public void updateRayLook(@Nullable Entity target, @NotNull String locatorName) {
        this.captureRayLook(target, locatorName, false);
    }

    /**
     * Capture a straight ray's aim from the AI target or the rider's look.
     * Animations distribute the shared head_attack_pitch and head_attack_yaw across their own bones.
     */
    private void captureRayLook(@Nullable Entity target, @NotNull String locatorName, boolean initialize) {
        Entity rider = this.creature.getControllingPassenger();
        double pitch;
        double yaw;
        if (rider != null && isMeleeMove(getRiddenAimMove(this.creature.getCurrentMove()))
                && this.creature.getRiddenAimPosition() == null) {
            pitch = 0D;
            yaw = 0D;
        }
        else if (rider != null) {
            // Living entities' getLook() uses head yaw on the server, which can lag steering packets.
            // The crosshair and mounted model both follow the rider's actual input angles.
            pitch = rider.rotationPitch;
            yaw = MathHelper.wrapDegrees(rider.rotationYaw - this.creature.getModelYaw());
        }
        else {
            AnimatedLocator locator = this.creature.getAnimatedLocator(locatorName);
            if (locator == null || target == null || !target.isEntityAlive()) return;
            Vec3d direction = getAiRayLookDirection(
                    this.creature.getPositionEyes(1f), getRayPose(locator, Map.of()).origin(),
                    target.getPositionVector().add(0D, target.height * 0.5D, 0D)
            );
            double horizontal = Math.hypot(direction.x, direction.z);
            pitch = Math.toDegrees(Math.atan2(-direction.y, horizontal));
            if (horizontal < 0.01D) yaw = 0D;
            else yaw = MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-direction.x, direction.z)) - this.creature.getModelYaw());
        }
        float[] bounds = getRiddenAimPitchBounds(this.creature.getCurrentMove());
        pitch = Math.clamp(pitch, bounds[0], bounds[1]);
        if (rider == null && !initialize) {
            // The animated mouth moves as it aims. Ease its correction so that movement cannot
            // alternate between competing aim poses on successive server ticks.
            pitch = MathUtil.slopeResult(0.25D, true, 0D, 1D, this.creature.getAnimationVariable("head_attack_pitch"), pitch);
            double previousWorldYaw = this.creature.getAnimationVariable("head_attack_yaw") + this.creature.getModelYaw(0f);
            double yawCorrection = MathHelper.wrapDegrees(yaw + this.creature.getModelYaw() - previousWorldYaw);
            double worldYaw = MathUtil.slopeResult(0.25D, true, 0D, 1D, previousWorldYaw, previousWorldYaw + yawCorrection);
            yaw = MathHelper.wrapDegrees(worldYaw - this.creature.getModelYaw());
        }
        this.creature.setAnimationVariable("head_attack_yaw", yaw);
        this.creature.setAnimationVariable("head_attack_pitch", pitch);
    }

    @NotNull
    public static Vec3d getAiRayLookDirection(@NotNull Vec3d eyes, @NotNull Vec3d locator, @NotNull Vec3d target) {
        // The animated muzzle can swing past a close target and reverse the next yaw correction.
        // Anchor the pose at the eyes inside its reach, then ease back to the actual firing line.
        double reach = eyes.distanceTo(locator);
        double distance = Math.hypot(target.x - eyes.x, target.z - eyes.z);
        if (distance >= 1.5D * reach) return target.subtract(locator);
        double weight = MathUtil.slopeResult(distance, true, reach, 1.5D * reach, 0D, 1D);
        return target.subtract(eyes.add(locator.subtract(eyes).scale(weight)));
    }

    public float @NotNull [] getRiddenAimPitchBounds(@Nullable String moveName) {
        CreatureMoveBuilder move = getRiddenAimMove(moveName);
        if (move == null) return new float[]{HEAD_PITCH_MIN, HEAD_PITCH_MAX};
        float[] bounds = move.getRiddenPitchBounds().apply(this.creature);
        if (this.creature.isFlying() && move.getRiddenAimingType() == CreatureMoveBuilder.RiddenAimingType.CHARGE
                && bounds[0] == 0f && bounds[1] == 0f
        ) {
            return new float[]{FLIGHT_RUSH_PITCH_MIN, FLIGHT_RUSH_PITCH_MAX};
        }
        return bounds;
    }

    @Nullable
    public CreatureMoveBuilder getRiddenAimMove(@Nullable String moveName) {
        if (moveName == null) return null;
        String phase = this.creature.getPhase();
        if (moveName.equals(this.creature.getCurrentMove())) phase = this.creature.getCurrentMovePhase();
        AbstractCreatureBuilder<?> configuration = this.creature.getPhaseConfiguration(phase);
        if (configuration == null) return null;
        MoveDefinition definition = configuration.getMoveDefinitions().get(moveName);
        return definition == null ? null : definition.moveBuilder();
    }

    /**
     * Contact attacks and targeted melee strikes use the body's forward direction without aiming.
     * */
    public boolean isMeleeMove(@Nullable CreatureMoveBuilder move) {
        return move != null && (move.getMakesContact()
                || move.getRiddenAimingType() == CreatureMoveBuilder.RiddenAimingType.TARGETED_MELEE
                || (move.getMoveType() == CreatureMoveBuilder.MoveType.PHYSICAL
                && move.getRiddenAimingType() != CreatureMoveBuilder.RiddenAimingType.RANGED));
    }

    /**
     * Discover head-driven attack hitboxes from the move's animation effects and aim across
     * their usable height. Attacks unaffected by head pitch retain the normal camera focus.
     * */
    @Nullable
    @SuppressWarnings("SuspiciousNameCombination")
    public Vec3d getRiddenAimHitboxPosition(@NotNull String moveName, float headPitch, float bodyYaw, double partialTicks) {
        if (this.creature.getBoneSnapshotCollection().isEmpty()) return null;
        AnimatedGeoModel<?> model = ServerModelRegistry.getServerModel(this.creature);
        if (model == null) return null;
        CreatureMoveBuilder move = getRiddenAimMove(moveName);
        if (move == null) return null;
        List<Animation> animations = new ArrayList<>();
        for (String name : CreatureMoveUtil.getPreviewAnimationNames(this.creature, moveName)) {
            Animation animation = model.getAnimations(name, this.creature);
            if (animation == null) return null;
            animations.add(animation);
        }

        double previousPitch = this.creature.getAnimationVariable("head_attack_pitch");
        double previousYaw = this.creature.getAnimationVariable("head_attack_yaw");
        double previousSwing = this.creature.getAnimationVariable("head_attack_swing");
        double previousUpward = this.creature.getAnimationVariable("head_attack_upward");
        headPitch = Math.clamp(headPitch, HEAD_PITCH_MIN, HEAD_PITCH_MAX);
        this.creature.setAnimationVariable("head_attack_pitch", headPitch);
        this.creature.setAnimationVariable("head_attack_yaw", 0D);
        this.creature.setAnimationVariable("head_attack_swing", MathUtil.slopeResult(headPitch, true, HEAD_PITCH_MIN, 0D, -1D, 1D));
        this.creature.setAnimationVariable("head_attack_upward", headPitch < 0f ? 1D : 0D);
        List<AnimatedBoundingBox> hitboxes = new ArrayList<>(this.creature.getAnimatedBoundingBoxes().values());
        List<HitboxSample> samples = CreatureMoveUtil.getHitboxSamples(this.creature, move, animations, hitboxes);
        Vec3d result = null;
        if (!samples.isEmpty()) {
            HeadStrikePose strike = new HeadStrikePose(this.creature, samples);
            // Tail attacks whose hitboxes do not follow head pitch keep the normal camera focus.
            boolean followsHeadPitch = !strike.sampleBounds(HEAD_PITCH_MIN, 0f, Vec3d.ZERO)
                    .equals(strike.sampleBounds(HEAD_PITCH_MAX, 0f, Vec3d.ZERO));
            if (followsHeadPitch) {
                Vec3d position = new Vec3d(
                        MathUtil.slopeResult(partialTicks, true, 0D, 1D, this.creature.prevPosX, this.creature.posX),
                        MathUtil.slopeResult(partialTicks, true, 0D, 1D, this.creature.prevPosY, this.creature.posY),
                        MathUtil.slopeResult(partialTicks, true, 0D, 1D, this.creature.prevPosZ, this.creature.posZ)
                );
                result = getHeadAttackFocus(strike.sampleBounds(headPitch, bodyYaw, position), headPitch);
            }
        }
        this.creature.setAnimationVariable("head_attack_pitch", previousPitch);
        this.creature.setAnimationVariable("head_attack_yaw", previousYaw);
        this.creature.setAnimationVariable("head_attack_swing", previousSwing);
        this.creature.setAnimationVariable("head_attack_upward", previousUpward);
        return result;
    }

    /**
     * Shared rider target for pose capture, including attacks released after charging.
     * */
    @Nullable
    public Vec3d getRiddenAttackPosition() {
        if (!(this.creature.getControllingPassenger() instanceof EntityPlayer)) return null;
        Vec3d aim = this.creature.getRiddenAimPosition();
        if (aim != null) return aim;

        double yaw = Math.toRadians(this.creature.getModelYaw());
        double reach = 3D * this.creature.getAnimationScale();
        return this.creature.getPositionVector().add(-Math.sin(yaw) * reach, 0D, Math.cos(yaw) * reach);
    }

    @NotNull
    @Override
    public LookPose getAttackLookPose() {
        if (this.creature.getControllingPassenger() instanceof EntityPlayer rider) {
            CreatureMoveBuilder move = getRiddenAimMove(this.creature.getCurrentMove());
            if (isMeleeMove(move) && this.creature.getRiddenAimPosition() == null) {
                // Zero input preserves the authored downward strike instead of the rider's camera pitch.
                return new LookPose(0f, 0f);
            }
            // The camera predicts this pose; its offset target must not turn the neck.
            return new LookPose(Math.clamp(rider.rotationPitch, HEAD_PITCH_MIN, HEAD_PITCH_MAX), 0f);
        }
        return getLookPose();
    }

    /**
     * The last evaluated look pose, shared by animation capture and attack facing.
     * */
    @NotNull
    public LookPose getLookPose() {
        float pitch = this.creature.getAnimationHeadPitch(1f);
        float yaw = this.creature.getAnimationHeadYaw(1f);
        // Steering may already have changed the head fields; prefer the last animated neck pose.
        if (this.creature.getBoneSnapshotCollection().containsKey("neck")) {
            BoneSnapshot neck = this.creature.getBoneSnapshotCollection().get("neck").getRight();
            BoneSnapshot rest = this.creature.getBoneSnapshotCollection().get("neck").getLeft().getInitialSnapshot();
            pitch = (float) -Math.toDegrees(neck.getRotation().x - rest.getRotation().x);
            yaw = (float) -Math.toDegrees(neck.getRotation().y - rest.getRotation().y);
        }
        return new LookPose(Math.clamp(pitch, HEAD_PITCH_MIN, HEAD_PITCH_MAX), Math.clamp(yaw, -15f, 15f));
    }

    /**
     * Face the target while retaining the local yaw already saved into the attack animation.
     * */
    public float getLookBasedAttackYaw(@NotNull EntityLivingBase target) {
        return getLookBasedAttackYaw(target, this.creature.getPositionVector());
    }

    /**
     * Also used to predict facing at a prospective attack position.
     * */
    public float getLookBasedAttackYaw(@NotNull EntityLivingBase target, @NotNull Vec3d position) {
        float bodyYaw = this.creature.getModelYaw();
        Vec3d offset = target.getPositionVector().subtract(position);
        if (offset.x * offset.x + offset.z * offset.z < 1E-4D) return bodyYaw;

        float targetYaw = (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
        float lookYaw = getLookPose().yaw();
        return bodyYaw + MathHelper.wrapDegrees(targetYaw - lookYaw - bodyYaw);
    }


    /**
     * Capture the default strike without aiming, or the rider pose used by crosshair prediction.
     * */
    @Override
    public void captureHeadAttackLook() {
        LookPose look = getAttackLookPose();
        this.creature.setAnimationVariable("head_attack_pitch", look.pitch());
        this.creature.setAnimationVariable("head_attack_yaw", look.yaw());
        this.creature.setAnimationVariable("head_attack_swing", MathUtil.slopeResult(look.pitch(), true, HEAD_PITCH_MIN, 0D, -1D, 1D));
        this.creature.setAnimationVariable("head_attack_upward", look.pitch() < 0f ? 1D : 0D);
    }

    /** Keep the focus inside an actual attack pose, using the full vertical reach of the sweep. */
    @Nullable
    private Vec3d getHeadAttackFocus(@NotNull List<AxisAlignedBB> bounds, float pitch) {
        if (bounds.isEmpty()) return null;
        double minimum = bounds.stream().mapToDouble(box -> box.minY).min().orElseThrow();
        double maximum = bounds.stream().mapToDouble(box -> box.maxY).max().orElseThrow();
        double fraction = MathUtil.slopeResult(pitch, true, HEAD_PITCH_MIN, HEAD_PITCH_MAX, 0.95D, 0.05D);
        double height = MathUtil.slopeResult(fraction, true, 0D, 1D, minimum, maximum);
        Vec3d reference = new Vec3d(
                bounds.stream().mapToDouble(box -> box.getCenter().x).average().orElseThrow(),
                height,
                bounds.stream().mapToDouble(box -> box.getCenter().z).average().orElseThrow()
        );
        Vec3d closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (AxisAlignedBB box : bounds) {
            Vec3d point = new Vec3d(Math.clamp(reference.x, box.minX, box.maxX),
                    Math.clamp(reference.y, box.minY, box.maxY), Math.clamp(reference.z, box.minZ, box.maxZ));
            double distance = point.squareDistanceTo(reference);
            if (distance < closestDistance) {
                closest = point;
                closestDistance = distance;
            }
        }
        return closest;
    }

    private record HeadStrikePose(@NotNull RiftCreature creature, @NotNull List<HitboxSample> samples) {
        @NotNull
        private List<AxisAlignedBB> sampleBounds(float pitch, float yaw, @NotNull Vec3d position) {
            creature.setAnimationVariable("head_attack_pitch", pitch);
            creature.setAnimationVariable("head_attack_swing", MathUtil.slopeResult(pitch, true, HEAD_PITCH_MIN, 0D, -1D, 1D));
            creature.setAnimationVariable("head_attack_upward", pitch < 0f ? 1D : 0D);
            List<AxisAlignedBB> bounds = new ArrayList<>();
            for (HitboxSample sample : this.samples) {
                Map<String, BoneSnapshot> pose = creature.sampleAnimationPose(sample.animation(), sample.tick());
                for (AnimatedBoundingBox hitbox : sample.hitboxes()) {
                    bounds.add(hitbox.getWorldSpaceBounds(creature.getAnimationScale(), yaw, position, pose));
                }
            }
            return bounds;
        }

    }


    @Override
    public void captureClawAttackLook(@Nullable EntityLivingBase target) {
        // The existing melee camera samples this input; only the scratching arm consumes it.
        this.captureHeadAttackLook();
        if (this.creature.getControllingPassenger() != null || target == null || !target.isEntityAlive()) return;

        RiftCreature data = this.creature;
        if (data.getBoneSnapshotCollection().isEmpty()) return;
        AnimatedGeoModel<?> model = ServerModelRegistry.getServerModel(data.getAnimationAnimatable());
        if (model == null) return;
        List<String> names = CreatureMoveUtil.getPreviewAnimationNames(this.creature, this.creature.getCurrentMove());
        boolean currentMoveAnimation = !names.isEmpty();
        if (names.isEmpty()) names = CreatureMoveUtil.getPreviewAnimationNames(this.creature, "scratch");
        if (names.isEmpty()) return;
        Animation animation = model.getAnimations(names.getFirst(), data.getAnimationAnimatable());
        if (animation == null) return;

        // Fit the chosen arm's visual pose independently of the fixed forward attack zone.
        boolean usesLeftClaw = animation.boneAnimations.stream().anyMatch(channel -> channel.boneName.equals("leftArm"));
        if (animation.boneAnimations.stream().anyMatch(channel -> channel.boneName.equals("leftFrontLeg"))) {
            usesLeftClaw = !currentMoveAnimation || this.creature.getCurrentMoveAnimationIndex() == 0;
        }
        String locatorName = usesLeftClaw ? "leftClawAim" : "rightClawAim";
        AnimatedLocator locator = data.getAnimatedLocator(locatorName);
        AnimatedBoundingBox hitbox = data.getAnimatedBoundingBoxes().get("clawHitZone");
        if (locator == null || hitbox == null) return;
        List<CreatureMoveUtil.HitboxSample> samples = CreatureMoveUtil.getHitEffectSamples(List.of(animation), List.of(hitbox));
        if (samples.isEmpty()) return;

        ScratchStrikePose strike = new ScratchStrikePose(data, animation, locator, samples.getFirst().tick());
        float lowerPitch = HEAD_PITCH_MIN;
        float upperPitch = HEAD_PITCH_MAX;
        double lowerHeight = strike.sampleHeight(lowerPitch);
        double upperHeight = strike.sampleHeight(upperPitch);
        double targetHeight = Math.clamp(target.getEntityBoundingBox().getCenter().y,
                Math.min(lowerHeight, upperHeight), Math.max(lowerHeight, upperHeight));
        for (int step = 0; step < 10; step++) {
            float pitch = (lowerPitch + upperPitch) / 2f;
            double height = strike.sampleHeight(pitch);
            if ((height < targetHeight) == (upperHeight > lowerHeight)) lowerPitch = pitch;
            else upperPitch = pitch;
        }
        data.setAnimationVariable("head_attack_pitch", (lowerPitch + upperPitch) / 2f);
    }

    @NotNull
    private RiftLibRay.RayPose getRayPose(
            @NotNull AnimatedLocator locator, @NotNull Map<String, BoneSnapshot> pose,
            @NotNull Vec3d position, double modelYaw
    ) {
        Map<IBone, BoneSnapshot> previousPose = new HashMap<>();
        pose.forEach((name, snapshot) -> {
            IBone bone = this.creature.getBoneSnapshotCollection().get(name).getLeft();
            previousPose.put(bone, new BoneSnapshot(bone));
            bone.getRotation().set(snapshot.getRotation());
            bone.getPosition().set(snapshot.getPosition());
            bone.getScale().set(snapshot.getScale());
        });
        Vec3d mouth = locator.getModelSpacePosition();
        Quaternionf orientation = locator.getModelSpaceYXZQuaternion();
        Vec3d forward = VectorUtils.rotateVectorWithQuaternion(new Vec3d(0D, 0D, -1D), orientation);
        Vec3d up = VectorUtils.rotateVectorWithQuaternion(new Vec3d(0D, 1D, 0D), orientation);
        previousPose.forEach((bone, snapshot) -> {
            bone.getRotation().set(snapshot.getRotation());
            bone.getPosition().set(snapshot.getPosition());
            bone.getScale().set(snapshot.getScale());
        });

        // Model coordinates are in pixels, with X and Z opposite to entity coordinates.
        Quaternionf yaw = QuaternionUtils.createYXZQuaternion(0D, -Math.toRadians(modelYaw), 0D);
        Vec3d origin = position.add(VectorUtils.rotateVectorWithQuaternion(
                new Vec3d(-mouth.x, mouth.y, -mouth.z).scale(this.creature.getAnimationScale() / 16D), yaw)
        );
        Vec3d direction = VectorUtils.rotateVectorWithQuaternion(new Vec3d(-forward.x, forward.y, -forward.z), yaw);
        Vec3d worldUp = VectorUtils.rotateVectorWithQuaternion(new Vec3d(-up.x, up.y, -up.z), yaw);
        return new RiftLibRay.RayPose(origin, direction, worldUp);
    }

    @NotNull
    private Vec3d getInterpolatedPosition(float partialTicks) {
        return new Vec3d(
                MathUtil.slopeResult(partialTicks, true, 0D, 1D, this.creature.prevPosX, this.creature.posX),
                MathUtil.slopeResult(partialTicks, true, 0D, 1D, this.creature.prevPosY, this.creature.posY),
                MathUtil.slopeResult(partialTicks, true, 0D, 1D, this.creature.prevPosZ, this.creature.posZ)
        );
    }

    private record ScratchStrikePose(
            @NotNull RiftCreature data, @NotNull Animation animation,
            @NotNull AnimatedLocator locator, double tick
    ) {
        private double sampleHeight(float pitch) {
            this.data.setAnimationVariable("head_attack_pitch", pitch);
            return this.data.getCreatureLookHelper().getRayPose(this.locator,
                    this.data.sampleAnimationPose(this.animation, this.tick)).origin().y;
        }
    }

    @Override
    public void captureTailAttackLook(@Nullable EntityLivingBase target) {
        RiftCreature data = this.creature;
        LookPose look = this.getLookPose();
        LookPose attackLook = this.getAttackLookPose();
        data.setAnimationVariable("tail_attack_pitch", look.pitch());
        data.setAnimationVariable("tail_attack_yaw", look.yaw());
        data.setAnimationVariable("tail_club_pitch", attackLook.pitch());
        data.setAnimationVariable("tail_attack_strike_pitch", -attackLook.pitch());

        Vec3d targetPosition = target != null && target.isEntityAlive()
                ? target.getEntityBoundingBox().getCenter() : this.getRiddenAttackPosition();
        if (targetPosition == null) return;
        if (!(data.asEntityLivingBase() instanceof IAnimatable<?> animatable)) return;
        List<AnimatedBoundingBox> hitboxes = data.getAnimatedBoundingBoxesByTag().get("tailHitZone");
        if (hitboxes == null || hitboxes.isEmpty() || data.getBoneSnapshotCollection().isEmpty()) return;
        AnimatedGeoModel<?> model = ServerModelRegistry.getServerModel(animatable);
        if (model == null) return;
        String moveName = this.creature.getCurrentMove();
        if (moveName.isEmpty()) {
            int moveIndex = (int) data.getAnimationVariable("preview_move_index") - 1;
            List<String> moves = new ArrayList<>(this.creature.getPhaseConfiguration().getMoveDefinitions().keySet());
            if (moveIndex < 0 || moveIndex >= moves.size()) return;
            moveName = moves.get(moveIndex);
        }
        List<Animation> animations = new ArrayList<>();
        for (String name : CreatureMoveUtil.getPreviewAnimationNames(this.creature, moveName)) {
            Animation animation = model.getAnimations(name, animatable);
            if (animation != null) animations.add(animation);
        }
        List<HitboxSample> samples = CreatureMoveUtil.getHitEffectSamples(animations, hitboxes);
        if (samples.isEmpty()) return;
        HitboxSample sample = samples.getFirst();
        TailStrikePose strike = new TailStrikePose(data, sample.animation(), sample.hitboxes(), sample.tick());
        if (target != null && target.isEntityAlive() && strike.crossesGroundTargetHeight(target)) return;

        Vec3d eyes = data.asEntityLivingBase().getPositionEyes(1f);
        Vec3d offset = targetPosition.subtract(eyes);
        double distance = Math.sqrt(offset.x * offset.x + offset.z * offset.z);
        double pitch = Math.clamp(Math.toDegrees(Math.atan2(-offset.y, distance)), HEAD_PITCH_MIN, HEAD_PITCH_MAX);
        if (this.getRiddenAttackPosition() != null) {
            strike.fitPitchToHeight(targetPosition.y);
        }
        else {
            strike.fitPitchToHeight(eyes.y - Math.tan(Math.toRadians(pitch)) * distance);
        }
    }

    /**
     * Geometry utilities for sampling the tail strike.
     *
     */
    private record TailStrikePose(
            @NotNull RiftCreature data, @NotNull Animation animation,
            @NotNull List<AnimatedBoundingBox> hitboxes, double tick
    ) {
        private boolean crossesGroundTargetHeight(@NotNull EntityLivingBase target) {
            if (Math.abs(target.getEntityBoundingBox().minY - this.data.asEntityLivingBase().getEntityBoundingBox().minY) > this.data.asEntityLivingBase().stepHeight) {
                return false;
            }
            // Keep an authored downstroke if it already reaches a ground target, including short creatures.
            Map<String, BoneSnapshot> pose = this.data.sampleAnimationPose(this.animation, this.tick);
            AxisAlignedBB targetBounds = target.getEntityBoundingBox();
            return this.hitboxes.stream().anyMatch(hitbox -> {
                AxisAlignedBB bounds = hitbox.getWorldSpaceBounds(
                        this.data.getAnimationScale(), this.data.getModelYaw(),
                        this.data.asEntityLivingBase().getPositionVector(), pose
                );
                return bounds.minY < targetBounds.maxY && bounds.maxY > targetBounds.minY;
            });
        }

        private void fitPitchToHeight(double targetHeight) {
            // Fit the tail joint itself; the body's turn makes copying head pitch insufficient.
            float lowerPitch = -60f;
            float upperPitch = 60f;
            double lowerHeight = this.sampleHeight(lowerPitch);
            double upperHeight = this.sampleHeight(upperPitch);
            targetHeight = Math.clamp(targetHeight, Math.min(lowerHeight, upperHeight), Math.max(lowerHeight, upperHeight));
            for (int step = 0; step < 10; step++) {
                float pitch = (lowerPitch + upperPitch) / 2f;
                double height = this.sampleHeight(pitch);
                if ((height < targetHeight) == (upperHeight > lowerHeight)) lowerPitch = pitch;
                else upperPitch = pitch;
            }
            this.data.setAnimationVariable("tail_attack_strike_pitch", (lowerPitch + upperPitch) / 2f);
        }

        private double sampleHeight(float pitch) {
            this.data.setAnimationVariable("tail_attack_strike_pitch", pitch);
            Map<String, BoneSnapshot> pose = this.data.sampleAnimationPose(this.animation, this.tick);
            return this.hitboxes.stream().mapToDouble(hitbox -> {
                AxisAlignedBB foundHitbox = hitbox.getWorldSpaceBounds(this.data.getAnimationScale(), this.data.getModelYaw(), this.data.asEntityLivingBase().getPositionVector(), pose);
                return foundHitbox.getCenter().y;
            }).average().orElseThrow();
        }
    }
}
