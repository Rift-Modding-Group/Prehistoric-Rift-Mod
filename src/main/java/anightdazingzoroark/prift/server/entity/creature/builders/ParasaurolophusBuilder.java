package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;

import java.util.List;
import java.util.Map;

public class ParasaurolophusBuilder extends RiftCreatureBuilder {
    public ParasaurolophusBuilder() {
        this.setName("parasaurolophus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.HERBIVORE)
                .setCreatureElement(Element.WIND)
                .setTributeItemPartName("horn")
                .setStats(5, 3, 5, 5, 2)
                .setScaleRangeForAge(0.3f, 1.5f)
                .setSpawnEggColors(10055190, 8920579)
                .setMainHitboxSize(2f, 2f)
                .setMaxFallHeight(4)
                .setCanBeKnockedBack()
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setControllerRideLocator("controllerPos")
                )
                .setHitboxInformation()
                .setIsHerder(8)
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f && !creature.isInHerd()
                                    && (PrehistoricRiftAPI.entityInTargetGroup(threat, "human")
                                    || PrehistoricRiftAPI.entityInTargetGroup(threat, "carnivoreCreature"));
                        }
                )
                .setBlockBreakAnimations("headbutt")
                .addBlockBreakLevel("shovel", 0)
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveRuleBuilder.MoveCategory[0];
                            double distance = creature.horizontalDistanceFromEntity(target);
                            if (distance >= 12D) return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.RANGED};
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE};
                        })
                )
                .setMaximumMoveSlots(3)
                .setSpawnMoves("headbutt", "blow", "sonic_shriek")
                .setLevelupMoves(Map.of(
                        1, List.of("belch"),
                        4, List.of("scale_shed", "bullet_seed"),
                        8, List.of("aeroblast", "tornado"),
                        10, List.of("hurricane", "sonic_blast")
                ))
                .setMoveAnimations("headbutt", "headbutt")
                .setMoveAnimations("blow", "blow")
                .setMoveAnimations("sonic_shriek", "sonic_shriek")
                .setMoveAnimations("belch", "blow")
                .setMoveAnimations("scale_shed", "scale_shed")
                .setMoveAnimations("bullet_seed", "aeroblast")
                .setMoveAnimations("aeroblast", "aeroblast")
                .setMoveAnimations("tornado", "tornado")
                .setMoveAnimations("sonic_blast", "aeroblast")
                .setMoveAnimations("hurricane", "blow")
                //---targeting---
                .addDefaultFoodItemWhitelistEntry("fruit")
                .addDefaultFoodItemWhitelistEntry("vegetable")
                .addDefaultFoodItemWhitelistEntry("grass")
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(20)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(12)
                                .setBiomes("tag:plains", "-tag:savanna")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 300, 1f, Breeding.Temperature.COLD), "minecraft:cake");
    }
}
