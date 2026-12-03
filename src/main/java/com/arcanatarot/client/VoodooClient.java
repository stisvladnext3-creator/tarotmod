package com.arcanatarot.client;
import com.arcanatarot.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class VoodooClient {
    public static final KeyMapping CAST=new KeyMapping("key.arcanatarot.voodoo_cast",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G,"key.categories.arcanatarot");
    public static final KeyMapping BELT=new KeyMapping("key.arcanatarot.voodoo_belt",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_B,"key.categories.arcanatarot");
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();if(mc.player==null||mc.screen!=null)return;
        while(CAST.consumeClick())PacketDistributor.sendToServer(new VoodooNetwork.Action(1));
        while(BELT.consumeClick())PacketDistributor.sendToServer(new VoodooNetwork.Action(0));
    }
    @SubscribeEvent public static void inventory(ScreenEvent.Init.Post event){
        if(event.getScreen() instanceof InventoryScreen screen){
            event.addListener(Button.builder(Component.literal("V"),b->PacketDistributor.sendToServer(new VoodooNetwork.Action(0)))
                .bounds(screen.getGuiLeft()+151,screen.getGuiTop()+58,20,20).tooltip(Tooltip.create(Component.translatable("gui.arcanatarot.voodoo_button"))).build());
        }
    }
    @SubscribeEvent public static void inventoryIcon(ScreenEvent.Render.Post event){
        if(event.getScreen() instanceof InventoryScreen screen&&Minecraft.getInstance().player!=null){
            event.getGuiGraphics().drawCenteredString(Minecraft.getInstance().font,Component.translatable("gui.arcanatarot.voodoo_short"),screen.getGuiLeft()+161,screen.getGuiTop()+48,0xff404040);
            var s=Minecraft.getInstance().player.getData(ArcanaTarot.VOODOO_SLOT);
            if(!s.isEmpty())event.getGuiGraphics().renderItem(s,screen.getGuiLeft()+153,screen.getGuiTop()+60);
        }
    }
}
