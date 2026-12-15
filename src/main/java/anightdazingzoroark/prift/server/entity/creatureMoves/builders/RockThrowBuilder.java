package anightdazingzoroark.prift.server.entity.creatureMoves.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.detectionRule.HitboxDistanceFromUserDetectionRule;
import anightdazingzoroark.prift.api.projectile.ProjectileBuilder;
import anightdazingzoroark.prift.api.projectile.ProjectileTrail;
import anightdazingzoroark.prift.server.sound.RiftSounds;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceBillboardComponent;
import anightdazingzoroark.riftlib.particle.particleComponent.particleAppearance.AppearanceTintingComponent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import org.jetbrains.annotations.NotNull;

public class RockThrowBuilder extends CreatureMoveBuilder {
    public RockThrowBuilder() {
        this.setBasePower(50)
                .setMoveType(MoveType.PHYSICAL)
                .setElement(Element.EARTH)
                .setElement(PrehistoricRiftAPI::getTerrainElement)
                .setStaminaCost(0.08f)
                .setCooldown(100)
                .setRequireFindTargetToUse()
                .setPreventMovement()
                .setUseLookBasedFacing()
                .setRiddenAimingType(RiddenAimingType.RANGED)
                .setRiddenPitchBounds(-75f, 35f)
                .setRiddenCrosshairType(RiddenCrosshairType.POINT)
                .setOnMoveHitEffect(creature -> {
                    EntityLivingBase target = creature.getAttackTarget();
                    if (creature.getControllingPassenger() == null && (target == null || !target.isEntityAlive())) return;
                    ProjectileBuilder projectile = createProjectile(PrehistoricRiftAPI.getTerrainElement(creature));
                    creature.playSound(RiftSounds.getSound("generic_move.projectile"), SoundCategory.NEUTRAL, 1f, 1f);
                    if (creature.getControllingPassenger() != null) creature.launchProjectile(projectile, 1.5f, 0f);
                    else creature.launchProjectile(projectile, target, 1.5f, 0f);
                });
    }

    @NotNull
    public static ProjectileBuilder createProjectile(@NotNull Element element) {
        String name;
        int color;
        AppearanceBillboardComponent.Builder appearance;
        switch (element) {
            case ICE -> {
                name = "rock_throw_ice";
                color = 0xDDF5FF;
                appearance = ProjectileTrail.makeAppearanceForParticleTrail()
                        .setSize(0.15D, 0.15D).setTextureWidth(128).setTextureHeight(128)
                        .setUv(48D, 0D).setUvSize(8D, 8D);
            }
            case FIRE -> {
                name = "rock_throw_fire";
                color = 0xFFFFFF;
                appearance = ProjectileTrail.makeAppearanceForParticleTrail()
                        .setSize(0.2D, 0.2D).setTextureWidth(128).setTextureHeight(128)
                        .setUv(0D, 24D).setUvSize(8D, 8D);
            }
            default -> {
                name = "rock_throw";
                color = 0x8C8378;
                appearance = ProjectileTrail.DUST_APPEARANCE.copy();
            }
        }
        return new ProjectileBuilder().setName(name)
                .setProjectileModel(ProjectileBuilder.ProjectileModel.CUBE)
                .setImpactSoundEvent(SoundEvents.BLOCK_STONE_HIT)
                .setProjectileTrail(ProjectileTrail.makeBuilderForParticleTrail()
                        .addParticleComponent(appearance)
                        .addParticleComponent(new AppearanceTintingComponent.Builder().setColor(color, false)))
                .setOnImpactFromCreatureEffect((shooter, rock, target, hitPos) -> {
                    PrehistoricRiftAPI.applyTerrainRockHitEffect(element, shooter, target);
                });
    }

    public static class Rule extends MoveRuleBuilder {
        public Rule() {
            super("rock_throw", MoveCategory.RANGED);
            this.setPriorityPredicate((creature, target) -> target != null && target.isEntityAlive())
                    .addDetectionRule(new HitboxDistanceFromUserDetectionRule(4D))
                    .setDontPathToTarget();
        }
    }
}
