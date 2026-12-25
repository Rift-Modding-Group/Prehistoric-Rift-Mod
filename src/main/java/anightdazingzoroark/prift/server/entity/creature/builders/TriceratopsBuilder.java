package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class TriceratopsBuilder extends RiftCreatureBuilder {
    public TriceratopsBuilder() {
        this.setName("triceratops")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.HERBIVORE)
                .setCreatureElement(Element.GUARD)
                .setTributeItemPartName("horn")
                .setStats(6.5D, 4, 2, 6, 1)
                .setScaleRangeForAge(0.3f, 1.75f)
                .setSpawnEggColors(935177, 3631923)
                .setMainHitboxSize(2f, 2f)
                .setMaxFallHeight(4)
                .setFallCreatesImpact()
                .setDaysUntilAdult(5)
                .setHitboxInformation(Map.of("head", (creature, source) -> 0D))
                .setNavigation(new CreatureNavigationBuilder().setCanWalk()
                        .setCanSprint()
                        .setCanLeap(4D, 0, 12D)
                )
                .setSprint(new CreatureSprintBuilder()
                        .setSprintBasePower(60)
                        .setSprintCooldown(100)
                )
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTameFactor(0.75f)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setControllerRideLocator("controllerPos")
                )
                .setIsHerder(8)
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f && !creature.isInHerd()
                                    && (PrehistoricRiftAPI.entityInTargetGroup(threat, "human")
                                    || PrehistoricRiftAPI.entityInTargetGroup(threat, "carnivoreCreature"));
                        }
                )
                .addBlockBreakLevel("pickaxe", 1)
                .addBlockBreakLevel("axe", 1)
                .addBlockBreakLevel("shovel", 1)
                .setBlockBreakAnimations("headbutt")
                //---moves---
                .setMaximumMoveSlots(4)
                .setSpawnMoves("headbutt", "shield_bash", "charge", "belch")
                .setLevelupMoves(Map.of(
                        1, List.of("stomp"),
                        4, List.of("flame_charge", "volt_tackle", "slush_rush"),
                        6, List.of("tremor", "bide", "hammerhead"),
                        8, List.of("heavy_slam", "drill_rush", "sludge_wave")
                ))
                .setMoveAnimations("headbutt", "headbutt")
                .setMoveAnimations("stomp", "stomp")
                .setMoveAnimations("charge", "charge")
                .setMoveAnimations("belch", "belch")
                .setMoveAnimations("shield_bash", "headbutt")
                .setMoveAnimations("tremor", "stomp")
                .setMoveAnimations("bide", "bide")
                .setMoveAnimations("flame_charge", "charge")
                .setMoveAnimations("volt_tackle", "charge")
                .setMoveAnimations("slush_rush", "charge")
                .setMoveAnimations("heavy_slam", "heavy_slam")
                .setMoveAnimations("drill_rush", "drill_rush")
                .setMoveAnimations("sludge_wave", "sludge_wave")
                .setMoveAnimations("hammerhead", "stomp")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveCategory[0];
                            return new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED};
                        })
                        .setCanSprintToAttack(2D, 16D)
                        .setCanLeapToAttack(6D, 12D)
                )
                //---food---
                .addDefaultFoodItemWhitelistEntry("fruit")
                .addDefaultFoodItemWhitelistEntry("vegetable")
                .addDefaultFoodItemWhitelistEntry("grass")
                //---targeting---
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(15)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(10)
                                .setBiomes("tag:plains", "-tag:savanna")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 300, 1f, Breeding.Temperature.WARM), "minecraft:cake");
    }
}
