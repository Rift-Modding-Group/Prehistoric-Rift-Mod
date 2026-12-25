package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveChargeupBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.DistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

public class IcicleSheetBuilder extends CreatureMoveBuilder {
    private static final int ROW_INTERVAL = 3;
    private static final int ROW_COUNT = 5;
    private static final int PASS_TICKS = ROW_COUNT * ROW_INTERVAL;

    public IcicleSheetBuilder() {
        this.setElement(Element.ICE)
                .setMoveType(MoveType.PHYSICAL)
                .setBasePower(35)
                .setStaminaCost(0.12f)
                .setCanUse(ICreature::isFlying)
                .setRequireFindTargetToUse()
                .setMoveChargeupBuilder(new CreatureMoveChargeupBuilder()
                        .setCooldownMultiplier(30D * 20 / PASS_TICKS)
                        .setChargeType(CreatureMoveChargeupBuilder.ChargeType.CHARGE_UP_WHILE_USE)
                        .setCanRotateWhileCharging()
                        .setMaxChargeUp(PASS_TICKS)
                        .setPrereleaseEndEffect(creature -> creature.prepareRush(4D, PASS_TICKS, false, true, true, null))
                        .setReleaseDuringUseEffect((creature, charge, target) -> {
                            if (!creature.isFlying()) {
                                creature.finishMoveUse();
                                return;
                            }
                            if (charge % ROW_INTERVAL != 0 || !(creature.getEntityWorld() instanceof WorldServer world)) return;

                            // Forward travel spaces the rows. Each volley falls straight down.
                            int row = charge / ROW_INTERVAL;
                            Vec3d lateral = Vec3d.fromPitchYaw(0f, creature.getModelYaw() + 90f);
                            Vec3d center = creature.getEntityBoundingBox().getCenter();
                            creature.playSound(RiftSounds.getSound("generic_ice.hit"), SoundCategory.NEUTRAL, 0.7f, 1.2f + row * 0.1f);
                            for (int column = -2; column <= 2; column++) {
                                Vec3d origin = center.add(lateral.scale(column));
                                creature.launchProjectile(new ProjectileBuilder()
                                        .setName("icicle_spear")
                                        .setProjectileModel(ProjectileBuilder.ProjectileModel.CUSTOM)
                                        .setRotateAlongPitch()
                                        .setSpawnPosition(source -> origin)
                                        .setEntityHitPredicate((projectile, entity) -> entity.canBeCollidedWith() && !creature.isRelatedToEntity(entity))
                                        .setImpactSoundEvent(RiftSounds.getSound("generic_ice.hit"))
                                        .setOnImpactFromCreatureEffect((source, projectile, hit, position) -> world.spawnParticle(
                                                EnumParticleTypes.SNOW_SHOVEL, position.x, position.y, position.z,
                                                8, 0.18D, 0.12D, 0.18D, 0.12D
                                        )), 1.5f, 0f, 90f, 0f);
                            }
                        })
                );
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("icicle_sheet", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive()
                            && target.getEntityBoundingBox().getCenter().y < creature.getEntityBoundingBox().getCenter().y)
                    .addDetectionRule(new DistanceFromUserDetectionRule(16D))
                    .setDontPathToTarget();
        }
    }
}
