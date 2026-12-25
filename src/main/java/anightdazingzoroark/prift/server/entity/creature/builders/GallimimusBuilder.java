package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;

import java.util.List;
import java.util.Map;

public class GallimimusBuilder extends RiftCreatureBuilder {
    public GallimimusBuilder() {
        this.setName("gallimimus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.OMNIVORE)
                .setCreatureElement(Element.NEUTRAL)
                .setTributeItemPartName("foot")
                .setStats(1, 2, 1, 5, 5)
                .setScaleRangeForAge(0.3f, 0.9f)
                .setSpawnEggColors(6045223, 9403247)
                .setMainHitboxSize(1.25f, 1.5f)
                .setHitboxInformation()
                .setMaxFallHeight(8)
                .setCanBeKnockedBack()
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint().setCanLeap(6, 0, 16))
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(9)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setControllerRideLocator("controllerPos")
                )
                .setIsHerder(6)
                .setFleeBehavior(16f, (creature, threat) -> !creature.isInHerd() || creature.isHerdLeader())
                .addDefaultFleeWhitelistEntry("human")
                .addDefaultFleeWhitelistEntry("carnivoreCreature")
                .addBlockBreakLevel("shovel", 0)
                .setBlockBreakAnimations("peck")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE})
                )
                //---moves---
                .setMaximumMoveSlots(1)
                .setSpawnMoves("kick")
                .setMoveAnimations("peck", "peck")
                .setMoveAnimations("kick", "kick")
                .setMoveAnimations("charge", "charge")
                .setLevelupMoves(Map.of(
                        1, List.of("peck"),
                        7, List.of("charge")
                ))
                //---food---
                .addDefaultFoodItemWhitelistEntry("fruit")
                .addDefaultFoodItemWhitelistEntry("vegetable")
                .addDefaultFoodItemWhitelistEntry("grass")
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("prift:raw_hemolymph")
                        .setPercentHealed(0.025f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("prift:cooked_hemolymph")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:spider_eye")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(10)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(12)
                                .setBiomes("tag:savanna")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 300, 0.5f, Breeding.Temperature.COLD), "minecraft:cake");
    }
}
