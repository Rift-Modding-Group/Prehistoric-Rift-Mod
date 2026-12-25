package anightdazingzoroark.prift.client;

import anightdazingzoroark.prift.client.rendering.ItemRenderer;
import anightdazingzoroark.prift.client.rendering.CreatureMoveGraphicRenderer;
import anightdazingzoroark.prift.client.rendering.GlacialShieldRenderer;
import anightdazingzoroark.prift.client.rendering.SniffMarkerRenderer;
import anightdazingzoroark.prift.client.rendering.block.SmokenutBushBlockRenderer;
import anightdazingzoroark.prift.client.rendering.block.CreatureBoxRangeRenderer;
import anightdazingzoroark.prift.client.rendering.entity.RiftCreatureRenderer;
import anightdazingzoroark.prift.client.rendering.entity.RiftIncubationRenderer;
import anightdazingzoroark.prift.server.entity.RiftIncubation;
import anightdazingzoroark.prift.client.rendering.entity.RiftProjectileRenderer;
import anightdazingzoroark.prift.client.rendering.entity.RiftSwirlerRenderer;
import anightdazingzoroark.prift.client.rendering.entity.RiftVineCageRenderer;
import anightdazingzoroark.prift.client.rendering.entity.RiftCannonRenderer;
import anightdazingzoroark.prift.server.entity.largeWeapon.RiftCannon;
import anightdazingzoroark.prift.server.ServerProxy;
import anightdazingzoroark.prift.server.block.RiftBlocks;
import anightdazingzoroark.prift.server.entity.creature.RiftCreature;
import anightdazingzoroark.prift.server.entity.projectile.RiftProjectile;
import anightdazingzoroark.prift.server.entity.RiftSwirler;
import anightdazingzoroark.prift.server.entity.RiftVineCage;
import anightdazingzoroark.riftlib.renderers.geo.GeoBlockRenderer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber
public class ClientProxy extends ServerProxy {
    @SideOnly(Side.CLIENT)
    @Override
    public void preInit(FMLPreInitializationEvent e) {
        super.preInit(e);

        //register entity renderers
        RenderingRegistry.registerEntityRenderingHandler(RiftCreature.class, RiftCreatureRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(RiftIncubation.class, RiftIncubationRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(RiftProjectile.class, RiftProjectileRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(RiftSwirler.class, RiftSwirlerRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(RiftVineCage.class, RiftVineCageRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(RiftCannon.class, RiftCannonRenderer::new);

        //register block renderers
        GeoBlockRenderer.registerBlockRenderer(RiftBlocks.SMOKENUT_BUSH, new SmokenutBushBlockRenderer());

        //register events
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new CreatureBoxRangeRenderer());
        MinecraftForge.EVENT_BUS.register(new CreatureMoveGraphicRenderer());
        MinecraftForge.EVENT_BUS.register(new GlacialShieldRenderer());
        MinecraftForge.EVENT_BUS.register(new SniffMarkerRenderer());
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void init(FMLInitializationEvent e) {
        super.init(e);

        ClientRegistry.registerKeyBinding(RiftControls.SWITCH_PARTY_MEMBER_UP);
        ClientRegistry.registerKeyBinding(RiftControls.SWITCH_PARTY_MEMBER_DOWN);
        ClientRegistry.registerKeyBinding(RiftControls.DEPLOY_PARTY_MEMBER);
        ClientRegistry.registerKeyBinding(RiftControls.TELEPORT_PARTY_MEMBER);
        ClientRegistry.registerKeyBinding(RiftControls.OPEN_PARTY_MENU);
        ClientRegistry.registerKeyBinding(RiftControls.TOGGLE_RIDING_MOVE_HOTBAR);
        ClientRegistry.registerKeyBinding(RiftControls.TOGGLE_RIDING_BLOCK_BREAK);
        ClientRegistry.registerKeyBinding(RiftControls.RIDDEN_DESCEND);

        //register item renderers
        ItemRenderer.registerItemRenderer();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void postInit(FMLPostInitializationEvent e) {
        super.postInit(e);
    }
}
