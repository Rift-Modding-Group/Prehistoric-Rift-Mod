package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class StegosaurusBuilder extends RiftCreatureBuilder {
    public StegosaurusBuilder() {
        this.setName("stegosaurus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.HERBIVORE)
                .setCreatureElement(Element.GUARD)
                .setTributeItemPartName("plate")
                .setStats(5.5, 5, 2, 4, 2)
                .setScaleRangeForAge(0.3f, 2.125f)
                .setSpawnEggColors(1731840, 16743424)
                .setMainHitboxSize(2.125f, 2.5f)
                .setMaxFallHeight(4)
                .setFallCreatesImpact()
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTameFactor(0.75f)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setControllerRideLocator("controllerPos")
                )
                .setHitboxInformation(Map.of(
                        "leg", (creature, source) -> 0.25D,
                        "body", (creature, source) -> 0.75D,
                        "head", (creature, source) -> 1.25D,
                        "tail", (creature, source) -> 0.25D
                ))
                .setIsHerder(8)
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f && !creature.isInHerd()
                                    && (PrehistoricRiftAPI.entityInTargetGroup(threat, "human")
                                    || PrehistoricRiftAPI.entityInTargetGroup(threat, "carnivoreCreature"));
                        }
                )
                .addBlockBreakLevel("axe", 1)
                .addBlockBreakLevel("shovel", 1)
                .setBlockBreakAnimations("tail_slam")
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveCategory[0];
                            double distance = creature.horizontalDistanceFromEntity(target);
                            if (distance >= 12D) return new MoveCategory[]{MoveCategory.RANGED};
                            return new MoveCategory[]{MoveCategory.MELEE};
                        })
                )
                .setMaximumMoveSlots(4)
                .setSpawnMoves("tail_stab", "tail_slam", "thagomize", "plate_fling")
                .setLevelupMoves(Map.of(
                        1, List.of("belch"),
                        4, List.of("scale_shed"),
                        7, List.of("bide", "weakness_exploiter"),
                        10, List.of("seed_bomb", "hyper_cutter", "superpower")
                ))
                .setMoveAnimations("tail_stab", "tail_stab")
                .setMoveAnimations("tail_slam", "tail_slam")
                .setMoveAnimations("thagomize", "thagomize")
                .setMoveAnimations("plate_fling", "plate_fling")
                .setMoveAnimations("belch", "spit")
                .setMoveAnimations("seed_bomb", "spit")
                .setMoveAnimations("scale_shed", "scale_shed")
                .setMoveAnimations("hyper_cutter", "tail_stab")
                .setMoveAnimations("bide", "thagomize")
                .setMoveAnimations("weakness_exploiter", "tail_stab")
                .setMoveAnimations("superpower", "tail_stab")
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
                                .setWeight(15)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(12)
                                .setBiomes("tag:plains", "-tag:savanna")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 300, 1f, Breeding.Temperature.WARM), "minecraft:cake");
    }
}
