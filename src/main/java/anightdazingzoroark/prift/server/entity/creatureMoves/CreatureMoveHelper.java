package anightdazingzoroark.prift.server.entity.creatureMoves;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.AnimatedHitboxDetectionRule.AttackPreview;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DetectionRule;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.riftlib.core.snapshot.BoneSnapshot;
import anightdazingzoroark.riftlib.hitbox.HitboxBounds;
import anightdazingzoroark.riftlib.hitbox.OrientedBox;
import anightdazingzoroark.riftlib.hitbox.RiftLibCollisionHitbox;
import anightdazingzoroark.riftlib.model.AnimatedBoundingBox;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class CreatureMoveHelper {
    public static boolean hasSameElementAttackBonus(@NotNull CreatureMoveBuilder move, @NotNull Element[] userElements) {
        return hasSameElementAttackBonus(move, userElements, null);
    }

    public static boolean hasSameElementAttackBonus(@NotNull CreatureMoveBuilder move, @NotNull Element[] userElements, @Nullable ICreature user) {
        if (move.getMoveType() == CreatureMoveBuilder.MoveType.STATUS || move.getBasePower() <= 0) return false;
        Element moveElement;
        if (user != null && move.getElementProvider() != null) {
            moveElement = move.getElementProvider().apply(user);
        }
        else moveElement = move.getElement();
        return Arrays.stream(userElements).anyMatch(element -> element == moveElement);
    }

    public static double getBasePowerWithElementBonus(@NotNull CreatureMoveBuilder move, @NotNull Element[] userElements) {
        return getBasePowerWithElementBonus(move, userElements, null);
    }

    public static double getBasePowerWithElementBonus(@NotNull CreatureMoveBuilder move, @NotNull Element[] userElements, @Nullable ICreature user) {
        return move.getBasePower() * (hasSameElementAttackBonus(move, userElements, user) ? 1.5D : 1D);
    }

    //calculate the damage a move will do to hit targets
    public static double calculateDamage(@NotNull RiftCreature attackingCreature, @Nullable Entity hitEntity) {
        return calculateDamage(attackingCreature, hitEntity, attackingCreature.getCreatureMoves().getMoveBuilderCurrentMove());
    }

    public static double calculateDamage(@NotNull RiftCreature attackingCreature, @Nullable Entity hitEntity, @Nullable CreatureMoveBuilder moveBuilder) {
        if (moveBuilder == null || !moveBuilder.isValid() || moveBuilder.getBasePower() <= 0) return 0D;

        //get stat value
        double statValueToUse = 0D;
        if (moveBuilder.getMoveType() == CreatureMoveBuilder.MoveType.PHYSICAL) {
            statValueToUse = attackingCreature.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        }
        else if (moveBuilder.getMoveType() == CreatureMoveBuilder.MoveType.SPECIAL) {
            statValueToUse = attackingCreature.getEntityAttribute(RiftCreature.ELEMENTAL_DAMAGE_ATTRIBUTE).getAttributeValue();
        }

        //get base power
        int basePower = moveBuilder.getBasePower();
        double finalBasePower = getBasePowerWithElementBonus(moveBuilder, attackingCreature.getPhaseConfiguration().getElement(), attackingCreature);
        //normal multiplier
        if (moveBuilder.getMovePowerMultiplier() != null && hitEntity != null) {
            finalBasePower *= moveBuilder.getMovePowerMultiplier().apply(attackingCreature, hitEntity);
        }
        //multiplier from chargeup
        if (moveBuilder.getMoveChargeupBuilder() != null) {
            int chargeUpTicks = attackingCreature.getCreatureMoves().getCurrentMoveChargeUpTicks();
            double basePowerMultiplier = moveBuilder.getMoveChargeupBuilder().getBasePowerMultiplier().apply(
                    attackingCreature, basePower, chargeUpTicks
            );
            finalBasePower *= basePowerMultiplier;
        }
        finalBasePower *= 0.005D; //small multiplier

        return statValueToUse * finalBasePower;
    }

    public static boolean targetMatchesAnyDetectionRule(@NotNull List<DetectionRule> rules, @NotNull ICreature creature, @NotNull EntityLivingBase target) {
        if (rules.isEmpty()) return true;
        for (DetectionRule detection : rules) {
            if (detection instanceof AnimatedHitboxDetectionRule animated && target.isEntityAlive()) {
                AttackPreview preview = animated.createPreview(creature, target);
                if (preview != null) {
                    float yaw = creature.getModelYaw();
                    if (creature.getCurrentMove().isEmpty()) yaw = creature.getLookBasedAttackYaw(target);
                    if (intersectsAttackPreview(preview, creature.getPositionVector(), yaw,
                            AnimatedHitboxDetectionRule.getTargetBounds(target))) return true;
                    continue;
                }
            }
            // Untagged attackers use the detection rule's vanilla melee reach.
            if (detection.targetWithinRange(creature, target)) return true;
        }
        return false;
    }

    public static boolean intersectsAttackPreview(
            @NotNull AttackPreview preview, @NotNull Vec3d position, float yaw, @NotNull List<AxisAlignedBB> targets
    ) {
        // The corners of a rotated attack's enclosing AABB can lie beyond the actual strike.
        for (Map.Entry<AnimatedBoundingBox, List<Map<String, BoneSnapshot>>> entry : preview.poses().entrySet()) {
            for (Map<String, BoneSnapshot> pose : entry.getValue()) {
                OrientedBox strike = entry.getKey().getWorldSpaceBox(preview.scale(), yaw, position, pose);
                for (AxisAlignedBB target : targets) {
                    if (target instanceof HitboxBounds bounds) {
                        for (RiftLibCollisionHitbox<?> part : bounds.parts()) {
                            if (!part.isDisabled() && part.shape().intersects(strike)) return true;
                        }
                    }
                    else if (strike.intersects(target)) return true;
                }
            }
        }
        return false;
    }
}
