package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Breeding;
import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.ICreature;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.*;

import java.util.List;
import java.util.Map;

public class PteranodonBuilder extends RiftCreatureBuilder {
    public PteranodonBuilder() {
        this.setName("pteranodon")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.REPTILE)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.PISCIVORE)
                .setCreatureElement(Element.WIND)
                .setTributeItemPartName("crest")
                .setStats(1, 1, 2, 4, 4)
                .setScaleRangeForAge(0.75f, 2.25f)
                .setSpawnEggColors(0x961111, 0x8C5858)
                .setMainHitboxSize(1f, 1f)
                .setHitboxInformation()
                .setDaysUntilAdult(5)
                .setCanBeKnockedBack()
                .setNavigation(new CreatureNavigationBuilder().setCanWalk().setCanFly().setCanSprint())
                .setDomestication(new CreatureDomesticationBuilder()
                        .setControllerRideLocator("controllerPos")
                        .setTamingMethod(RiftCreatureEnums.TamingMethod.TRANQ_THEN_FEED)
                        .setLevelupRate(RiftCreatureEnums.LevelupRate.SLOW)
                        .setInventorySize(9)
                )
                .setFleeBehavior(16f, (creature, threat) -> true)
                .addDefaultFleeWhitelistEntry("human")
                .addDefaultFleeWhitelistEntry("carnivoreCreature")
                .setSetupAnimations(Map.of("fly_setup", ICreature::isFlying))
                //---moves---
                .setMoveSelector(new CreatureMoveSelectorBuilder()
                        .setMoveCategorySelector((creature, target) -> {
                            if (target == null || !target.isEntityAlive()) return new MoveRuleBuilder.MoveCategory[0];
                            return new MoveRuleBuilder.MoveCategory[]{MoveRuleBuilder.MoveCategory.MELEE, MoveRuleBuilder.MoveCategory.RANGED};
                        })
                )
                .setMaximumMoveSlots(1)
                .setSpawnMoves("peck")
                .setLevelupMoves(Map.of(
                        5, List.of("blow"),
                        9, List.of("drill_peck")
                ))
                .setMoveAnimations("peck", "peck")
                .setMoveAnimations("blow", "blow")
                .setMoveAnimations("drill_peck", "peck")
                //---food---
                .addDefaultFoodItemWhitelistEntry("fish")
                .setSpawnRules(
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setOnLand(true)
                                .setMustSeeSky(true)
                                .setWeight(20)
                                .setSpawnAmntRange(3, 5)
                                .setDensityLimit(12)
                                .setBiomes("tag:beach"),
                        new CreatureSpawnRuleBuilder()
                                .setCategory(CreatureSpawnRuleBuilder.SpawnCategory.LAND)
                                .setInAir(true)
                                .setMustSeeSky(true)
                                .setWeight(20)
                                .setSpawnAmntRange(3, 5)
                                .setDensityLimit(12)
                                .setYLevelRange("SEA_LEVEL", "MAX_WORLD_HEIGHT")
                                .setBiomes("tag:ocean", "-tag:cold", "-tag:snowy")
                )
                //---breeding---
                .setBreeding(new Breeding(Breeding.Method.EGG, 450, 0.5f, Breeding.Habitat.COLD_OR_OCEAN, 1200), "minecraft:cake");
    }
}
