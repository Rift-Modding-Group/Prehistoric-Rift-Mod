package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.BoundingBoxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class DeathRollBuilder extends CreatureMoveBuilder {
    public DeathRollBuilder() {
        this.setMakesContact()
                .setMoveType(MoveType.PHYSICAL)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setBasePower(30)
                .setStaminaCost(0.1f)
                .setStaminaDrainPerSecond(0.025f)
                .setUseLookBasedFacing()
                .setRiddenCrosshairType(RiddenCrosshairType.WIDE)
                .setRiddenAimingType(RiddenAimingType.TARGETED_MELEE)
                .setCanUse(creature -> {
                    if (creature.getControllingPassenger() != null) return findTarget(creature) != null;
                    return isSuitableTarget(creature, creature.getAttackTarget());
                })
                .setOnMoveBeginEffect((creature, target) -> {
                    CreatureLookUtil.captureHeadAttackLook(creature);
                    EntityLivingBase victim = findTarget(creature);
                    creature.setProperty("DeathRollTarget", victim == null ? -1 : victim.getEntityId());
                    creature.setProperty("DeathRollDamageTicks", 0);
                    creature.getAnimationData().setVariable("death_roll_finish_roll", 0D);
                    if (victim == null) creature.finishMoveUse();
                })
                .setWhileMoveUseEffect((creature, target) -> {
                    if (getHeldTarget(creature) == null) creature.finishMoveUse();
                })
                .setOnMoveEndEffect(DeathRollBuilder::releaseTarget)
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCooldownMultiplier(6)
                        .setMaxChargeUp(100)
                        .setPrereleaseEndEffect(creature -> RiftLibSoundHelper.playLoopingSound(
                                creature.getAnimationData().getHolder(),
                                RiftSounds.getSound("prift.sarcosuchus.death_roll"), SoundCategory.NEUTRAL))
                        .setReleaseDuringUseEffect((creature, chargeUp, target) -> {
                            EntityLivingBase victim = getHeldTarget(creature);
                            if (victim == null) {
                                creature.finishMoveUse();
                                return;
                            }
                            Vec3d grip = creature.getLocatorWorldPos("deathRollGrip");
                            double feetY = Math.max(creature.getPositionVector().y, grip.y - victim.height * 0.5D);
                            victim.setPositionAndUpdate(grip.x, feetY, grip.z);
                            int damageTicks = (int) creature.getProperty("DeathRollDamageTicks").getValue();
                            // The held victim takes repeated damage without the aimed strike's once-per-target filter.
                            if (damageTicks % 10 == 0) creature.attackEntityAsMob(victim);
                            creature.setProperty("DeathRollDamageTicks", damageTicks + 1);
                            victim.motionX = 0D;
                            victim.motionY = 0D;
                            victim.motionZ = 0D;
                            victim.fallDistance = 0f;
                        })
                        .setReleaseEndEffect(DeathRollBuilder::releaseTarget)
                );
    }

    private static boolean isSuitableTarget(@NotNull ICreature creature, @Nullable EntityLivingBase target) {
        if (target == null || !target.isEntityAlive() || target.world != creature.getEntityWorld()
                || !target.isNonBoss() || target instanceof IEntityMultiPart || target.isRiding()
                || creature.isRelatedToEntity(target)
        ) {
            return false;
        }

        //no spectating or invincible targets
        if (target instanceof EntityPlayer player && (player.isSpectator() || player.capabilities.disableDamage)) return false;

        //volume comparison is to be used
        double[] creatureSize = creature.getSize();
        double creatureVolume = creatureSize[0] * creatureSize[0] * creatureSize[1];
        double targetVolume = target.width * target.width * target.height;
        return creatureVolume * 8D >= targetVolume;
    }

    @Nullable
    private static EntityLivingBase findTarget(@NotNull ICreature creature) {
        if (creature.getControllingPassenger() == null) {
            EntityLivingBase target = creature.getAttackTarget();
            return isSuitableTarget(creature, target)
                    && creature.aabbIntersectsBoundingBoxTag(target.getEntityBoundingBox(), "jawHitZone") ? target : null;
        }
        List<AxisAlignedBB> jawHitZones = creature.getAnimationData().getAnimatedBoundingBoxesByTag()
                .getOrDefault("jawHitZone", List.of()).stream()
                .map(hitbox -> creature.getAnimationData().getWorldSpaceAABB(hitbox.getName()))
                .filter(Objects::nonNull).toList();
        AxisAlignedBB searchBounds = jawHitZones.stream().reduce(AxisAlignedBB::union).orElse(null);
        if (searchBounds == null) return null;

        boolean aiming = creature.getRiddenAimPosition() != null;
        return creature.getEntityWorld().getEntitiesWithinAABB(EntityLivingBase.class, searchBounds,
                        target -> isSuitableTarget(creature, target)
                                && jawHitZones.stream().anyMatch(bounds -> bounds.intersects(target.getEntityBoundingBox()))
                                && (!aiming || creature.getRiddenAimHitPosition(target.getEntityBoundingBox()) != null))
                .stream().min(Comparator.comparingDouble(target -> target.getPositionVector().squareDistanceTo(creature.getPositionVector())))
                .orElse(null);
    }

    @Nullable
    private static EntityLivingBase getHeldTarget(@NotNull ICreature creature) {
        if (!creature.hasProperty("DeathRollTarget")) return null;
        int entityId = (int) creature.getProperty("DeathRollTarget").getValue();
        Entity entity = creature.getEntityWorld().getEntityByID(entityId);
        return entity instanceof EntityLivingBase target && isSuitableTarget(creature, target) ? target : null;
    }

    private static void releaseTarget(@NotNull ICreature creature) {
        int ticks = creature.hasProperty("DeathRollDamageTicks")
                ? (int) creature.getProperty("DeathRollDamageTicks").getValue() : 0;
        double roll = ticks % 10 * 36D;
        if (roll > 180D) roll -= 360D;
        creature.getAnimationData().setVariable("death_roll_finish_roll", roll);
        creature.setProperty("DeathRollTarget", -1);
        RiftLibSoundHelper.stopLoopingSound(creature.getAnimationData().getHolder(),
                RiftSounds.getSound("prift.sarcosuchus.death_roll"), SoundCategory.NEUTRAL);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("death_roll", MoveCategory.MELEE);
            this.setPriorityPredicate(DeathRollBuilder::isSuitableTarget)
                    .addDetectionRule(new BoundingBoxDetectionRule("jawHitZone", true));
        }
    }
}
