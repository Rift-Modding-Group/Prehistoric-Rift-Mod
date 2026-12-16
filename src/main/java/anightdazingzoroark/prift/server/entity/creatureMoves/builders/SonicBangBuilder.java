package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRayEllipsoidImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class SonicBangBuilder extends CreatureMoveBuilder {
    public SonicBangBuilder() {
        this.setElement(Element.SONIC)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(80)
                .setStaminaCost(0.2f)
                .setCooldown(300)
                .setRequireFindTargetToUse()
                .setUseLookBasedFacing()
                .setOnMoveHitEffect(creature -> {
                    creature.playSound(RiftSounds.getSound("generic_move.stomp"), SoundCategory.NEUTRAL, 1f, 0.75f);
                    creature.createRay(createRay(), "tailSlamImpact");
                })
                .setOnMoveEndEffect(creature -> RiftLibRayHelper.killRay(creature.getAnimationData().getHolder(), "prift:sonic_bang"));
    }

    @NotNull
    public static RiftLibRayBuilder createRay() {
        return new RiftLibRayBuilder("prift:sonic_bang")
                .setImpactOnly()
                .setImpactShape(() -> new RiftLibRayEllipsoidImpactShape(1D, 0.3D, 0.7D).topOnly())
                .setMaxMotionDistance(6D)
                .setMotionSpeed(0.75D)
                .setOnlyOneSegment()
                .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                    if (!(rayCreator instanceof ICreature source)) return;
                    for (Entity hit : rayHitResult.hitEntities()) {
                        Entity victim = hit instanceof MultiPartEntityPart part ? (Entity) part.parent : hit;
                        if (victim instanceof EntityLivingBase && !source.isRelatedToEntity(victim)) {
                            source.attackEntityAsMob(hit);
                        }
                    }
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("sonic_bang", MoveCategory.MELEE);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && creature.isOnGround() && !creature.bodyTouchingLiquid())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(0D, 6D));
        }
    }
}
