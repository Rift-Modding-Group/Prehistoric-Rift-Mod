package anightdazingzoroark.prift.client.rendering.entity;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.server.entity.RiftSwirler;
import anightdazingzoroark.riftlib.model.AnimatedGeoModel;
import anightdazingzoroark.riftlib.renderers.geo.GeoEntityNonLivingRenderer;
import anightdazingzoroark.riftlib.renderers.geo.GeoEntityRenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

@SideOnly(Side.CLIENT)
public class RiftSwirlerRenderer extends GeoEntityNonLivingRenderer<RiftSwirler> {
    public RiftSwirlerRenderer(@NotNull RenderManager renderManager) {
        super(renderManager, new AnimatedGeoModel<RiftSwirler>() {
            @Override
            @NotNull
            public String getModId() {
                return RiftInitialize.MODID;
            }

            @Override
            @NotNull
            public String getModelIdentifier(@NotNull RiftSwirler entity) {
                return "geometry.swirler";
            }

            @Override
            @NotNull
            public String getTextureLocation(@NotNull RiftSwirler entity) {
                return "icons/empty_icon.png";
            }
        });
    }

    @Override
    public void repositionAnimatedLocators(@NotNull RiftSwirler entity) {
        if (entity.getSwirlerBuilder().getSpeed() <= 1E-8D) {
            GeoEntityRenderHelper.repositionAnimatedLocators(entity, 1f);
        }
        else super.repositionAnimatedLocators(entity);
    }
}
