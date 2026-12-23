package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.PrehistoricRiftAPI;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class DirewolfBuilder extends RiftCreatureBuilder {
    public DirewolfBuilder() {
        this.setName("direwolf")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.MAMMAL)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.ICE)
                .setTributeItemPartName("tail")
                .setStats(4, 3, 3, 8, 2)
                .setScaleRangeForAge(0.3f, 1f)
                .setSpawnEggColors(8421504, 10066329)
                .setMainHitboxSize(1.25f, 1.5f)
                .setMaxFallHeight(4)
                .setDaysUntilAdult(3)
                .setHitboxInformation()
                .setCanBeKnockedBack()
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(9)
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setControllerRideLocator("controllerPos")
                )
                .setIsHerder(4)
                .addBlockBreakLevel("axe", 1)
                .addBlockBreakLevel("shovel", 1)
                .setBlockBreakAnimations("bite")
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                )
                .setMaximumMoveSlots(3)
                .setSpawnMoves("bite", "pack_call", "ice_fang")
                .setLockedMoves("sniff")
                .setLevelupMoves(Map.of(
                        1, List.of("snarl", "icicle_spear"),
                        4, List.of("icy_wind", "blow"),
                        7, List.of("crunch", "glacial_shield"),
                        10, List.of("ally_call", "aeroblast")
                ))
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("pack_call", "howl")
                .setMoveAnimations("ice_fang", "bite")
                .setMoveAnimations("snarl", "snarl")
                .setMoveAnimations("crunch", "bite")
                .setMoveAnimations("blow", "blow")
                .setMoveAnimations("icicle_spear", "blow")
                .setMoveAnimations("icy_wind", "blow")
                .setMoveAnimations("ally_call", "howl")
                .setMoveAnimations("aeroblast", "aeroblast")
                .setMoveAnimations("glacial_shield", "snarl")
                .setMoveAnimations("sniff", "sniff")
                //---targeting---
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("human")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultTargetBlacklistEntry("minecraft:wolf")
                .addDefaultFoodItemWhitelistEntry("meat")
                .setRetaliateWhenAttacked()
                .setFleeBehavior(
                        16f,
                        (creature, threat) -> {
                            return creature.getHealth() <= creature.getMaxHealth() * 0.15f && !creature.isInHerd()
                                    && PrehistoricRiftAPI.entityInTargetGroup(threat, "human");
                        }
                )
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(0, 12000)
                                .setWeight(10)
                                .setSpawnAmntRange(2, 4)
                                .setDensityLimit(16)
                                .setBiomes("tag:snowy"),
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setTimeRange(12000, 24000)
                                .setWeight(24)
                                .setSpawnAmntRange(2, 4)
                                .setDensityLimit(24)
                                .setBiomes("tag:snowy")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.PREGNANCY, 90, 1f, null), "minecraft:cake");
    }
}
