package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class TyrannosaurusBuilder extends RiftCreatureBuilder {
    public TyrannosaurusBuilder() {
        this.setName("tyrannosaurus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.FIRE)
                .setTributeItemPartName("arm")
                .setStats(9, 7, 5, 7, 3)
                .setScaleRangeForAge(0.5f, 3.25f)
                .setSpawnEggColors(3670016, 2428687)
                .setMainHitboxSize(3.25f, 4f)
                .setMaxFallHeight(4)
                .setFallCreatesImpact()
                .setDaysUntilAdult(7)
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTameFactor(0.33f)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setOwnerFollowDistance(9f)
                        .setControllerRideLocator("controllerPos")
                )
                .setRetaliateWhenAttacked()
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
                .setNavigation(new CreatureNavigationBuilder().setCanWalk()
                        .setCanSprint()
                        .setCanLeap(4D, 0, 12D)
                )
                .addBlockBreakLevel("pickaxe", 2)
                .addBlockBreakLevel("shovel", 2)
                .addBlockBreakLevel("axe", 2)
                .setBlockBreakAnimations("bite")
                //---moves---
                .setMaximumMoveSlots(5)
                .setSpawnMoves("bite", "stomp", "fire_fang", "power_roar", "flamethrower")
                .setLevelupMoves(Map.of(
                        1, List.of("fireball", "thunder_fang", "snarl"),
                        3, List.of("toxic_haze", "flame_spit"),
                        5, List.of("willowisp", "flame_charge"),
                        6, List.of("tremor", "crunch", "sawblade_jaw"),
                        9, List.of("sonic_blast", "magma_storm", "heavy_slam")
                ))
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("fire_fang", "bite")
                .setMoveAnimations("thunder_fang", "bite")
                .setMoveAnimations("stomp", "stomp")
                .setMoveAnimations("flame_spit", "flame_spit")
                .setMoveAnimations("willowisp", "flame_spit")
                .setMoveAnimations("power_roar", "power_roar")
                .setMoveAnimations("flamethrower", "flamethrower")
                .setMoveAnimations("fireball", "flame_spit")
                .setMoveAnimations("toxic_haze", "flamethrower")
                .setMoveAnimations("tremor", "stomp")
                .setMoveAnimations("flame_charge", "charge")
                .setMoveAnimations("snarl", "flame_spit")
                .setMoveAnimations("crunch", "bite")
                .setMoveAnimations("sonic_blast", "flamethrower")
                .setMoveAnimations("magma_storm", "power_roar")
                .setMoveAnimations("heavy_slam", "heavy_slam")
                .setMoveAnimations("sawblade_jaw", "bite")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveCategory[0];
                            if (creature.isUnableToPathToTarget()) return new MoveCategory[]{MoveCategory.RANGED};
                            return new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED};
                        })
                        .setCanSprintToAttack(8D, 16D)
                        .setCanLeapToAttack(6D, 12D)
                )
                //---targeting---
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultFoodItemWhitelistEntry("meat")
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(7)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(4)
                                .setBiomes("tag:plains", "-tag:savanna", "-tag:cold"),
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(10)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(4)
                                .setBiomes("tag:mountain", "-tag:cold")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 450, 1f, Breeding.Temperature.VERY_WARM), "minecraft:cake");
    }
}
