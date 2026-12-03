package com.arcanatarot.client;
import com.arcanatarot.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.*;
public final class DeckScreen extends AbstractContainerScreen<DeckMenu> {
    private String suit="major";
    public DeckScreen(DeckMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=312;imageHeight=230;inventoryLabelY=-1000;}
    @Override protected void init(){
        super.init();String[] suits={"major","wands","cups","swords","pentacles"};
        for(int i=0;i<suits.length;i++){
            String current=suits[i];
            addRenderableWidget(Button.builder(Component.translatable("suit.arcanatarot."+current),b->{suit=current;}).bounds(leftPos+12+i*58,topPos+28,56,18).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.arcanatarot.absorb"),b->{if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,200);}).bounds(leftPos+12,topPos+202,178,18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose()).bounds(leftPos+202,topPos+202,98,18).build());
    }
    private List<CardCatalog.Card> visible(){return CardCatalog.ALL.stream().filter(c->c.suit().equals(suit)).toList();}
    public static void card(GuiGraphics g,String id,int x,int y,int w,int h){g.blit(ArcanaTarot.id("textures/cards/"+id+".png"),x,y,0,0,w,h,w,h);}
    public static void panel(GuiGraphics g,int x,int y,int w,int h){
        g.fill(x,y,x+w,y+h,0xff17101e);g.fill(x+1,y+1,x+w-1,y+h-1,0xffb69a65);g.fill(x+2,y+2,x+w-2,y+h-2,0xff261a31);
        g.fill(x+6,y+6,x+w-6,y+23,0xff392640);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        panel(g,leftPos,topPos,imageWidth,imageHeight);
        ItemStack deck=menu.deck();List<String> active=DeckState.active(deck);List<CardCatalog.Card> cards=visible();
        for(int i=0;i<cards.size();i++){
            CardCatalog.Card c=cards.get(i);int x=leftPos+14+(i%11)*26,y=topPos+54+(i/11)*44;
            g.fill(x-2,y-2,x+24,y+40,active.contains(c.id())?0xffe9c275:0xff5b415e);
            if(DeckState.contains(deck,c.id()))card(g,c.id(),x,y,22,38);
            else {g.blit(ArcanaTarot.id("textures/cards/back.png"),x,y,0,0,22,38,22,38);g.drawCenteredString(font,"?",x+11,y+15,0xffc6b3cb);}
        }
        g.drawString(font,Component.translatable("gui.arcanatarot.active",active.size()),leftPos+14,topPos+149,0xffe2c998,false);
        for(int i=0;i<active.size();i++)card(g,active.get(i),leftPos+174+i*42,topPos+150,20,34);
        g.drawString(font,Component.translatable("gui.arcanatarot.album_hint"),leftPos+14,topPos+188,0xffc0afc9,false);
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){
        g.drawString(font,title,12,11,0xffead9b9,false);
        Component count=Component.translatable("tooltip.arcanatarot.collection",DeckState.count(menu.deck()));
        g.drawString(font,count,imageWidth-12-font.width(count),11,0xffe6c378,false);
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        super.render(g,x,y,partial);List<CardCatalog.Card> cards=visible();
        for(int i=0;i<cards.size();i++){
            int cx=leftPos+14+(i%11)*26,cy=topPos+54+(i/11)*44;
            if(x>=cx-2&&x<cx+24&&y>=cy-2&&y<cy+40){
                CardCatalog.Card c=cards.get(i);List<Component> lines=new ArrayList<>();lines.add(c.name().copy().withStyle(ChatFormatting.GOLD));
                lines.add(c.description());
                if(!DeckState.contains(menu.deck(),c.id()))lines.add(Component.translatable("gui.arcanatarot.not_found").withStyle(ChatFormatting.GRAY));
                else lines.add(Component.translatable("gui.arcanatarot.card_controls").withStyle(ChatFormatting.GRAY));
                g.renderComponentTooltip(font,lines,x,y);return;
            }
        }
        List<String> active=DeckState.active(menu.deck());
        for(int i=0;i<active.size();i++)if(x>=leftPos+174+i*42&&x<leftPos+194+i*42&&y>=topPos+150&&y<topPos+184){
            CardCatalog.Card c=CardCatalog.BY_ID.get(active.get(i));g.renderComponentTooltip(font,List.of(c.name(),c.description()),x,y);
        }
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        List<CardCatalog.Card> cards=visible();
        for(int i=0;i<cards.size();i++){
            int cx=leftPos+14+(i%11)*26,cy=topPos+54+(i/11)*44;
            if(x>=cx-2&&x<cx+24&&y>=cy-2&&y<cy+40&&(button==0||button==1)){
                if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,ArcanaTarot.CARD_IDS.indexOf(cards.get(i).id())+(button==1?100:0));
                return true;
            }
        }
        return super.mouseClicked(x,y,button);
    }
}
