package com.arcanatarot.client;
import com.arcanatarot.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class VoodooScreen extends AbstractContainerScreen<VoodooMenu> {
    public VoodooScreen(VoodooMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=176;imageHeight=165;inventoryLabelY=70;titleLabelY=7;}
    private Button stow,wear;
    @Override protected void init(){
        super.init();
        stow=addRenderableWidget(Button.builder(Component.translatable("gui.arcanatarot.voodoo_stow"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,20)).bounds(leftPos+7,topPos+34,62,18).build());
        wear=addRenderableWidget(Button.builder(Component.translatable("gui.arcanatarot.voodoo_wear"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,21)).bounds(leftPos+106,topPos+34,62,18).build());
    }
    @Override protected void containerTick(){super.containerTick();boolean occupied=menu.getSlot(0).hasItem();stow.active=occupied;wear.active=!occupied;}
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        int x=leftPos,y=topPos;
        g.fill(x,y,x+176,y+165,0xff17101e);g.fill(x+2,y+2,x+174,y+163,0xff392b38);
        g.fill(x+5,y+5,x+171,y+24,0xff211725);
        g.fill(x+77,y+32,x+99,y+54,0xffbd9656);g.fill(x+79,y+34,x+97,y+52,0xff17101e);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)slot(g,x+7+col*18,y+80+row*18);
        for(int col=0;col<9;col++)slot(g,x+7+col*18,y+138);
    }
    private void slot(GuiGraphics g,int x,int y){g.fill(x,y,x+18,y+18,0xff1b1520);g.fill(x+1,y+1,x+17,y+17,0xff655060);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawString(font,title,8,8,0xffead7ad,false);
        ItemStack s=menu.getSlot(0).getItem();Component text=s.isEmpty()?Component.translatable("gui.arcanatarot.voodoo_empty"):s.getHoverName();
        String label=font.plainSubstrByWidth(text.getString(),160);g.drawCenteredString(font,label,88,59,0xffead7ad);
        g.drawString(font,playerInventoryTitle,8,70,0xffdbc9de,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);renderTooltip(g,mx,my);}
}
