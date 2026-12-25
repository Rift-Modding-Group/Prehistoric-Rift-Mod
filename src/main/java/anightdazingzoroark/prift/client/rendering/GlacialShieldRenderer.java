package anightdazingzoroark.prift.client.rendering;

import anightdazingzoroark.prift.RiftInitialize;
import anightdazingzoroark.prift.api.util.MathUtil;
import anightdazingzoroark.prift.server.properties.OtherEntityProperties;
import anightdazingzoroark.riftlib.geo.GeoModel;
import anightdazingzoroark.riftlib.model.provider.GeoModelProvider;
import anightdazingzoroark.riftlib.renderers.geo.IGeoRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

@SideOnly(Side.CLIENT)
public class GlacialShieldRenderer implements IGeoRenderer<EntityLivingBase> {
    private final GeoModelProvider<EntityLivingBase> modelProvider = new GeoModelProvider<>() {
        @Override
        @NotNull
        public String getModId() {
            return RiftInitialize.MODID;
        }

        @Override
        @NotNull
        public String getModelIdentifier(@NotNull EntityLivingBase entity) {
            return "geometry.glacial_shield";
        }

        @Override
        @NotNull
        public String getTextureLocation(@NotNull EntityLivingBase entity) {
            return "minecraft:textures/blocks/ice.png";
        }
    };

    @Override
    @NotNull
    public GeoModelProvider<EntityLivingBase> getGeoModelProvider() {
        return this.modelProvider;
    }

    @SubscribeEvent
    public void onRenderWorldLast(@NotNull RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null || minecraft.getRenderViewEntity() == null) return;

        GeoModel model = this.modelProvider.getModel("geometry.glacial_shield");
        GeoModel ice = this.modelProvider.getModel("geometry.frozen");
        RenderManager renderManager = minecraft.getRenderManager();
        float partialTicks = event.getPartialTicks();
        for (Entity entity : minecraft.world.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase living)) continue;
            OtherEntityProperties properties = OtherEntityProperties.get(living);
            if (properties == null || !living.isEntityAlive()) continue;
            int shatterTicks = properties.get("GlacialShieldShatterTicks");
            boolean shield = model != null && (properties.hasGlacialShield() || shatterTicks > 0);
            boolean frozen = ice != null && properties.isFrozen();
            if (!shield && !frozen) continue;

            double x = MathUtil.slopeResult(partialTicks, true, 0D, 1D, living.lastTickPosX, living.posX) - living.posX;
            double y = MathUtil.slopeResult(partialTicks, true, 0D, 1D, living.lastTickPosY, living.posY) - living.posY;
            double z = MathUtil.slopeResult(partialTicks, true, 0D, 1D, living.lastTickPosZ, living.posZ) - living.posZ;
            boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
            boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            if (frozen) {
                AxisAlignedBB shell = living.getEntityBoundingBox();
                boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
                int sourceRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
                int destinationRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
                int sourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
                int destinationAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                minecraft.getTextureManager().bindTexture(new ResourceLocation(RiftInitialize.MODID, "textures/entities/frozen.png"));
                GlStateManager.pushMatrix();
                Vec3d center = shell.getCenter();
                GlStateManager.translate(
                        center.x + x - renderManager.viewerPosX,
                        center.y + y - renderManager.viewerPosY,
                        center.z + z - renderManager.viewerPosZ
                );
                GlStateManager.scale(shell.maxX - shell.minX + 0.24D, shell.maxY - shell.minY + 0.15D, shell.maxZ - shell.minZ + 0.24D);
                this.renderModel(ice, 1f, 1f, 1f, 1f);
                GlStateManager.popMatrix();
                GlStateManager.tryBlendFuncSeparate(sourceRgb, destinationRgb, sourceAlpha, destinationAlpha);
                if (!blending) GlStateManager.disableBlend();
            }
            if (shield) {
                AxisAlignedBB bounds = living.getEntityBoundingBox().offset(x, y, z);
                int shieldDuration = properties.get("GlacialShieldDuration");
                int hitFlashTicks = properties.get("GlacialShieldHitFlashTicks");
                double age = living.ticksExisted + partialTicks;
                double width = living.width;
                double height = living.height;
                double shatterProgress = 0D;
                float opacity = (float) MathUtil.slopeResult(shieldDuration - partialTicks, true, 0D, 20D, 0D, 0.7D);
                if (shatterTicks > 0) {
                    shatterProgress = MathUtil.slopeResult(shatterTicks - partialTicks, true, 0D, 10D, 1D, 0D);
                    opacity = (float) MathUtil.slopeResult(shatterProgress, true, 0D, 1D, 0.7D, 0D);
                }
                float red = (float) MathUtil.slopeResult(hitFlashTicks - partialTicks, true, 0D, 6D, 0.65D, 0.95D);
                float green = (float) MathUtil.slopeResult(hitFlashTicks - partialTicks, true, 0D, 6D, 0.85D, 1D);
                float flashOpacity = (float) MathUtil.slopeResult(hitFlashTicks - partialTicks, true, 0D, 6D, 1D, 1.35D);

                GlStateManager.pushMatrix();
                GlStateManager.translate(
                        bounds.getCenter().x - renderManager.viewerPosX,
                        bounds.minY + height * 0.6D - renderManager.viewerPosY,
                        bounds.getCenter().z - renderManager.viewerPosZ
                );
                minecraft.getTextureManager().bindTexture(new ResourceLocation("textures/blocks/ice.png"));
                for (int plate = 0; plate < 5; plate++) {
                    double angle = age + plate * 72D;
                    double radians = Math.toRadians(angle);
                    double radius = width * (0.8D + shatterProgress) + 0.08D;
                    double bob = Math.sin(age * 0.08D + plate * Math.TAU / 5D) * height * 0.025D;
                    double fragmentScale = MathUtil.slopeResult(shatterProgress, true, 0D, 1D, 1D, 0.25D);
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(
                            Math.cos(radians) * radius,
                            bob - height * shatterProgress * shatterProgress * 0.4D,
                            Math.sin(radians) * radius
                    );
                    GlStateManager.rotate((float) (90D - angle), 0f, 1f, 0f);
                    GlStateManager.rotate((float) (shatterProgress * 135D), 1f, 0f, 1f);
                    GlStateManager.scale(width * 0.65D * fragmentScale, height * 0.45D * fragmentScale, width * 0.65D * fragmentScale);
                    this.renderModel(model, red, green, 1f, Math.clamp(opacity * flashOpacity, 0f, 1f));
                    GlStateManager.popMatrix();
                }
                GlStateManager.popMatrix();
            }
            if (culling) GlStateManager.enableCull();
            if (lighting) GlStateManager.enableLighting();
            GlStateManager.bindTexture(texture);
        }
    }
}
