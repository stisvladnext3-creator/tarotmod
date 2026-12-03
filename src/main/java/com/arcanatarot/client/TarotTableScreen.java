package com.arcanatarot.client;
import com.arcanatarot.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
public final class TarotTableScreen extends AbstractContainerScreen<TarotTableMenu> {
    private final java.util.List<Button> modes=new java.util.ArrayList<>();
    private Button start,pageButton;
    private int page,lastMode;
    private static int pageFor(int mode){return mode>=9?2:mode>=5?1:0;}
    private int modeAt(int index){return index+(page==2?9:page==1?5:0);}
    public TarotTableScreen(TarotTableMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=312;imageHeight=236;inventoryLabelX=76;inventoryLabelY=142;}
    private void press(int id){if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    @Override protected void init(){
        super.init();modes.clear();page=pageFor(menu.data.get(0));lastMode=menu.data.get(0);
        for(int i=0;i<5;i++){
            final int buttonIndex=i;
            modes.add(addRenderableWidget(Button.builder(Component.empty(),b->press(modeAt(buttonIndex)))
                .bounds(leftPos+12+i*58,topPos+98,56,18).build()));
        }
        pageButton=addRenderableWidget(Button.builder(Component.empty(),b->{page=(page+1)%3;refreshButtons();})
            .bounds(leftPos+12,topPos+120,86,17).build());
        start=addRenderableWidget(Button.builder(Component.translatable("gui.arcanatarot.start"),b->press(100)).bounds(leftPos+170,topPos+38,48,20).build());
        refreshButtons();
    }
    private void refreshButtons(){
        pageButton.setMessage(Component.translatable("gui.arcanatarot.page_"+((page+1)%3)));
        for(int i=0;i<modes.size();i++){
            int m=modeAt(i);
            Button b=modes.get(i);
            b.visible=page==0||page==1&&i<4||page==2&&i<2;
            if(b.visible)b.setMessage(Component.translatable("spread.arcanatarot."+m));
            b.active=!menu.busy()&&menu.data.get(0)!=m;
        }
    }
    @Override protected void containerTick(){super.containerTick();int mode=menu.data.get(0);if(mode!=lastMode){page=pageFor(mode);lastMode=mode;}start.active=!menu.busy()&&(page==pageFor(menu.data.get(0)));pageButton.active=!menu.busy();refreshButtons();}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        DeckScreen.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var slot:menu.slots){g.fill(leftPos+slot.x-1,topPos+slot.y-1,leftPos+slot.x+17,topPos+slot.y+17,0xff846c8c);g.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+16,0xff120d18);}
        Item[] ghost={ArcanaTarot.DECK.get(),Items.AMETHYST_SHARD,Items.PAPER,menu.data.get(0)>=9?Items.INK_SAC:Items.ENDER_EYE};
        for(int i=0;i<4;i++)if(!menu.getSlot(i).hasItem()){
            int x=leftPos+22+i*36,y=topPos+38;g.renderFakeItem(new ItemStack(ghost[i]),x,y);g.fill(x,y,x+16,y+16,0x990e0a13);
        }
        int mode=menu.data.get(0);
        g.drawString(font,Component.translatable("gui.arcanatarot.cost",TarotTableEntity.SHARDS[mode],TarotTableEntity.LEVELS[mode]),leftPos+14,topPos+65,0xffe2c998,false);
        g.drawString(font,Component.translatable("gui.arcanatarot.required",TarotTableEntity.REQUIRED[mode]),leftPos+14,topPos+77,0xffc9b2d2,false);
        if(mode!=0)g.drawString(font,Component.translatable(mode>=9?"gui.arcanatarot.ink_paper":mode==4||mode==8?"gui.arcanatarot.eye_paper":"gui.arcanatarot.paper"),leftPos+14,topPos+88,0xffa7c3b8,false);
        g.fill(leftPos+170,topPos+63,leftPos+218,topPos+68,0xff100c16);
        int progress=(int)(48*Math.min(1.0,menu.data.get(1)/(double)Math.max(1,menu.data.get(2))));
        if(menu.data.get(3)==1||menu.data.get(3)==2)g.fill(leftPos+170,topPos+63,leftPos+170+progress,topPos+68,0xffd5b06c);
        int status=menu.data.get(3);g.drawString(font,Component.translatable(status==2&&mode>=5&&mode<9?"gui.arcanatarot.status_ritual":"gui.arcanatarot.status_"+status),leftPos+102,topPos+125,0xffc4afcf,false);
        for(int i=0;i<7;i++){
            int id=menu.data.get(5+i)-1;
            if(id>=0&&id<CardCatalog.ALL.size())DeckScreen.card(g,CardCatalog.ALL.get(id).id(),leftPos+202+i*12,topPos+119,10,17);
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){
        g.drawString(font,title,12,11,0xffead9b9,false);
        int m=menu.data.get(0);
        g.drawString(font,m>=5?Component.translatable("gui.arcanatarot.ritual_arcana",Component.translatable("item.arcanatarot."+TarotTableEntity.requiredArcana(m))):Component.translatable("gui.arcanatarot.inputs"),14,25,0xffd2badd,false);
        g.drawString(font,Component.translatable("gui.arcanatarot.outputs"),228,25,0xffd2badd,false);
        g.drawString(font,playerInventoryTitle,inventoryLabelX,inventoryLabelY,0xffc9b2d2,false);
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        super.render(g,x,y,partial);renderTooltip(g,x,y);
        for(int i=0;i<4;i++)if(!menu.getSlot(i).hasItem()&&x>=leftPos+22+i*36&&x<leftPos+38+i*36&&y>=topPos+38&&y<topPos+54)
            g.renderTooltip(font,Component.translatable(i==3&&menu.data.get(0)>=9?"gui.arcanatarot.ink":"gui.arcanatarot.input_"+i),x,y);
    }
}
