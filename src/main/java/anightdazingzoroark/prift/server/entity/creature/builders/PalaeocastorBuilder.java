package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;

import java.util.List;
import java.util.Map;

public class PalaeocastorBuilder extends RiftCreatureBuilder {
    public PalaeocastorBuilder() {
        this.setName("palaeocastor")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.MAMMAL)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.TERRAVORE)
                .setCreatureElement(Element.EARTH)
                .setTributeItemPartName("tail")
                .setStats(1, 1.5, 1, 2, 2)
                .setScaleRangeForAge(0.25f, 1f)
                .setSpawnEggColors(3881787, 855309)
                .setMainHitboxSize(0.75f, 0.75f)
                .setMaxFallHeight(4)
                .setCanBeKnockedBack()
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint().setCanLeap(2, 0, 8)
                        .setCanBurrow("minecraft:stone", "minecraft:cobblestone", "minecraft:dirt", "minecraft:grass"))
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(9)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                )
                .addBlockBreakLevel("pickaxe", 2)
                .addBlockBreakLevel("shovel", 0)
                .setBlockBreakAnimations("scratch_1", "scratch_2")
                //---moves---
                .setLeapDealsContactDamage(10)
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED})
                        .setCanSprintToAttack(4, 8)
                        .setCanLeapToAttack(4, 8)
                        .setCanBurrowToAttack(2, 16)
                )
                .setMaximumMoveSlots(2)
                .setSpawnMoves("scratch", "mudball")
                .setLevelupMoves(Map.of(
                        1, List.of("charge", "rock_throw"),
                        4, List.of("metal_claw", "rollout"),
                        7, List.of("tremor", "night_slash"),
                        10, List.of("drill_rush", "boulder_dash")
                ))
                .setMoveAnimations("scratch", "scratch_1", "scratch_2")
                .setMoveAnimations("mudball", "mudball")
                .setMoveAnimations("rock_throw", "mudball")
                .setMoveAnimations("charge", "charge")
                .setMoveAnimations("metal_claw", "scratch_1", "scratch_2")
                .setMoveAnimations("rollout", "rollout")
                .setMoveAnimations("night_slash", "scratch_1", "scratch_2")
                .setMoveAnimations("tremor", "stomp")
                .setMoveAnimations("drill_rush", "charge")
                .setMoveAnimations("boulder_dash", "charge")
                //---food---
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:coal:0")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:cobblestone")
                        .setPercentHealed(0.025f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:stone:0")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:stone:1")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:stone:2")
                        .setPercentHealed(0.2f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:stone:3")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:stone:4")
                        .setPercentHealed(0.2f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:stone:5")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:stone:6")
                        .setPercentHealed(0.2f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                //---targeting---
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f
                                    && PrehistoricRiftAPI.entityInTargetGroup(threat, "human");
                        }
                )
                .setRetaliateWhenAttacked()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.CAVE)
                                .setOnLand(true)
                                .setYLevelRange(0, "SEA_LEVEL - 8")
                                .setWeight(10)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(4)
                                .setBiomes("all")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.PREGNANCY, 90, 1f, null), "minecraft:cake");
    }
}
