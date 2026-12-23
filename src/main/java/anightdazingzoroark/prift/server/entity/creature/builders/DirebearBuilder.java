package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;

import java.util.List;
import java.util.Map;

public class DirebearBuilder extends RiftCreatureBuilder {
    private static final String RAGE = "DirebearRage";
    private static final int MAX_RAGE = 600;

    public DirebearBuilder() {
        this.setName("direbear")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.MAMMAL)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.OMNIVORE)
                .setCreatureElement(Element.GUARD)
                .setTributeItemPartName("fur")
                .setStats(7.5, 5, 2, 7, 1)
                .setScaleRangeForAge(0.75f, 1.375f)
                .setSpawnEggColors(0x543E25, 0x694E2D)
                .setMainHitboxSize(1f, 1.25f)
                .setHitboxInformation(Map.of(
                        "body", (creature, damageSource) -> creature.getPhase().equals("rage") ? 0.25D : 1D
                ))
                .setDaysUntilAdult(5)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanClimb().setCanSprint())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setInventorySize(18)
                )
                .setBlockBreakAnimations("stomp")
                .addBlockBreakLevel("axe", 2)
                .addBlockBreakLevel("shovel", 0)
                .setMoveHotbarMeter(RAGE, 0, MAX_RAGE, 0xEF4036)
                .setOnDamageDealt((creature, target, damage, madeContact) -> {
                    if (!madeContact || creature.getIsSleeping() || !creature.getPhase().isEmpty()) return;
                    int rage = creature.hasProperty(RAGE) ? (int) creature.getProperty(RAGE).getValue() : 0;
                    int ragePerHit = creature.getRNG().nextInt(50, 81);
                    creature.setProperty(RAGE, Math.min(MAX_RAGE, rage + ragePerHit), true);
                })
                .setPhaseEntryAnimation("exit_rage")
                .addPhase("rage", new CreaturePhaseBuilder()
                        .setPhaseEntryAnimation("enter_rage")
                        .setHasDifferentTexture()
                        .setHasDifferentAnimations()
                        .setStats(7.5, 7, 4, 4, 2)
                        .setMainHitboxSize(1f, 2f)
                        .setSetupAnimations(Map.of("upright", creature -> true))
                        .setMoveFadeOutSeconds(0D)
                        .setBlockBreakAnimations("scratch_1", "scratch_2")
                        .setMaximumMoveSlots(3)
                        .setSpawnMoves("scratch", "frenzy_claw", "power_roar")
                        .setLevelupMoves(Map.of(
                                1, List.of("snarl", "metal_claw"),
                                3, List.of("belch", "seed_bomb"),
                                6, List.of("tremor", "hyper_cutter", "axe_head"),
                                8, List.of("boulder_dash", "heavy_slam"),
                                10, List.of("sonic_blast", "superpower")
                        ))
                        .setMoveAnimations("scratch", "scratch_1", "scratch_2")
                        .setMoveAnimations("frenzy_claw", "frenzy_claw")
                        .setMoveAnimations("power_roar", "power_roar")
                        .setMoveAnimations("snarl", "weak_roar")
                        .setMoveAnimations("metal_claw", "scratch_1", "scratch_2")
                        .setMoveAnimations("belch", "spit")
                        .setMoveAnimations("seed_bomb", "spit")
                        .setMoveAnimations("tremor", "slam")
                        .setMoveAnimations("hyper_cutter", "scratch_1", "scratch_2")
                        .setMoveAnimations("axe_head", "slam")
                        .setMoveAnimations("boulder_dash", "charge")
                        .setMoveAnimations("heavy_slam", "slam")
                        .setMoveAnimations("sonic_blast", "sonic_blast")
                        .setMoveAnimations("superpower", "scratch_1", "scratch_2")
                )
                .setUpdateEffect(creature -> {
                    int rage = creature.hasProperty(RAGE) ? (int) creature.getProperty(RAGE).getValue() : 0;
                    if (creature.getIsSleeping()) {
                        if (rage > 0) creature.setProperty(RAGE, 0, true);
                        if (creature.getPhase().equals("rage")) creature.setPhase("");
                    }
                    else if (creature.getPhase().equals("rage")) {
                        if (rage > 0) creature.setProperty(RAGE, rage - 1, true);
                        if (rage <= 1) creature.setPhase("");
                    }
                    else if (rage >= MAX_RAGE) creature.setPhase("rage");
                    else if (rage > 0 && creature.getCurrentMove().isEmpty()) creature.setProperty(RAGE, rage - 1, true);
                })
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveRuleBuilder.MoveCategory[0];
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                )
                .setMaximumMoveSlots(2)
                .setSpawnMoves("bite", "stomp")
                .setLevelupMoves(Map.of(
                        1, List.of("snarl", "bide"),
                        3, List.of("belch", "bullet_seed"),
                        6, List.of("fire_fang", "thunder_fang"),
                        8, List.of("crunch", "sludge_wave")
                ))
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("stomp", "stomp")
                .setMoveAnimations("snarl", "weak_roar")
                .setMoveAnimations("bide", "bide")
                .setMoveAnimations("belch", "spit")
                .setMoveAnimations("bullet_seed", "spray")
                .setMoveAnimations("fire_fang", "bite")
                .setMoveAnimations("thunder_fang", "bite")
                .setMoveAnimations("crunch", "bite")
                .setMoveAnimations("sludge_wave", "spray")
                //---targeting---
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f
                                    && PrehistoricRiftAPI.entityInTargetGroup(threat, "human");
                        }
                )
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                //---food---
                .addDefaultFoodItemWhitelistEntry("meat")
                .addDefaultFoodItemWhitelistEntry("fish")
                .addDefaultFoodItemWhitelistEntry("leaves")
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("prift:raw_hemolymph")
                        .setPercentHealed(0.025f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("prift:cooked_hemolymph")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setWeight(10)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(4)
                                .setYLevelRange("SEA_LEVEL", "MAX_WORLD_HEIGHT")
                                .setSpawnBlocksWhitelist("minecraft:leaves:-1", "minecraft:leaves2:-1", "minecraft:log:-1", "minecraft:log2:-1", "minecraft:packed_ice:-1")
                                .setBiomes("tag:forest&tag:cold", "tag:forest&tag:snowy", "tag:forest&tag:coniferous")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.PREGNANCY, 90, 1f, null), "minecraft:cake");
    }
}
