package anightdazingzoroark.prift.server.entity.model;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.builder.CreaturePhaseBuilder;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.riftlib.model.AnimatedGeoModel;
import org.jetbrains.annotations.NotNull;

public class CreatureModel extends AnimatedGeoModel<RiftCreature> {
    @Override
    @NotNull
    public String getModId() {
        return RiftInitialize.MODID;
    }

    @Override
    @NotNull
    public String getModelIdentifier(@NotNull RiftCreature riftCreature) {
        String identifier = "geometry." + riftCreature.getCreatureType().getName();
        CreaturePhaseBuilder phase = riftCreature.getCreatureType().getPhaseBuilderMaps().get(riftCreature.getPhase());
        if (phase != null && phase.getHasDifferentModel()) identifier += "_" + riftCreature.getPhase();
        return identifier;
    }

    @Override
    @NotNull
    public String getTextureLocation(@NotNull RiftCreature riftCreature) {
        String name = riftCreature.getCreatureType().getName();
        String textureName = name;
        CreaturePhaseBuilder phase = riftCreature.getCreatureType().getPhaseBuilderMaps().get(riftCreature.getPhase());
        if (phase != null && phase.getHasDifferentTexture()) textureName += "_" + riftCreature.getPhase();
        String sleepNote = riftCreature.getIsSleeping() ? "_sleep" : "";
        return "entities/" + name + "/" + textureName + sleepNote + ".png";
    }
}
