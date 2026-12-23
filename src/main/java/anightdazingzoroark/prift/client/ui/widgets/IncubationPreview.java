package anightdazingzoroark.prift.client.ui.widgets;

import anightdazingzoroark.prift.server.entity.RiftIncubation;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import org.jetbrains.annotations.NotNull;

public class IncubationPreview extends Widget<IncubationPreview> {
    private RiftIncubation entity;

    public IncubationPreview(@NotNull RiftIncubation entity) {
        this.entity = entity;
        this.size(72);
    }

    @Override
    public void draw(@NotNull ModularGuiContext context, @NotNull WidgetThemeEntry<?> theme) {
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        boolean shadows = manager.isRenderShadow();
        GlStateManager.pushMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableDepth();
        GlStateManager.enableColorMaterial();
        GlStateManager.translate(36f, 70f, 64f);
        GlStateManager.scale(56f, -56f, -56f);
        GlStateManager.rotate(Minecraft.getSystemTime() % 9000L / 25f, 0f, 1f, 0f);
        RenderHelper.enableStandardItemLighting();
        manager.setRenderShadow(false);
        manager.renderEntity(this.entity, 0D, 0D, 0D, 0f, 0f, false);
        manager.setRenderShadow(shadows);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableColorMaterial();
        GlStateManager.disableDepth();
        GlStateManager.popMatrix();
    }
}
