package anightdazingzoroark.prift.client.rendering.item;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.riftlib.core.manager.AnimationDataItemStack;
import anightdazingzoroark.riftlib.item.AnimatedItemStackHolder;
import anightdazingzoroark.riftlib.model.AnimatedGeoModel;
import anightdazingzoroark.riftlib.renderers.geo.GeoItemRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

@SideOnly(Side.CLIENT)
public class RiftCannonItemRenderer extends GeoItemRenderer<AnimatedItemStackHolder> {
    public RiftCannonItemRenderer() {
        super(
                new AnimatedGeoModel<AnimatedItemStackHolder>() {
                    @Override
                    @NotNull
                    public String getModId() {
                        return RiftInitialize.MODID;
                    }

                    @Override
                    @NotNull
                    public String getModelIdentifier(AnimatedItemStackHolder holder) {
                        return "geometry.cannon";
                    }

                    @Override
                    @NotNull
                    public String getTextureLocation(AnimatedItemStackHolder holder) {
                        return "entities/cannon.png";
                    }
                },
                stack -> new AnimatedItemStackHolder(stack) {
                    @Override
                    public void initializeAnimationData(@NotNull AnimationDataItemStack animationData) {
                    }
                }
        );
    }
}
