package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.ray.RiftLibRayBuilder;
import anightdazingzoroark.riftlib.ray.RiftLibRayHelper;
import anightdazingzoroark.riftlib.ray.rayShape.impact.RiftLibRaySphereImpactShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

public class SonicShriekBuilder extends CreatureMoveBuilder {
    public SonicShriekBuilder() {
        this.setStaminaCost(0.15f)
                .setRequireFindTargetToUse()
                .setMoveType(CreatureMoveBuilder.MoveType.SPECIAL)
                .setElement(Element.SONIC)
                .setOnMoveHitEffect(creature -> {
                    Vec3d creaturePos = creature.getPositionVector();
                    creature.getEntityWorld().playSound(
                            null, creaturePos.x, creaturePos.y, creaturePos.z,
                            RiftSounds.getSound("sonic_shriek.use"),
                            SoundCategory.NEUTRAL, 1f, 1f
                    );
                    creature.createRay(
                            new RiftLibRayBuilder("prift:sonic_shriek")
                                    .setImpactOnly()
                                    .setImpactShape(() -> new RiftLibRaySphereImpactShape().topOnly())
                                    .setMaxMotionDistance(12D)
                                    .setMotionSpeed(1.5D)
                                    .setImpactCreationInterval(5)
                                    .setHitHandler((rayCreator, rayOrigin, rayHitResult) -> {
                                        if (!(rayCreator instanceof ICreature)) return;
                                        for (Entity hitEntity : rayHitResult.hitEntities()) {
                                            if (!(hitEntity instanceof EntityLivingBase hitLiving)) continue;
                                            if (creature.isRelatedToEntity(hitLiving)) continue;
                                            hitLiving.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100, 255));
                                        }
                                    }),
                            "centerPoint"
                    );
                })
                .setOnMoveEndEffect(creature -> RiftLibRayHelper.killRay(
                        creature.getAnimationData().getHolder(), "prift:sonic_shriek"
                ))
                .setCooldown(1200);
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("sonic_shriek", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> {
                        if (target == null || !target.isEntityAlive()) return false;

                        if (creature.isTamed() && creature.atFrustrationThreshold()) return true;
                        else if (creature.isInHerd() && creature.isHerdLeader()) return true;
                        else if (!creature.isInHerd() && creature.atFrustrationThreshold()) return true;

                        return false;
                    })
                    .setUseWhenFrustrated()
                    .setDontPathToTarget();
        }
    }
}
