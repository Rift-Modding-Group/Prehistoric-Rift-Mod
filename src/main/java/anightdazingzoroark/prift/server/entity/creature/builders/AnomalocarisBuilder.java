package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class AnomalocarisBuilder extends RiftCreatureBuilder {
    public AnomalocarisBuilder() {
        this.setName("anomalocaris")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.INVERTEBRATE)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.PISCIVORE)
                .setCreatureElement(Element.WATER, Element.DARK)
                .setTributeItemPartName("appendage")
                .setStats(2, 7, 6, 5, 1)
                .setScaleRangeForAge(1f, 2f)
                .setSpawnEggColors(10892050, 12270358)
                .setMainHitboxSize(2f, 0.75f)
                .setMaxFallHeight(4)
                .setDaysUntilAdult(3)
                .setBreathableBlocks("water")
                .setNavigation(new CreatureNavigationBuilder().setCanSprint().setCanSwim().setSwimSpeed(5D))
                .setHitboxInformation()
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(9)
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setTameFactor(0.75f)
                )
                .addBlockBreakLevel("pickaxe", 0)
                .addBlockBreakLevel("shovel", 0)
                .setBlockBreakAnimations("scratch")
                //---moves---
                .setSpawnMoves("scratch", "leech_life", "hydro_pump")
                .setLockedMoves("cloak")
                .setLevelupMoves(Map.of(
                        1, List.of("poison_jab", "snarl", "night_slash"),
                        4, List.of("ice_fang", "aqua_tail"),
                        7, List.of("aqua_ring", "backstab"),
                        9, List.of("umbral_ray", "whirlpool", "night_daze")
                ))
                .setMoveAnimations("scratch", "scratch")
                .setMoveAnimations("night_slash", "scratch")
                .setMoveAnimations("poison_jab", "scratch")
                .setMoveAnimations("leech_life", "leech_life")
                .setMoveAnimations("hydro_pump", "hydro_pump")
                .setMoveAnimations("cloak", "cloak")
                .setMoveAnimations("snarl", "snarl")
                .setMoveAnimations("ice_fang", "scratch")
                .setMoveAnimations("aqua_tail", "aqua_tail")
                .setMoveAnimations("aqua_ring", "cloak")
                .setMoveAnimations("backstab", "scratch")
                .setMoveAnimations("umbral_ray", "hydro_pump")
                .setMoveAnimations("whirlpool", "whirlpool")
                .setMoveAnimations("night_daze", "night_daze")
                .setMaximumMoveSlots(3)
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (creature.isCloaked()) return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE};
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                        .setCanSprintToAttack(8D, 16D)
                )
                //---food---
                .addDefaultFoodItemWhitelistEntry("meat")
                .addDefaultFoodItemWhitelistEntry("fish")
                //---targeting---
                .setAdditionalTargetPredicate((creature, target) -> creature.isTamed() || target.isInWater())
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("human")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultTargetWhitelistEntry("prift:megapiranha")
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
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.WATER)
                                .setInWater(true)
                                .setMustSeeSky(true)
                                .setYLevelRange(0, "SEA_LEVEL")
                                .setWeight(5)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(4)
                                .setBiomes("biome:minecraft:deep_ocean")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.SAC, 300, 1f, null), "minecraft:cake");
    }
}
