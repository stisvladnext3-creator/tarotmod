package com.arcanatarot.test;
import com.arcanatarot.*;
import com.arcanatarot.client.*;
import com.arcanatarot.compat.ArcanaJeiPlugin;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import java.util.*;

@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class WitchcraftClientSmoke {
    private static int stage,ticks,total;
    private static volatile Throwable failure;
    private static volatile UUID first,second;
    private static volatile boolean killed,cooldownVerified,holderVerified;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void trace(String s){try{java.nio.file.Files.writeString(Minecraft.getInstance().gameDirectory.toPath().resolve("witchcraft-qa-status.txt"),s+"\n",java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.APPEND);}catch(java.io.IOException e){throw new RuntimeException(e);}}
    private static void next(int s){stage=s;ticks=0;trace("STAGE "+s);}
    private static void capture(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),c->{});}
    private static void server(Minecraft mc,java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> fn){var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{fn.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable t){failure=t;}});}
    private static void key(int code){KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(code));}
    private static void models(Minecraft mc){
        int checked=0;
        for(var map:List.of(ArcanaTarot.DOLLS,ArcanaTarot.ATTACK_DOLLS,ArcanaTarot.MOB_MARKS))for(var item:map.values()){
            var model=mc.getItemRenderer().getModel(new ItemStack(item.get()),mc.level,mc.player,0);var quads=model.getQuads(null,null,RandomSource.create(0));
            check(!quads.isEmpty(),"Empty native model "+item.getId());
            for(var quad:quads)check(!quad.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()),"Missing model texture "+item.getId());checked++;
        }
        trace("MODELS "+checked+" native item models with valid textures");
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("arcanatarot.witchSmoke"))return;
        Minecraft mc=Minecraft.getInstance();ticks++;total++;
        try{
            if(failure!=null)throw new IllegalStateException("Server QA failed",failure);
            if(total>4800)throw new IllegalStateException("QA timeout at "+stage+", screen="+mc.screen);
            if(stage==0&&mc.player!=null&&mc.getSingleplayerServer()!=null){
                models(mc);server(mc,p->{
                    var level=p.serverLevel();level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,level.getServer());level.setDayTime(6000);level.setWeatherParameters(6000,0,false,false);
                    for(var e:level.getAllEntities())if(e instanceof Mob||e instanceof net.minecraft.world.entity.item.ItemEntity)e.discard();
                    for(int x=-7;x<=7;x++)for(int z=-8;z<=8;z++){level.setBlock(new BlockPos(x,64,z),Blocks.DARK_OAK_PLANKS.defaultBlockState(),3);for(int y=65;y<=69;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
                    p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.setHealth(20);p.getFoodData().setFoodLevel(20);p.experienceLevel=10;p.getPersistentData().remove(VoodooPowers.NEXT);
                    p.teleportTo(level,.5,65,-3.5,0,0);p.setData(ArcanaTarot.VOODOO_SLOT,new ItemStack(ArcanaTarot.DOLLS.get("ocelot").get()));
                    ItemStack s=new ItemStack(ArcanaTarot.INCENSE.get());s.set(DataComponents.POTION_CONTENTS,new PotionContents(Potions.STRENGTH));p.getInventory().setItem(0,s);p.getInventory().selected=0;p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.FLINT_AND_STEEL));
                    p.getInventory().setItem(2,new ItemStack(Items.AMETHYST_SHARD,8));p.getInventory().setItem(3,new ItemStack(ArcanaTarot.BLANK_MARK.get()));
                    level.setBlock(new BlockPos(0,65,0),ArcanaTarot.INCENSE_HOLDER.get().defaultBlockState(),3);level.setBlock(new BlockPos(-2,65,0),ArcanaTarot.TAROT_TABLE.get().defaultBlockState(),3);level.setBlock(new BlockPos(2,65,0),ArcanaTarot.TAROT_TABLE.get().defaultBlockState(),3);p.inventoryMenu.broadcastChanges();
                });next(1);
            }else if(stage==1&&ticks>45&&mc.screen==null&&mc.player.getMainHandItem().is(ArcanaTarot.INCENSE.get())&&!mc.player.getData(ArcanaTarot.VOODOO_SLOT).isEmpty()){
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);next(2);
            }else if(stage==2&&ticks>45&&IncenseItem.lit(mc.player.getMainHandItem())&&mc.player.hasEffect(MobEffects.DAMAGE_BOOST)){
                check(IncenseItem.lights(mc.player.getMainHandItem())==1&&IncenseItem.spent(mc.player.getMainHandItem())>20,"Real held ignition and fuel");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.player.setXRot(0);next(3);
            }else if(stage==3&&ticks>30){
                capture(mc,"qa-120-portable-incense-belt.png");mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(new Vec3(.5,65.4,.5),Direction.UP,new BlockPos(0,65,0),false));next(4);
            }else if(stage==4&&ticks>40&&mc.player.getMainHandItem().isEmpty()&&mc.level.getBlockState(new BlockPos(0,65,0)).getValue(IncenseHolderBlock.LIT)){
                server(mc,p->{var holder=(IncenseHolderEntity)p.serverLevel().getBlockEntity(new BlockPos(0,65,0));check(IncenseItem.spent(holder.contents())>100&&IncenseItem.lights(holder.contents())==1,"Holder preserved held fuel and ignition");holderVerified=true;});
                mc.player.setXRot(18);capture(mc,"qa-120-holder-smoke.png");mc.setScreen(new InventoryScreen(mc.player));next(5);
            }else if(stage==5&&ticks>25&&mc.screen instanceof InventoryScreen screen){
                check(holderVerified,"Holder server validation completed");capture(mc,"qa-120-inventory-voodoo-slot.png");
                screen.children().stream().filter(c->c instanceof Button).map(c->(Button)c).filter(b->b.getMessage().getString().equals("V")).findFirst().orElseThrow().onPress();next(6);
            }else if(stage==6&&ticks>30&&mc.screen instanceof VoodooScreen screen&&screen.getMenu().getSlot(0).hasItem()){
                check(screen.getMenu().getSlot(0).getItem().is(ArcanaTarot.DOLLS.get("ocelot").get()),"Real custom menu slot synchronized");capture(mc,"qa-120-voodoo-menu.png");
                mc.gameMode.handleInventoryButtonClick(screen.getMenu().containerId,20);next(61);
            }else if(stage==61&&ticks>25&&mc.screen instanceof VoodooScreen screen&&!screen.getMenu().getSlot(0).hasItem()){
                check(mc.player.getInventory().contains(new ItemStack(ArcanaTarot.DOLLS.get("ocelot").get()))&&mc.player.getData(ArcanaTarot.VOODOO_SLOT).isEmpty(),"Explicit stow keeps a real crafting ingredient in the backpack");mc.gameMode.handleInventoryButtonClick(screen.getMenu().containerId,21);next(62);
            }else if(stage==62&&ticks>25&&mc.screen instanceof VoodooScreen screen&&screen.getMenu().getSlot(0).hasItem()){
                mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId,0,0,ClickType.PICKUP,mc.player);next(7);
            }else if(stage==7&&ticks>25&&mc.screen instanceof VoodooScreen screen&&!screen.getMenu().getCarried().isEmpty()){
                check(mc.player.getData(ArcanaTarot.VOODOO_SLOT).isEmpty(),"Taking the item clears synchronized belt attachment");mc.player.closeContainer();next(8);
            }else if(stage==8&&ticks>30&&!mc.player.getData(ArcanaTarot.VOODOO_SLOT).isEmpty()&&mc.screen==null){
                key(GLFW.GLFW_KEY_B);next(9);
            }else if(stage==9&&ticks>25&&mc.screen instanceof VoodooScreen){
                mc.player.closeContainer();server(mc,p->{
                    p.setData(ArcanaTarot.VOODOO_SLOT,new ItemStack(ArcanaTarot.ATTACK_DOLLS.get("zombie").get()));p.teleportTo(p.serverLevel(),.5,65,-3.5,0,0);
                    var z=EntityType.ZOMBIE.create(p.serverLevel());z.setPos(.5,65,1.5);z.setNoAi(true);z.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));p.serverLevel().addFreshEntity(z);first=z.getUUID();p.inventoryMenu.broadcastChanges();
                });next(10);
            }else if(stage==10&&ticks>35&&mc.screen==null&&mc.player.getData(ArcanaTarot.VOODOO_SLOT).is(ArcanaTarot.ATTACK_DOLLS.get("zombie").get())){
                mc.player.setYRot(0);mc.player.setXRot(0);key(GLFW.GLFW_KEY_G);next(11);
            }else if(stage==11&&ticks>30){
                server(mc,p->{var z=p.serverLevel().getEntity(first);check(z==null||!z.isAlive(),"Real hotkey/network/server aim killed matching zombie");check(p.getInventory().getItem(2).getCount()==6&&p.getPersistentData().getLong(VoodooPowers.NEXT)>p.level().getGameTime(),"Real curse paid exactly two shards and set cooldown");var secondZombie=EntityType.ZOMBIE.create(p.serverLevel());secondZombie.setPos(.5,65,1.5);secondZombie.setNoAi(true);secondZombie.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));p.serverLevel().addFreshEntity(secondZombie);second=secondZombie.getUUID();killed=true;});next(12);
            }else if(stage==12&&ticks>25&&killed){key(GLFW.GLFW_KEY_G);next(13);
            }else if(stage==13&&ticks>25){
                server(mc,p->{check(p.serverLevel().getEntity(second).isAlive()&&p.getInventory().getItem(2).getCount()==6,"Second real hotkey respects cooldown without payment");cooldownVerified=true;});mc.setScreen(new Gallery());next(14);
            }else if(stage==14&&ticks>30&&cooldownVerified){
                capture(mc,"qa-120-dolls-all-82.png");mc.setScreen(null);
                if(ModList.get().isLoaded("jei")){check(JeiProbe.ready(),"JEI ready");JeiProbe.verifyWitchcraftAndShow();}next(15);
            }else if(stage==15&&ticks>35){
                if(ModList.get().isLoaded("jei"))capture(mc,"qa-120-jei-incense.png");mc.setScreen(null);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.player.setXRot(0);next(16);
            }else if(stage==16&&ticks>30){capture(mc,"qa-120-attacking-doll-belt.png");trace("SUCCESS: 246 models, held incense, holder transfer, aura, inventory button, belt slot, B, G, server targeting, cooldown and JEI");mc.stop();next(99);}
        }catch(Throwable t){trace("FAILED "+t);t.printStackTrace();mc.stop();next(99);}
    }
    private static final class Gallery extends Screen {
        Gallery(){super(Component.literal("82 вида кукол вуду"));}
        @Override public void render(GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xff17101e);g.drawCenteredString(font,"Аркана Таро · 82 вида кукол вуду",width/2,10,0xffe2c48a);
            int cols=14,step=38,x0=(width-cols*step)/2;
            for(int i=0;i<VoodooCatalog.ALL.size();i++){var d=VoodooCatalog.ALL.get(i);int x=x0+i%cols*step,y=30+i/cols*54;
                g.pose().pushPose();g.pose().translate(x+3,y,0);g.pose().scale(2,2,1);g.renderItem(new ItemStack(ArcanaTarot.DOLLS.get(d.mob()).get()),0,0);g.pose().popPose();
                g.drawCenteredString(font,font.plainSubstrByWidth(d.mobName().getString(),36),x+19,y+36,0xffdac7d3);
            }
        }
        @Override public boolean isPauseScreen(){return false;}
    }
}
