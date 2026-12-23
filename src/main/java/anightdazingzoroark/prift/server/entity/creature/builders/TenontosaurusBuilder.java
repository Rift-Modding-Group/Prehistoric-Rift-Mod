package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;

import java.util.List;
import java.util.Map;

public class TenontosaurusBuilder extends RiftCreatureBuilder {
    public TenontosaurusBuilder() {
        this.setName("tenontosaurus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.HERBIVORE)
                .setCreatureElement(Element.GRASS, Element.POISON)
                .setTributeItemPartName("feather")
                .setStats(6, 3, 5, 4, 2)
                .setScaleRangeForAge(0.3f, 1.75f)
                .setSpawnEggColors(0x8F6F42, 0x0F0F0F)
                .setMainHitboxSize(2f, 2f)
                .setHitboxInformation()
                .setCanBeKnockedBack()
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(27)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setControllerRideLocator("controllerPos")
                )
                .addBlockBreakLevel("shovel", 1)
                .setBlockBreakAnimations("tail_whip")
                //---move stuff---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED})
                        .setCanSprintToAttack(6D, 16D)
                )
                .setMaximumMoveSlots(4)
                .setSpawnMoves("tail_whip", "leaf_dart", "hypnosis_powder", "ally_call")
                .setLevelupMoves(Map.of(
                        1, List.of("poison_powder", "paralysis_powder", "belch"),
                        3, List.of("feather_dart", "root_spike"),
                        6, List.of("vine_cage"),
                        9, List.of("solar_beam", "sludge_wave")
                ))
                .setMoveAnimations("tail_whip", "tail_whip")
                .setMoveAnimations("leaf_dart", "tail_whip")
                .setMoveAnimations("feather_dart", "tail_whip")
                .setMoveAnimations("hypnosis_powder", "hypnosis_powder")
                .setMoveAnimations("poison_powder", "hypnosis_powder")
                .setMoveAnimations("paralysis_powder", "hypnosis_powder")
                .setMoveAnimations("ally_call", "ally_call")
                .setMoveAnimations("belch", "belch")
                .setMoveAnimations("root_spike", "stomp")
                .setMoveAnimations("vine_cage", "stomp")
                .setMoveAnimations("solar_beam", "beam")
                .setMoveAnimations("sludge_wave", "beam")
                //---targeting---
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f
                                    && (PrehistoricRiftAPI.entityInTargetGroup(threat, "human")
                                    || PrehistoricRiftAPI.entityInTargetGroup(threat, "carnivoreCreature"));
                        }
                )
                //---food stuff---
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:brown_mushroom")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.1f).build())
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:red_mushroom")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.1f).build())
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setWeight(10)
                                .setYLevelRange("SEA_LEVEL", "MAX_WORLD_HEIGHT")
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(4)
                                .setBiomes("tag:spooky")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 180, 1f, Breeding.Temperature.WARM), "minecraft:cake");
    }
}
