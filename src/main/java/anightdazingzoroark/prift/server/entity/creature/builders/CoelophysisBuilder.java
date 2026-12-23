package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;
import anightdazingzoroark.prift.api.creature.config.RiftCreatureFood;

import java.util.List;
import java.util.Map;

public class CoelophysisBuilder extends RiftCreatureBuilder {
    public CoelophysisBuilder() {
        this.setName("coelophysis")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.INSECTIVORE)
                .setCreatureElement(Element.NEUTRAL)
                .setTributeItemPartName("head")
                .setStats(0.5, 1.5, 1, 2, 2)
                .setScaleRangeForAge(0.2f, 0.4f)
                .setSpawnEggColors(0x696e2d, 0x909549)
                .setMainHitboxSize(1f, 1.25f)
                .setDaysUntilAdult(1)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanLeap(3, 0, 8))
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.FAST)
                        .setInventorySize(9)
                )
                .setCanBeKnockedBack()
                //---moves---
                .setLeapDealsContactDamage(10)
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveRuleBuilder.MoveCategory[0];
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                        .setCanLeapToAttack(2D, 8D)
                )
                .setMaximumMoveSlots(1)
                .setSpawnMoves("bite")
                .setLevelupMoves(Map.of(
                        5, List.of("poison_jab")
                ))
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("poison_jab", "bite")
                //---food---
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
                                .setWeight(7)
                                .setSpawnAmntRange(2, 4)
                                .setDensityLimit(12)
                                .setBiomes("tag:plains")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 180, 0.5f, Breeding.Habitat.WARM_OR_MILD, 1200), "minecraft:cake");
    }
}
