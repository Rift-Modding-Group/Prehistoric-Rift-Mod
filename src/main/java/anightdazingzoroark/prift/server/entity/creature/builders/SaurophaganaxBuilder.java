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

public class SaurophaganaxBuilder extends RiftCreatureBuilder {
    public SaurophaganaxBuilder() {
        this.setName("saurophaganax")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.LIGHT)
                .setTributeItemPartName("eye")
                .setStats(5, 8, 6, 7, 2)
                .setScaleRangeForAge(1f, 2f)
                .setSpawnEggColors(986895, 16737280)
                .setMainHitboxSize(0.2f, 2f)
                .setMaxFallHeight(4)
                .setDaysUntilAdult(7)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint())
                .setHitboxInformation()
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(27)
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setTameFactor(0.33f)
                )
                .setIsNocturnal()
                .addBlockBreakLevel("shovel", 2)
                .addBlockBreakLevel("pickaxe", 2)
                .addBlockBreakLevel("axe", 2)
                .setBlockBreakAnimations("bite")
                //---moves---
                .setSpawnMoves("bite", "headbutt", "light_blast")
                .setLevelupMoves(Map.of(
                        1, List.of("flash", "belch"),
                        3, List.of("thunder_fang", "fire_fang", "orb_bomb"),
                        5, List.of("sawblade_jaw", "axe_head"),
                        6, List.of("crunch", "starshock", "night_daze"),
                        9, List.of("flash_cannon", "star_of_doom", "umbral_ray")
                ))
                .setMaximumMoveSlots(3)
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("headbutt", "headbutt")
                .setMoveAnimations("light_blast", "light_blast")
                .setMoveAnimations("flash", "flash")
                .setMoveAnimations("belch", "spit")
                .setMoveAnimations("thunder_fang", "bite")
                .setMoveAnimations("fire_fang", "bite")
                .setMoveAnimations("orb_bomb", "spit")
                .setMoveAnimations("sawblade_jaw", "bite")
                .setMoveAnimations("axe_head", "headbutt")
                .setMoveAnimations("crunch", "bite")
                .setMoveAnimations("starshock", "spit")
                .setMoveAnimations("night_daze", "light_blast")
                .setMoveAnimations("flash_cannon", "flash_cannon")
                .setMoveAnimations("star_of_doom", "flash")
                .setMoveAnimations("umbral_ray", "flash_cannon")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (creature.isNocturnalDaytime()) return new MoveCategory[]{MoveCategory.MELEE};
                            return new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED};
                        })
                )
                //---food---
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:rotten_flesh")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:bone")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:gunpowder")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:spider_eye")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:fermented_spider_eye")
                        .setPercentHealed(0.025f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:slime_ball")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:ender_pearl")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:ghast_tear")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:blaze_rod")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:blaze_powder")
                        .setPercentHealed(0.025f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("minecraft:magma_cream")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("prift:raw_hemolymph")
                        .setPercentHealed(0.025f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                .addDefaultFoodItemWhitelistEntry(new RiftCreatureFood.Builder("prift:cooked_hemolymph")
                        .setPercentHealed(0.05f).setTamingEffectiveness(0.05f, 0.1f).build()
                )
                //---targeting---
                .addDefaultTargetWhitelistEntry("minecraft:cave_spider")
                .addDefaultTargetWhitelistEntry("minecraft:enderman")
                .addDefaultTargetWhitelistEntry("minecraft:spider")
                .addDefaultTargetWhitelistEntry("minecraft:zombie_pigman")
                .addDefaultTargetWhitelistEntry("minecraft:blaze")
                .addDefaultTargetWhitelistEntry("minecraft:creeper")
                .addDefaultTargetWhitelistEntry("minecraft:elder_guardian")
                .addDefaultTargetWhitelistEntry("minecraft:endermite")
                .addDefaultTargetWhitelistEntry("minecraft:ghast")
                .addDefaultTargetWhitelistEntry("minecraft:guardian")
                .addDefaultTargetWhitelistEntry("minecraft:husk")
                .addDefaultTargetWhitelistEntry("minecraft:magma_cube")
                .addDefaultTargetWhitelistEntry("minecraft:shulker")
                .addDefaultTargetWhitelistEntry("minecraft:silverfish")
                .addDefaultTargetWhitelistEntry("minecraft:skeleton")
                .addDefaultTargetWhitelistEntry("minecraft:slime")
                .addDefaultTargetWhitelistEntry("minecraft:stray")
                .addDefaultTargetWhitelistEntry("minecraft:wither_skeleton")
                .addDefaultTargetWhitelistEntry("minecraft:zombie")
                .addDefaultTargetWhitelistEntry("minecraft:zombie_villager")
                .setRetaliateWhenAttacked()
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f
                                    && PrehistoricRiftAPI.entityInTargetGroup(threat, "human");
                        }
                )
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setTimeRange(12000, 24000)
                                .setMustSeeSky(true)
                                .setYLevelRange("SEA_LEVEL - 8", "MAX_WORLD_HEIGHT")
                                .setWeight(15)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(1)
                                .setBiomes("all"),
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.CAVE)
                                .setOnLand(true)
                                .setYLevelRange(0, "SEA_LEVEL - 8")
                                .setWeight(15)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(1)
                                .setBiomes("all")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 450, 1f, Breeding.Temperature.COLD), "minecraft:cake");
    }
}
