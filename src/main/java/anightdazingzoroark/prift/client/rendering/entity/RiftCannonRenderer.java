package anightdazingzoroark.prift.client.rendering.entity;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.entity.largeWeapon.RiftCannon;
import anightdazingzoroark.prift.server.item.CommandConsoleItem;
import anightdazingzoroark.riftlib.core.manager.AnimationDataEntityNonLiving;
import anightdazingzoroark.riftlib.geo.GeoModel;
import anightdazingzoroark.riftlib.model.AnimatedGeoModel;
import anightdazingzoroark.riftlib.renderers.geo.GeoEntityNonLivingRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

@SideOnly(Side.CLIENT)
public class RiftCannonRenderer extends GeoEntityNonLivingRenderer<RiftCannon> {
    public RiftCannonRenderer(@NotNull RenderManager renderManager) {
        super(renderManager, new AnimatedGeoModel<RiftCannon>() {
            @Override
            @NotNull
            public String getModId() {
                return RiftInitialize.MODID;
            }

            @Override
            @NotNull
            public String getModelIdentifier(RiftCannon cannon) {
                return "geometry.cannon";
            }

            @Override
            @NotNull
            public String getTextureLocation(RiftCannon cannon) {
                return "entities/cannon.png";
            }
        });
    }

    @Override
    public void doRender(@NotNull RiftCannon cannon, double x, double y, double z, float entityYaw, float partialTicks) {
        boolean outlines = this.renderOutlines;
        if (outlines) {
            int color = this.getTeamColor(cannon);
            if (CommandConsoleItem.isHighlighted(cannon)) color = 0xFFFF00;
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(color);
        }
        super.doRender(cannon, x, y, z, entityYaw, partialTicks);
        if (outlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }

    @Override
    protected void applyRotations(@NotNull RiftCannon cannon, float partialTicks, float yaw) {
        GlStateManager.rotate(180f, 0f, 1f, 0f);
    }

    @Override
    public void render(GeoModel model, @NotNull RiftCannon cannon, float partialTicks, float red, float green, float blue, float alpha) {
        AnimationDataEntityNonLiving animationData = cannon.getAnimationData();
        animationData.setVariable("variable.cannon_yaw", animationData.getModelYaw(partialTicks));
        animationData.setVariable("variable.cannon_pitch", Math.clamp(
                MathUtil.slopeResult(partialTicks, true, 0D, 1D, cannon.prevRotationPitch, cannon.rotationPitch),
                RiftCannon.MIN_X_ROTATION, RiftCannon.MAX_X_ROTATION)
        );
        model.getAllBones().get("signalReceiver").setHidden(!cannon.hasSignalReceiver());
        super.render(model, cannon, partialTicks, red, green, blue, alpha);
    }
}
