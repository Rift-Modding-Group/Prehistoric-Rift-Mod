package anightdazingzoroark.prift.client.rendering;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.riftlib.geo.GeoModel;
import anightdazingzoroark.riftlib.model.provider.GeoModelProvider;
import anightdazingzoroark.riftlib.renderers.geo.IGeoRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public class SniffMarkerRenderer implements IGeoRenderer<SniffMarkerRenderer.Marker> {
    private static final List<Marker> markers = new ArrayList<>();
    private final GeoModelProvider<Marker> modelProvider = new GeoModelProvider<>() {
        @Override
        @NotNull
        public String getModId() {
            return RiftInitialize.MODID;
        }

        @Override
        @NotNull
        public String getModelIdentifier(@NotNull Marker marker) {
            return "geometry.sniff_marker";
        }

        @Override
        @NotNull
        public String getTextureLocation(@NotNull Marker marker) {
            return marker.chest() ? "items/chest_detect_alert.png" : "items/detect_alert.png";
        }
    };

    public static void addMarkers(@NotNull World world, @NotNull List<List<Vec3d>> groups) {
        for (int group = 0; group < groups.size(); group++) {
            for (Vec3d position : groups.get(group)) {
                markers.add(new Marker(world, position, group == 1, world.getTotalWorldTime() + 80L));
            }
        }
    }

    @Override
    @NotNull
    public GeoModelProvider<Marker> getGeoModelProvider() {
        return this.modelProvider;
    }

    @SubscribeEvent
    public void onRenderWorldLast(@NotNull RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null) {
            markers.clear();
            return;
        }
        markers.removeIf(marker -> marker.world() != minecraft.world || minecraft.world.getTotalWorldTime() >= marker.expiresAt());
        if (markers.isEmpty() || minecraft.getRenderViewEntity() == null) return;
        GeoModel model = this.modelProvider.getModel("geometry.sniff_marker");
        if (model == null) return;
        RenderManager manager = minecraft.getRenderManager();
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean depthWrites = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int sourceRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int destinationRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int sourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int destinationAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
        for (Marker marker : markers) {
            minecraft.getTextureManager().bindTexture(new ResourceLocation(RiftInitialize.MODID, "textures/" + this.modelProvider.getTextureLocation(marker)));
            GlStateManager.pushMatrix();
            GlStateManager.translate(
                    marker.position().x - manager.viewerPosX,
                    marker.position().y - manager.viewerPosY,
                    marker.position().z - manager.viewerPosZ
            );
            GlStateManager.rotate(-manager.playerViewY, 0f, 1f, 0f);
            GlStateManager.rotate(manager.playerViewX, 1f, 0f, 0f);
            GlStateManager.scale(0.5D, 0.5D, 0.5D);
            BufferBuilder buffer = Tessellator.getInstance().getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
            model.getTopLevelBones().forEach(bone -> this.renderRecursively(buffer, bone, 1f, 1f, 1f, 1f));
            Tessellator.getInstance().draw();
            GlStateManager.popMatrix();
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        GlStateManager.bindTexture(texture);
        GlStateManager.tryBlendFuncSeparate(sourceRgb, destinationRgb, sourceAlpha, destinationAlpha);
        if (!blending) GlStateManager.disableBlend();
        if (culling) GlStateManager.enableCull();
        if (lighting) GlStateManager.enableLighting();
        GlStateManager.depthMask(depthWrites);
        if (depth) GlStateManager.enableDepth();
    }

    public record Marker(@NotNull World world, @NotNull Vec3d position, boolean chest, long expiresAt) {}
}
