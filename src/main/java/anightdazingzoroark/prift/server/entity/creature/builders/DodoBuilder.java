package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder.MoveCategory;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;

import java.util.List;
import java.util.Map;

public class DodoBuilder extends RiftCreatureBuilder {
    public DodoBuilder() {
        this.setName("dodo")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.BIRD)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.HERBIVORE)
                .setCreatureElement(Element.NEUTRAL)
                .setTributeItemPartName("beak")
                .setStats(0.5D, 1, 1, 1, 2)
                .setScaleRangeForAge(0.5f, 0.75f)
                .setSpawnEggColors(0x777575, 0x5E5C5C)
                .setMainHitboxSize(0.75f, 0.75f)
                .setDaysUntilAdult(3)
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setInventorySize(9)
                )
                .setFallSlowly()
                .setCanBeKnockedBack()
                .setIsHerder(8)
                .setPanicOnHit()
                .setBlockBreakAnimations("peck")
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveCategory[0];
                            return new MoveCategory[]{MoveCategory.MELEE, MoveCategory.RANGED};
                        })
                )
                .setMaximumMoveSlots(1)
                .setSpawnMoves("peck")
                .setLevelupMoves(Map.of(
                        4, List.of("bullet_seed"),
                        8, List.of("drill_peck")
                ))
                .setMoveAnimations("peck", "peck")
                .setMoveAnimations("bullet_seed", "bullet_seed")
                .setMoveAnimations("drill_peck", "peck")
                //---food---
                .addDefaultFoodItemWhitelistEntry("seed")
                .addDefaultFoodItemWhitelistEntry("fruit");
    }
}
