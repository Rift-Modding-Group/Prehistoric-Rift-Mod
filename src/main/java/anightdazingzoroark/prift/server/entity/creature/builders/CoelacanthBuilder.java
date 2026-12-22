package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;

public class CoelacanthBuilder extends RiftCreatureBuilder {
    public CoelacanthBuilder() {
        this.setName("coelacanth")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.FISH)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.INSECTIVORE)
                .setCreatureElement(Element.WATER)
                .setTributeItemPartName("scales")
                .setStats(0.5, 1, 1, 1, 2)
                .setScaleRangeForAge(1f, 1f)
                .setSpawnEggColors(1329530, 1857680)
                .setMainHitboxSize(1f, 1f)
                .setMaxFallHeight(4)
                .setCanBeKnockedBack()
                .setDaysUntilAdult(3)
                .setBreathableBlocks("water")
                .setNavigation(new CreatureNavigationBuilder().setCanSwim().setCanFlopAround().setSwimSpeed(0.25D))
                .setIsHerder()
                .setCanBeKnockedBack()
                .setPanicOnHit()
                //---moves---
                .setSpawnMoves("placeholder")
                .setMoveAnimations("placeholder", "placeholder")
                .setMaximumMoveSlots(1)
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED})
                )
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.WATER)
                                .setInWater(true)
                                .setMustSeeSky(true)
                                .setYLevelRange(0, "SEA_LEVEL")
                                .setWeight(15)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(16)
                                .setBiomes("biome:minecraft:deep_ocean")
                );
    }
}
