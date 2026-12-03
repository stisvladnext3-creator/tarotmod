package com.arcanatarot.client;
import com.arcanatarot.ArcanaTarot;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
@EventBusSubscriber(modid=ArcanaTarot.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class TarotClient {
    @SubscribeEvent public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event){
        event.enqueueWork(()->net.minecraft.client.renderer.item.ItemProperties.register(ArcanaTarot.INCENSE.get(),ArcanaTarot.id("lit"),(stack,level,entity,seed)->com.arcanatarot.IncenseItem.lit(stack)?1:0));
    }
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event){event.register(VoodooClient.CAST);event.register(VoodooClient.BELT);}
    @SubscribeEvent public static void layers(EntityRenderersEvent.AddLayers event){
        for(var skin:event.getSkins()){PlayerRenderer renderer=event.getSkin(skin);if(renderer!=null)renderer.addLayer(new VoodooBeltLayer(renderer));}
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(ArcanaTarot.THROWN_CARD.get(),ThrownCardRenderer::new);
        event.registerBlockEntityRenderer(com.arcanatarot.RitualContent.SITE_ENTITY.get(),RitualSiteRenderer::new);
    }
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){
        event.register(ArcanaTarot.VOODOO_MENU.get(),VoodooScreen::new);
        event.register(ArcanaTarot.DECK_MENU.get(),DeckScreen::new);
        event.register(ArcanaTarot.TABLE_MENU.get(),TarotTableScreen::new);
        event.register(com.arcanatarot.RitualContent.CHANT_MENU.get(),ChantTableScreen::new);
    }
}
