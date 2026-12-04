package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.CreatureDomesticationBuilder;
import anightdazingzoroark.prift.api.creature.builder.CreatureNavigationBuilder;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;

public class SaurophaganaxBuilder extends RiftCreatureBuilder {
    public SaurophaganaxBuilder() {
        this.setName("saurophaganax")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.DINOSAUR)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.CARNIVORE)
                .setCreatureElement(Element.LIGHT)
                .setTributeItemPartName("appendage")
                .setStats(5, 8, 6, 7, 1)
                .setScaleRangeForAge(1f, 2f)
                .setSpawnEggColors(10892050, 12270358)
                .setMainHitboxSize(2f, 0.75f)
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
                .addBlockBreakLevel("shovel", 1)
                .addBlockBreakLevel("pickaxe", 1)
                .setBlockBreakAnimations("scratch");
    }
}
