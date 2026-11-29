package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.BoundingBoxDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRayEllipsoidImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class StompBuilder extends CreatureMoveBuilder {
    public StompBuilder() {
        this.setStaminaCost(0.02f)
                .setBasePower(30)
                .setRequireFindTargetToUse()
                .setMoveType(CreatureMoveBuilder.MoveType.PHYSICAL)
                .setOnMoveHitEffect(creature -> {
                    creature.createRay(
                            new RiftLibRayBuilder("prift:stomp")
                                    .setImpactOnly()
                                    .setImpactShape(() -> new RiftLibRayEllipsoidImpactShape(1D, 0.2D, 1D).topOnly())
                                    .setMaxMotionDistance(5D)
                                    .setOnlyOneSegment()
                                    .setMotionSpeed(1.5D)
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature source)) return;
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            if (hitEntity instanceof EntityLivingBase) source.attackEntityAsMob(hitEntity);
                                        }
                                    }),
                            "stompOrigin"
                    );
                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            RiftSounds.getSound("generic_move.stomp"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("stomp", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> {
                        return target != null && target.isEntityAlive() && !creature.bodyTouchingLiquid()
                                && creature.isOnGround()
                                && creature.aabbIntersectsBoundingBox(target.getEntityBoundingBox(), "stompHitZone");
                    })
                    .addDetectionRule(new BoundingBoxDetectionRule("stompHitZone"))
                    .setDontPathToTarget();
        }
    }
}
