package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class DilophosaurusBuilder extends RiftCreatureBuilder {
    public DilophosaurusBuilder() {
        this.setName("dilophosaurus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.POISON)
                .setTributeItemPartName("frill")
                .setStats(2, 1.5, 6, 4, 1)
                .setScaleRangeForAge(0.3f, 1f)
                .setSpawnEggColors(16239896, 1141548)
                .setMainHitboxSize(1f, 1.75f)
                .setMaxFallHeight(4)
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint())
                .setHitboxInformation()
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(18)
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.FAST)
                        .setTameFactor(0.75f)
                )
                .addBlockBreakLevel("shovel", 0)
                .setBlockBreakAnimations("scratch_1", "scratch_2")
                .setSetupAnimations(Map.of(
                        "frill_setup", creature -> {
                            String currentMove = creature.getCurrentMove();
                            return switch (currentMove) {
                                case "sticky_goo", "venom_bomb", "bullet_seed", "sludge_wave" -> false;
                                default -> true;
                            };
                        },
                        "sac_setup", creature -> true
                ))
                //---moves---
                .setMoveAnimations("scratch", "scratch_1", "scratch_2")
                .setMoveFadeOutSeconds(0D, "sticky_goo", "venom_bomb")
                .setMoveAnimations("sticky_goo", "spit")
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("venom_fang", "bite")
                .setMoveAnimations("bullet_seed", "spray")
                .setMoveAnimations("sludge_wave", "spray")
                .setMoveAnimations("poison_trap", "place_trap")
                .setMoveAnimations("venom_bomb", "spit")
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveRuleBuilder.MoveCategory[0];
                            double distance = creature.horizontalDistanceFromEntity(target);
                            if (distance >= 8D) return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.RANGED};
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE};
                        })
                )
                .setMaximumMoveSlots(2)
                .setSpawnMoves("scratch", "sticky_goo")
                .setLevelupMoves(Map.of(
                        1, List.of("bite", "venom_fang"),
                        4, List.of("bullet_seed"),
                        7, List.of("poison_trap"),
                        10, List.of("venom_bomb", "sludge_wave")
                ))
                //---targeting---
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("human")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultFoodItemWhitelistEntry("meat")
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setWeight(10)
                                .setSpawnAmntRange(1, 1)
                                .setDensityLimit(16)
                                .setBiomes("tag:forest", "tag:jungle", "-tag:cold")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 180, 0.5f, Breeding.Temperature.COLD), "minecraft:cake");
    }
}
