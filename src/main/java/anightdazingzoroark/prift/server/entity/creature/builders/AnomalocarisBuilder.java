package anightdazingzoroark.prift.server.entity.creature.builders;

import anightdazingzoroark.prift.api.creature.Element;
import anightdazingzoroark.prift.api.creature.RiftCreatureEnums;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;

public class AnomalocarisBuilder extends RiftCreatureBuilder {
    public AnomalocarisBuilder() {
        this.setName("anomalocaris")
                .setCreatureCategory(RiftCreatureEnums.CreatureCategory.INVERTEBRATE)
                .setCreatureDiet(RiftCreatureEnums.CreatureDiet.PISCIVORE)
                .setCreatureElement(Element.WATER, Element.DARK)
                .setTributeItemPartName("appendage")
                .setStats(2, 7, 6, 5, 1)
                .setScaleRangeForAge(0.3f, 1.5f)
                .setSpawnEggColors(2302246, 2627379)
                .setMainHitboxSize(1f, 1f);
    }
}
