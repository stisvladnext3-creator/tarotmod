package com.arcanatarot.test;

import com.arcanatarot.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import java.nio.file.*;
import java.util.*;

/** Dev-only screenshot and interaction proof. Never packaged in the mod JAR. */
@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class HandClientSmoke {
    private record Case(String name,Item item,int hand){}
    private static List<Case> cases;
    private static int stage,ticks,total,index;
    private static volatile Throwable failure;
    private static final Set<String> observed=new HashSet<>();
    private static final BlockPos SITE=new BlockPos(0,65,0),BENCH=new BlockPos(-4,65,0);
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void trace(String text){
        System.out.println("HAND_QA "+text);
        try{Files.writeString(Minecraft.getInstance().gameDirectory.toPath().resolve("hand-qa-status.txt"),text+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(Exception x){throw new RuntimeException(x);}
    }
    private static void next(int s){stage=s;ticks=0;trace("STAGE "+s);}
    private static void shot(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,"qa-141-"+name+".png",mc.getMainRenderTarget(),c->{});}
    private static void server(Minecraft mc,java.util.function.Consumer<ServerPlayer> fn){UUID id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{fn.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable x){failure=x;}});}
    private static void models(Minecraft mc){
        for(var item:List.of(RitualContent.SYRINGE.get(),RitualContent.BLOOD.get())){
            var stack=new ItemStack(item);var root=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
            for(var context:List.of(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,ItemDisplayContext.FIRST_PERSON_LEFT_HAND,ItemDisplayContext.FIXED)){
                var model=root.applyTransform(context,new PoseStack(),context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
                var passes=model.getRenderPasses(stack,false);check(passes.size()==2,"Syringe needs opaque contents and separate glass: "+context);
                var solid=passes.getFirst().getQuads(null,null,RandomSource.create(0));var glass=passes.getLast().getQuads(null,null,RandomSource.create(0));
                check(!solid.isEmpty()&&!glass.isEmpty(),"Both syringe passes contain geometry");
                check(solid.stream().noneMatch(q->q.getSprite().contents().name().getPath().endsWith("/glass")),"Glass must not occlude the opaque liquid pass");
                check(glass.stream().allMatch(q->q.getSprite().contents().name().getPath().endsWith("/glass")),"Glass is the last pass");
                boolean blood=solid.stream().anyMatch(q->q.getSprite().contents().name().getPath().endsWith("/blood"));
                check(blood==stack.is(RitualContent.BLOOD.get()),"Only the filled syringe contains rendered blood in every perspective");
            }
        }
        var knife=mc.getItemRenderer().getModel(new ItemStack(RitualContent.KNIFE.get()),mc.level,mc.player,0);
        var gui=knife.applyTransform(ItemDisplayContext.GUI,new PoseStack(),false);
        var held=knife.applyTransform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,new PoseStack(),false);
        check(gui==held,"Knife uses the same vanilla generated sprite in inventory and hand");
        check(gui.getQuads(null,null,RandomSource.create(0)).stream().allMatch(q->q.getSprite().contents().name().getPath().equals("item/ritual_knife")),"No extra knife mesh or replacement hand texture");
        trace("MODELS: opaque blood before glass in three perspectives; knife has one shared sprite");
    }
    private static void give(Minecraft mc,Case c){
        HumanoidArm side=c.hand==1?HumanoidArm.LEFT:HumanoidArm.RIGHT;mc.player.setMainArm(side);mc.player.getInventory().selected=0;
        server(mc,p->{p.setMainArm(side);p.getInventory().selected=0;p.connection.send(new ClientboundSetCarriedItemPacket(0));
            p.getPersistentData().putBoolean(VoodooPowers.STOWED,true);p.setData(ArcanaTarot.VOODOO_SLOT,ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND,c.hand==2?ItemStack.EMPTY:new ItemStack(c.item));p.setItemInHand(InteractionHand.OFF_HAND,c.hand==2?new ItemStack(c.item):ItemStack.EMPTY);
            p.inventoryMenu.broadcastChanges();});
        trace("CASE "+c.name);ticks=0;
    }
    @SubscribeEvent public static void arm(RenderArmEvent event){
        if(!Boolean.getBoolean("arcanatarot.handSmoke"))return;var p=Minecraft.getInstance().player;if(p==null)return;
        var s=p.getItemInHand(event.getArm()==p.getMainArm()?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND);
        if(!s.isEmpty())observed.add(BuiltInRegistries.ITEM.getKey(s.getItem())+"/"+event.getArm());
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("arcanatarot.handSmoke"))return;
        var mc=Minecraft.getInstance();ticks++;total++;
        try{
            if(Files.exists(mc.gameDirectory.toPath().resolve("hand-qa-stop"))){mc.stop();return;}
            if(failure!=null)throw new IllegalStateException("Server-side hand QA",failure);
            if(total>4500)throw new IllegalStateException("Hand QA timeout at "+stage);
            if(stage==0&&mc.player!=null&&mc.getSingleplayerServer()!=null){
                models(mc);cases=List.of(
                    new Case("blood-right",RitualContent.BLOOD.get(),0),new Case("empty-right",RitualContent.SYRINGE.get(),0),
                    new Case("earth-scroll-right",RitualContent.EARTH_SCROLL.get(),0),new Case("salt-scroll-right",RitualContent.SALT_SCROLL.get(),0),
                    new Case("knife-right",RitualContent.KNIFE.get(),0),new Case("seal-right",ArcanaTarot.BLANK_MARK.get(),0),
                    new Case("salt-right",RitualContent.SALT.get(),0),new Case("earth-right",RitualContent.EARTH.get(),0),
                    new Case("rock-salt-right",RitualContent.ROCK_SALT.get(),0),new Case("mixture-right",RitualContent.MIXTURE.get(),0),
                    new Case("calcined-right",RitualContent.CALCINED.get(),0),new Case("deck-right",ArcanaTarot.DECK.get(),0),
                    new Case("card-right",ArcanaTarot.CARDS.get("fool").get(),0),new Case("doll-right",ArcanaTarot.DOLLS.get("zombie").get(),0),
                    new Case("incense-right",ArcanaTarot.INCENSE.get(),0),new Case("carcass-right",RitualContent.CARCASS.get(),0),
                    new Case("blood-left",RitualContent.BLOOD.get(),1),new Case("knife-left",RitualContent.KNIFE.get(),1),
                    new Case("blood-offhand",RitualContent.BLOOD.get(),2),new Case("scroll-offhand",RitualContent.EARTH_SCROLL.get(),2),
                    new Case("seal-offhand",ArcanaTarot.BLANK_MARK.get(),2));
                server(mc,p->{var l=p.serverLevel();SolsticeData.get(l).stop();l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,p.server);l.setDayTime(6000);l.setWeatherParameters(90000,0,false,false);
                    for(var e:l.getAllEntities())if(e instanceof Mob||e instanceof net.minecraft.world.entity.item.ItemEntity)e.discard();
                    if(l.getBlockState(SITE).is(RitualContent.SITE.get()))l.destroyBlock(SITE,false);
                    for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++){l.setBlock(new BlockPos(x,64,z),Blocks.DEEPSLATE_BRICKS.defaultBlockState(),3);for(int y=65;y<=71;y++)l.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
                    check(RitualSiteBlock.build(l,SITE,null),"Site builds for cubic body proof");((RitualSiteEntity)l.getBlockEntity(SITE)).hang(new ItemStack(RitualContent.CARCASS.get()));
                    l.setBlock(BENCH,RitualContent.CHANT_TABLE.get().defaultBlockState(),3);p.getInventory().clearContent();p.setGameMode(GameType.SURVIVAL);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(l,2.0,66,-3.5,26,18);
                    for(var e:l.getAllEntities())if(e instanceof net.minecraft.world.entity.item.ItemEntity)e.discard();
                });next(1);
            }else if(stage==1&&ticks>55){shot(mc,"site-cubic-pig");give(mc,cases.getFirst());next(2);
            }else if(stage==2&&ticks>40){
                Case c=cases.get(index);var expected=c.hand==2?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
                if(!mc.player.getItemInHand(expected).is(c.item))return;
                HumanoidArm arm=c.hand==0?HumanoidArm.RIGHT:HumanoidArm.LEFT;
                check(observed.contains(BuiltInRegistries.ITEM.getKey(c.item)+"/"+arm),"Actual skin arm rendered for "+c.name);
                shot(mc,c.name);trace("PASS "+c.name);
                if(++index<cases.size())give(mc,cases.get(index));else{
                    mc.player.setMainArm(HumanoidArm.RIGHT);server(mc,p->{p.setMainArm(HumanoidArm.RIGHT);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RitualContent.KNIFE.get()));p.inventoryMenu.broadcastChanges();});next(3);
                }
            }else if(stage==3&&ticks>40){mc.player.swing(InteractionHand.MAIN_HAND);next(4);
            }else if(stage==4&&ticks==5){shot(mc,"knife-swing");next(5);
            }else if(stage==5&&ticks>25){mc.setScreen(new Gallery());next(6);
            }else if(stage==6&&ticks>35){shot(mc,"icons");mc.setScreen(null);trace("HAND_CLIENT_SUCCESS: 21 real right/left/offhand item cases, skin and sleeve, blood render passes, shared knife sprite, cubic pig, swing"+(ModList.get().isLoaded("jei")?", JEI":""));mc.stop();next(7);}
        }catch(Throwable x){trace("HAND_CLIENT_FAILURE stage="+stage+" "+x);x.printStackTrace();mc.stop();stage=99;}
    }
    private static final class Gallery extends Screen {
        Gallery(){super(Component.literal("Arcana Tarot · Исправления 1.4.1"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void render(GuiGraphics g,int mx,int my,float tick){
            g.fill(0,0,width,height,0xff16121e);g.drawCenteredString(font,title,width/2,25,0xffe7d2a0);
            var items=List.of(RitualContent.KNIFE.get(),ArcanaTarot.BLANK_MARK.get(),RitualContent.CARCASS.get(),RitualContent.SYRINGE.get(),RitualContent.BLOOD.get());int cell=width/5;
            for(int i=0;i<items.size();i++){int x=i*cell;g.fill(x+7,75,x+cell-7,height-55,0xff2c2336);g.pose().pushPose();g.pose().translate(x+cell/2f-40,110,0);g.pose().scale(5,5,5);g.renderItem(new ItemStack(items.get(i)),0,0);g.pose().popPose();g.drawWordWrap(font,new ItemStack(items.get(i)).getHoverName(),x+15,height-100,cell-30,0xffeee1d0);}
        }
    }
}
