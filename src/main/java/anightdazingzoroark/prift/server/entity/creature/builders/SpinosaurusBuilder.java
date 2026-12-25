package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class SpinosaurusBuilder extends RiftCreatureBuilder {
    public SpinosaurusBuilder() {
        this.setName("spinosaurus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.PISCIVORE)
                .setCreatureElement(Element.WATER, Element.ELECTRIC)
                .setTributeItemPartName("node")
                .setStats(7.5, 6, 8, 6, 2)
                .setScaleRangeForAge(0.5f, 2.5f)
                .setSpawnEggColors(0x215278, 0xfdc055)
                .setMainHitboxSize(3.25f, 4f)
                .setMaxFallHeight(4)
                .setFallCreatesImpact()
                .setDaysUntilAdult(7)
                .setBreathableBlocks("water", "air")
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTameFactor(0.33f)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setOwnerFollowDistance(10f)
                        .setControllerRideLocator("controllerPos")
                )
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f
                                    && PrehistoricRiftAPI.entityInTargetGroup(threat, "human");
                        }
                )
                .setHitboxInformation(Map.of(
                        "leg", (creature, source) -> 0.25D,
                        "body", (creature, source) -> 0.75D,
                        "head", (creature, source) -> 1.25D,
                        "tail", (creature, source) -> 0.5D
                ))
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint().setCanSwim().setSwimSpeed(2.5D))
                .addBlockBreakLevel("pickaxe", 2)
                .addBlockBreakLevel("shovel", 2)
                .addBlockBreakLevel("axe", 2)
                .setBlockBreakAnimations("bite")
                //---moves---
                .setMaximumMoveSlots(5)
                .setSpawnMoves("bite", "scratch", "thunder_fist", "hydro_pump", "discharge")
                .setLevelupMoves(Map.of(
                        1, List.of("tail_whip", "aqua_tail", "aqua_spit"),
                        3, List.of("ice_fang", "thunder_fang", "metal_claw"),
                        5, List.of("sawblade_jaw", "power_roar", "thunder_slam"),
                        8, List.of("railgun", "bubble_bomb", "electro_spit"),
                        10, List.of("electro_beam", "whirlpool")
                ))
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("ice_fang", "bite")
                .setMoveAnimations("thunder_fang", "bite")
                .setMoveAnimations("scratch", "scratch_1", "scratch_2")
                .setMoveAnimations("thunder_fist", "scratch_1", "scratch_2")
                .setMoveAnimations("metal_claw", "scratch_1", "scratch_2")
                .setMoveAnimations("hydro_pump", "beam")
                .setMoveAnimations("sawblade_jaw", "bite")
                .setMoveAnimations("electro_beam", "beam")
                .setMoveAnimations("discharge", "discharge")
                .setMoveAnimations("tail_whip", "tail_whip")
                .setMoveAnimations("aqua_tail", "tail_whip")
                .setMoveAnimations("power_roar", "power_roar")
                .setMoveAnimations("aqua_spit", "spit")
                .setMoveAnimations("electro_spit", "spit")
                .setMoveAnimations("bubble_bomb", "spit")
                .setMoveAnimations("railgun", "railgun")
                .setMoveAnimations("thunder_slam", "thunder_slam")
                .setMoveAnimations("whirlpool", "whirlpool")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveRuleBuilder.MoveCategory[0];
                            if (creature.isUnableToPathToTarget()) return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.RANGED};
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                        .setCanSprintToAttack(8D, 16D)
                )
                //---targeting---
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("fish")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                //---food---
                .addDefaultFoodItemWhitelistEntry("meat")
                .addDefaultFoodItemWhitelistEntry("fish")
                //---spawning---
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setInWater(true)
                                .setMustSeeSky(true)
                                .setYLevelRange("SEA_LEVEL - 8", "MAX_WORLD_HEIGHT")
                                .setTimeRange(0, 12000)
                                .setWeight(7)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(2)
                                .setBiomes("tag:swamp")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 450, 1f, Breeding.Temperature.VERY_COLD), "minecraft:cake");
    }
}
