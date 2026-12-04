package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.AttackGeometry.HitboxTagAttackGeometry;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.util.CreatureLookUtil;
import anightdazingzoroark.prift.api.util.CreatureMoveUtil;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LeechLifeBuilder extends CreatureMoveBuilder {
    @NotNull
    private static final HitboxTagAttackGeometry CLAW_ATTACK = new HitboxTagAttackGeometry(
            "clawHitZone", (creature, target) -> CreatureLookUtil.captureHeadAttackLook(creature)
    );

    public LeechLifeBuilder() {
        this.setElement(Element.DARK)
                .setMoveType(MoveType.PHYSICAL)
                .setMakesContact()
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
                    CLAW_ATTACK.preparePose().accept(creature, target);
                    creature.setProperty("LeechLifeTarget", -1);
                    creature.setProperty("LeechLifeCaptureEndTick", -1);
                    creature.setProperty("LeechLifeDamageTicks", 0);
                })
                .setOnMoveHitEffect(creature -> {
                    creature.setProperty("LeechLifeCaptureEndTick", creature.getTicksExisted() + 4);
                    CreatureMoveUtil.attackWithGeometry(creature, CLAW_ATTACK, 4);
                    creature.playSound(RiftSounds.getSound("generic_move.bite"), SoundCategory.NEUTRAL, 1f, 1f);
                })
                .setOnHitTargetEffect((creature, target, damage) -> {
                    if ((int) creature.getProperty("LeechLifeCaptureEndTick").getValue() < creature.getTicksExisted()
                            || !(target instanceof EntityLivingBase victim) || !isSuitableTarget(creature, victim)) {
                        return;
                    }
                    creature.setProperty("LeechLifeTarget", victim.getEntityId());
                    creature.setProperty("LeechLifeCaptureEndTick", -1);
                    holdTarget(creature, victim);
                })
                .setWhileMoveUseEffect((creature, target) -> {
                    int victimId = (int) creature.getProperty("LeechLifeTarget").getValue();
                    if (victimId < 0) return;
                    Entity held = creature.getEntityWorld().getEntityByID(victimId);
                    if (held instanceof EntityLivingBase victim && isSuitableTarget(creature, victim)) {
                        holdTarget(creature, victim);
                    }
                    else creature.finishMoveUse();
                })
                .setOnMoveEndEffect(LeechLifeBuilder::releaseTarget)
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCooldownMultiplier(6D)
                        .setMaxChargeUp(100)
                        .setPrereleaseEndEffect(creature -> {
                            Entity held = creature.getEntityWorld().getEntityByID((int) creature.getProperty("LeechLifeTarget").getValue());
                            if (!(held instanceof EntityLivingBase victim) || !isSuitableTarget(creature, victim)) {
                                creature.finishMoveUse();
                            }
                        })
                        .setReleaseDuringUseEffect((creature, chargeUp, target) -> {
                            Entity held = creature.getEntityWorld().getEntityByID((int) creature.getProperty("LeechLifeTarget").getValue());
                            if (!(held instanceof EntityLivingBase victim) || !isSuitableTarget(creature, victim)) {
                                creature.finishMoveUse();
                                return;
                            }
                            int damageTicks = (int) creature.getProperty("LeechLifeDamageTicks").getValue();
                            if (damageTicks % 10 == 0) {
                                float healthBefore = victim.getHealth();
                                if (creature.attackEntityAsMob(victim)) {
                                    float healthDrained = Math.clamp(healthBefore - victim.getHealth(), 0f, healthBefore);
                                    if (healthDrained > 0f) creature.heal(healthDrained);
                                }
                            }
                            creature.setProperty("LeechLifeDamageTicks", damageTicks + 1);
                            if (!victim.isEntityAlive()) {
                                creature.finishMoveUse();
                                return;
                            }
                            holdTarget(creature, victim);
                        })
                        .setReleaseEndEffect(LeechLifeBuilder::releaseTarget)
                );
    }

    private static void holdTarget(@NotNull ICreature creature, @NotNull EntityLivingBase victim) {
        Vec3d grip = creature.getLocatorWorldPos("leechLifeGrip");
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
        if (target instanceof EntityPlayer player && (player.isSpectator() || player.capabilities.disableDamage)) return false;

        double[] creatureSize = creature.getSize();
        double creatureVolume = creatureSize[0] * creatureSize[0] * creatureSize[1];
        double targetVolume = target.width * target.width * target.height;
        return creatureVolume * 8D >= targetVolume;
    }

    private static void releaseTarget(@NotNull ICreature creature) {
        creature.setProperty("LeechLifeTarget", -1);
        creature.setProperty("LeechLifeCaptureEndTick", -1);
        creature.setProperty("LeechLifeDamageTicks", 0);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("leech_life", MoveCategory.MELEE);
            this.setPriorityPredicate(LeechLifeBuilder::isSuitableTarget)
                    .addDetectionRule(new AnimatedHitboxDetectionRule(CLAW_ATTACK));
        }
    }
}
