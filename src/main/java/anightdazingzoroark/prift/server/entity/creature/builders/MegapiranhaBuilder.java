package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureSpawnRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureMoveSelectorBuilder;
import anightdazingzoroark.prift.api.creature.builder.MoveRuleBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;

public class MegapiranhaBuilder extends RiftCreatureBuilder {
    public MegapiranhaBuilder() {
        this.setName("megapiranha")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.FISH)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.WATER)
                .setTributeItemPartName("scales")
                .setStats(0.5, 1, 1, 10, 2)
                .setScaleRangeForAge(1f, 1f)
                .setSpawnEggColors(8421504, 10226700)
                .setMainHitboxSize(1f, 1f)
                .setMaxFallHeight(4)
                .setCanBeKnockedBack()
                .setDaysUntilAdult(3)
                .setBreathableBlocks("water")
                .setNavigation(new CreatureNavigationBuilder().setCanSwim().setCanFlopAround().setSwimSpeed(0.5D))
                .setIsHerder(8)
                .setCanBeKnockedBack()
                //---moves---
                .setSpawnMoves("bite")
                .setMoveAnimations("bite", "bite")
                .setMaximumMoveSlots(1)
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE})
                )
                //---targeting---
                .addDefaultTargetWhitelistEntry("animal")
                .addDefaultTargetWhitelistEntry("human")
                .addDefaultTargetWhitelistEntry("fish")
                .addDefaultTargetWhitelistEntry("herbivoreCreature")
                .addDefaultTargetWhitelistEntry("prift:coelacanth")
                .addDefaultTargetBlacklistEntry("prift:megapiranha")
                .addDefaultFleeWhitelistEntry("prift:sarcosuchus")
                .setRetaliateWhenAttacked()
                .setRememberPlayerAttacker()
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.WATER)
                                .setInWater(true)
                                .setMustSeeSky(true)
                                .setYLevelRange("SEA_LEVEL - 8", "SEA_LEVEL")
                                .setWeight(25)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(16)
                                .setBiomes("all", "-tag:ocean", "-tag:beach"),
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.CAVE)
                                .setInWater(true)
                                .setYLevelRange(0, "SEA_LEVEL - 8")
                                .setWeight(10)
                                .setSpawnAmntRange(4, 6)
                                .setDensityLimit(16)
                                .setBiomes("all", "-tag:ocean", "-tag:beach")
                );
    }
}
