package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;

import java.util.Map;
import java.util.List;

public class SarcosuchusBuilder extends RiftCreatureBuilder {
    public SarcosuchusBuilder() {
        this.setName("sarcosuchus")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.REPTILE)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.WATER)
                .setTributeItemPartName("snout")
                .setStats(5, 4, 2, 7, 3)
                .setScaleRangeForAge(0.3f, 1.5f)
                .setSpawnEggColors(2302246, 2627379)
                .setMainHitboxSize(1f, 1f)
                .setHitboxInformation(Map.of(
                        "body", creature -> 0.5D,
                        "tail", creature -> 0.5D
                ))
                .setMaxFallHeight(4)
                .setDaysUntilAdult(3)
                .setBreathableBlocks("water", "air")
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanSprint().setCanSwim().setSwimSpeed(5D))
                .setDomestication(new CreatureDomesticationBuilder()
                        .setInventorySize(9)
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.NORMAL)
                        .setTameFactor(0.75f)
                )
                .addBlockBreakLevel("shovel", 1)
                .addBlockBreakLevel("axe", 1)
                .setBlockBreakAnimations("bite")
                //---moves---
                .setSpawnMoves("bite", "aqua_jet", "death_roll")
                .setLevelupMoves(Map.of(
                        1, List.of("aqua_spit", "snarl", "tail_whip"),
                        4, List.of("ice_fang", "thunder_fang", "aqua_tail"),
                        7, List.of("aqua_ring", "scale_shed", "backstab"),
                        9, List.of("crunch", "whirlpool", "superpower")
                ))
                .setMoveAnimations("bite", "bite")
                .setMoveAnimations("aqua_jet", "aqua_jet")
                .setMoveAnimations("death_roll", "death_roll")
                .setMoveAnimations("aqua_spit", "spit")
                .setMoveAnimations("tail_whip", "tail_whip")
                .setMoveAnimations("snarl", "snarl")
                .setMoveAnimations("ice_fang", "bite")
                .setMoveAnimations("thunder_fang", "bite")
                .setMoveAnimations("aqua_tail", "tail_whip")
                .setMoveAnimations("backstab", "bite")
                .setMoveAnimations("scale_shed", "scale_shed")
                .setMoveAnimations("aqua_ring", "aqua_ring")
                .setMoveAnimations("crunch", "bite")
                .setMoveAnimations("whirlpool", "aqua_ring")
                .setMoveAnimations("superpower", "tail_whip")
                .setMaximumMoveSlots(3)
                .setMoveCategorySelector((creature, target) -> new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED})
                //---targeting---
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("human")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultTargetWhitelistEntry("prift:megapiranha")
                .addDefaultFoodItemWhitelistEntry("meat")
                .addDefaultFoodItemWhitelistEntry("fish")
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker();
    }
}
