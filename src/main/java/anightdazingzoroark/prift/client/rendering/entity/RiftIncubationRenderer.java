package anightdazingzoroark.prift.client.rendering.entity;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.creature.builder.RiftCreatureBuilder;
import anightdazingzoroark.prift.server.entity.RiftIncubation;
import anightdazingzoroark.riftlib.geo.GeoModel;
import anightdazingzoroark.riftlib.model.AnimatedGeoModel;
import anightdazingzoroark.riftlib.renderers.geo.GeoEntityLivingRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class RiftIncubationRenderer extends GeoEntityLivingRenderer<RiftIncubation> {
    public RiftIncubationRenderer(@NotNull RenderManager manager) {
        super(manager, new AnimatedGeoModel<RiftIncubation>() {
            @Override
            @NotNull
            public String getModId() {
                return RiftInitialize.MODID;
            }

            @Override
            @NotNull
            public String getModelIdentifier(@NotNull RiftIncubation entity) {
                return "geometry." + entity.getModelName();
            }

            @Override
            @NotNull
            public String getTextureLocation(@NotNull RiftIncubation entity) {
                return "entities/" + entity.getModelName() + ".png";
            }
        });
        this.shadowSize = 0.5f;
    }

    @Override
    protected boolean canRenderName(@NotNull RiftIncubation entity) {
        return false;
    }

    @Override
    public void render(@NotNull GeoModel model, @NotNull RiftIncubation entity, float partialTicks,
                       float red, float green, float blue, float alpha) {
        RiftCreatureBuilder species = entity.getSpecies();
        if (species == null || entity.getModelName().equals("embryo")) {
            super.render(model, entity, partialTicks, red, green, blue, alpha);
            return;
        }

        int[] colors = species.getSpawnEggColors();
        for (int layer = 0; layer < 2; layer++) {
            if (layer == 1) {
                this.bindTexture(new ResourceLocation(RiftInitialize.MODID, "textures/entities/" + entity.getModelName() + "_overlay.png"));
            }
            int color = colors[layer];
            super.render(model, entity, partialTicks, red * ((color >> 16) & 255) / 255f,
                    green * ((color >> 8) & 255) / 255f, blue * (color & 255) / 255f, alpha);
        }
    }
}
