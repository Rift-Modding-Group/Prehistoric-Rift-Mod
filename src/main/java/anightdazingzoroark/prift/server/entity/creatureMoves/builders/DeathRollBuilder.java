package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.sounds.RiftLibSoundHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DeathRollBuilder extends CreatureMoveBuilder {
    private static final HitboxTagAttackGeometry JAW_ATTACK = new HitboxTagAttackGeometry(
            "jawHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );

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
                .setCanUse(creature -> creature.getControllingPassenger() != null
                        || isSuitableTarget(creature, creature.getAttackTarget()))
                .setOnMoveBeginEffect((creature, target) -> {
                    JAW_ATTACK.preparePose().accept(creature, target);
                    creature.setProperty("DeathRollTarget", -1);
                    creature.setProperty("DeathRollCaptureEndTick", -1);
                    creature.setProperty("DeathRollDamageTicks", 0);
                    creature.getAnimationData().setVariable("death_roll_finish_roll", 0D);
                    creature.getAnimationData().setVariable("death_roll_finish_leg_pitch", 0D);
                })
                .setOnMoveHitEffect(creature -> {
                    creature.setProperty("DeathRollCaptureEndTick", creature.getTicksExisted() + 4);
                    CreatureMoveUtil.attackWithGeometry(creature, JAW_ATTACK, 4);
                    creature.playSound(RiftSounds.getSound("generic_move.bite"), SoundCategory.NEUTRAL, 1f, 1f);
                })
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if ((int) creature.getProperty("DeathRollCaptureEndTick").getValue() < creature.getTicksExisted()
                            || !(target instanceof EntityLivingBase victim) || !isSuitableTarget(creature, victim)
                    ) {
                        return;
                    }
                    creature.setProperty("DeathRollTarget", victim.getEntityId());
                    creature.setProperty("DeathRollCaptureEndTick", -1);
                    holdTarget(creature, victim);
                    creature.attackEntityAsMob(victim);
                })
                .setWhileMoveUseEffect((creature, target) -> {
                    Entity held = creature.getEntityWorld().getEntityByID((int) creature.getProperty("DeathRollTarget").getValue());
                    if (held instanceof EntityLivingBase victim && isSuitableTarget(creature, victim)) {
                        holdTarget(creature, victim);
                    }
                })
                .setOnMoveEndEffect(DeathRollBuilder::releaseTarget)
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCooldownMultiplier(6)
                        .setMaxChargeUp(100)
                        .setPrereleaseEndEffect(creature -> {
                            Entity held = creature.getEntityWorld().getEntityByID((int) creature.getProperty("DeathRollTarget").getValue());
                            if (!(held instanceof EntityLivingBase victim) || !isSuitableTarget(creature, victim)) {
                                creature.finishMoveUse();
                                return;
                            }
                            RiftLibSoundHelper.playLoopingSound(
                                    creature.getAnimationData().getHolder(),
                                    RiftSounds.getSound("prift.sarcosuchus.death_roll"), SoundCategory.NEUTRAL
                            );
                        })
                        .setReleaseDuringUseEffect((creature, chargeUp, target) -> {
                            Entity held = creature.getEntityWorld().getEntityByID((int) creature.getProperty("DeathRollTarget").getValue());
                            if (!(held instanceof EntityLivingBase victim) || !isSuitableTarget(creature, victim)) {
                                creature.finishMoveUse();
                                return;
                            }
                            int damageTicks = (int) creature.getProperty("DeathRollDamageTicks").getValue();
                            // The held victim takes repeated damage without the aimed strike's once-per-target filter.
                            if (damageTicks % 10 == 0) creature.attackEntityAsMob(victim);
                            creature.setProperty("DeathRollDamageTicks", damageTicks + 1);
                            holdTarget(creature, victim);
                        })
                        .setReleaseEndEffect(DeathRollBuilder::releaseTarget)
                );
    }

    private static void holdTarget(@NotNull ICreature creature, @NotNull EntityLivingBase victim) {
        Vec3d grip = creature.getLocatorWorldPos("deathRollGrip");
        victim.setPositionAndUpdate(grip.x, grip.y, grip.z);
        victim.motionX = 0D;
        victim.motionY = 0D;
        victim.motionZ = 0D;
        victim.velocityChanged = true;
        victim.fallDistance = 0f;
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

    private static void releaseTarget(@NotNull ICreature creature) {
        int ticks = creature.hasProperty("DeathRollDamageTicks")
                ? (int) creature.getProperty("DeathRollDamageTicks").getValue() : 0;
        double roll = ticks % 10 * 36D;
        if (roll > 180D) roll -= 360D;
        creature.getAnimationData().setVariable("death_roll_finish_roll", roll);
        creature.getAnimationData().setVariable("death_roll_finish_leg_pitch", ticks > 0 ? 90D : 0D);
        creature.setProperty("DeathRollTarget", -1);
        creature.setProperty("DeathRollCaptureEndTick", -1);
        RiftLibSoundHelper.stopLoopingSound(creature.getAnimationData().getHolder(),
                RiftSounds.getSound("prift.sarcosuchus.death_roll"), SoundCategory.NEUTRAL);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("death_roll", MoveCategory.MELEE);
            this.setPriorityPredicate(DeathRollBuilder::isSuitableTarget)
                    .addDetectionRule(new AnimatedHitboxDetectionRule(JAW_ATTACK));
        }
    }
}
