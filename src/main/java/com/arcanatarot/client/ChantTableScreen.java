package com.arcanatarot.client;
import com.arcanatarot.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
public final class ChantTableScreen extends AbstractContainerScreen<ChantTableMenu> {
    private Button earth,salt,start;
    public ChantTableScreen(ChantTableMenu m,Inventory inv,Component name){super(m,inv,name);imageWidth=214;imageHeight=212;inventoryLabelX=26;inventoryLabelY=119;}
    private void press(int id){if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){super.init();earth=addRenderableWidget(Button.builder(Component.translatable("gui.arcanatarot.chant_earth"),b->press(0)).bounds(leftPos+12,topPos+22,92,18).build());salt=addRenderableWidget(Button.builder(Component.translatable("gui.arcanatarot.chant_salt"),b->press(1)).bounds(leftPos+110,topPos+22,92,18).build());start=addRenderableWidget(Button.builder(Component.translatable("gui.arcanatarot.chant_start"),b->press(100)).bounds(leftPos+12,topPos+94,190,19).build());}
    @Override protected void containerTick(){super.containerTick();boolean busy=menu.data.get(2)==1;earth.active=!busy&&menu.data.get(0)!=0;salt.active=!busy&&menu.data.get(0)!=1;start.active=!busy;}
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        DeckScreen.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var slot:menu.slots){g.fill(leftPos+slot.x-1,topPos+slot.y-1,leftPos+slot.x+17,topPos+slot.y+17,0xff88745e);g.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+16,0xff130c15);}
        boolean earth=menu.data.get(0)==0;Item[] ghosts={earth?Items.DIRT:RitualContent.CALCINED.get(),earth?RitualContent.EARTH_SCROLL.get():RitualContent.SALT_SCROLL.get(),RitualContent.BLOOD.get()};
        for(int i=0;i<(earth?3:2);i++)if(!menu.getSlot(i).hasItem()){int x=leftPos+20+i*28,y=topPos+47;g.renderFakeItem(new ItemStack(ghosts[i]),x,y);g.fill(x,y,x+16,y+16,0x990d0910);}
        g.fill(leftPos+105,topPos+52,leftPos+142,topPos+59,0xff241625);g.fill(leftPos+105,topPos+52,leftPos+105+37*Math.min(ChantTableEntity.DURATION,menu.data.get(1))/ChantTableEntity.DURATION,topPos+59,0xffbc805c);
        g.drawWordWrap(font,Component.translatable("gui.arcanatarot.chant_hint_"+(earth?0:1)),leftPos+14,topPos+71,188,0xffd5b9ae);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y){g.drawString(font,title,12,9,0xffead7be,false);g.drawString(font,playerInventoryTitle,inventoryLabelX,inventoryLabelY,0xffc9b2d2,false);}
    @Override public void render(GuiGraphics g,int x,int y,float partial){super.render(g,x,y,partial);renderTooltip(g,x,y);}
}
