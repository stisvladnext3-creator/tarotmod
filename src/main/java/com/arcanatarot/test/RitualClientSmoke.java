package com.arcanatarot.test;
import com.arcanatarot.*;
import com.arcanatarot.client.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;
import java.util.*;
/** Development-only real client/server QA. Excluded from production jars. */
@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class RitualClientSmoke {
    private static int stage,ticks,total;private static volatile Throwable failure;private static volatile boolean verified,saved;
    private static final BlockPos SITE=new BlockPos(0,65,0),BENCH=new BlockPos(-4,65,0),TAROT=new BlockPos(4,65,0);
    private static void check(boolean b,String s){if(!b)throw new IllegalStateException(s);}
    private static void trace(String s){System.out.println("RITUAL_QA "+s);try{Files.writeString(Minecraft.getInstance().gameDirectory.toPath().resolve("ritual-qa-status.txt"),s+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(Exception e){throw new RuntimeException(e);}}
    private static void next(int n){stage=n;ticks=0;trace("STAGE "+n);}
    private static void capture(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),c->{});}
    private static void server(Minecraft mc,java.util.function.Consumer<ServerPlayer> fn){UUID id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{fn.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable t){failure=t;}});}
    private static void view(ServerPlayer p){p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(p.serverLevel(),4.5,67,-5.5,34,18);}
    private static void use(Minecraft mc,BlockPos p){mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(p),Direction.NORTH,p,false));}
    private static void models(Minecraft mc){
        int n=0;
        for(var item:RitualContent.creativeItems()){
            var model=mc.getItemRenderer().getModel(new ItemStack(item),mc.level,mc.player,0);var quads=new ArrayList<>(model.getQuads(null,null,RandomSource.create(0)));for(Direction face:Direction.values())quads.addAll(model.getQuads(null,face,RandomSource.create(0)));
            check(!quads.isEmpty(),"Empty new item model: "+item);for(var q:quads)check(!q.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()),"Missing item texture: "+item);n++;
        }
        for(int i=0;i<14;i++){
            var state=RitualSiteBlock.partState(i);var quads=mc.getBlockRenderer().getBlockModel(state).getQuads(state,null,RandomSource.create(0));check(!quads.isEmpty(),"Empty site block "+i);
            for(var q:quads)check(!q.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()),"Missing site block texture "+i);
        }
        for(var item:List.of(RitualContent.SYRINGE.get(),RitualContent.BLOOD.get(),RitualContent.ROCK_SALT.get(),RitualContent.MIXTURE.get(),RitualContent.CALCINED.get(),RitualContent.SALT.get(),RitualContent.EARTH.get(),RitualContent.EARTH_SCROLL.get(),RitualContent.SALT_SCROLL.get(),RitualContent.CARCASS.get())){
            var model=mc.getItemRenderer().getModel(new ItemStack(item),mc.level,mc.player,0);
            var gui=model.applyTransform(ItemDisplayContext.GUI,new com.mojang.blaze3d.vertex.PoseStack(),false);
            var fixed=model.applyTransform(ItemDisplayContext.FIXED,new com.mojang.blaze3d.vertex.PoseStack(),false);
            check(gui!=fixed,"GUI has its own icon, distinct from the volume model: "+item);
            check(fixed.getQuads(null,null,RandomSource.create(0)).size()>90,"Real detailed 3D geometry: "+item);
            for(var q:gui.getQuads(null,null,RandomSource.create(0)))check(q.getSprite().contents().name().getPath().endsWith("_icon"),"GUI uses the new generated inventory icon: "+item);
        }
        trace("MODELS "+n+" item models and 14 site block states, all native quads and textures valid");
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(!Boolean.getBoolean("arcanatarot.ritualSmoke"))return;
        Minecraft mc=Minecraft.getInstance();ticks++;total++;
        try{
            if(Files.exists(mc.gameDirectory.toPath().resolve("ritual-qa-stop"))){mc.stop();return;}
            if(stage==0&&total%200==0){trace("WAIT "+mc.screen);capture(mc,"qa-141-ritual-wait.png");}
            if(failure!=null)throw new IllegalStateException("Server-side QA failed",failure);
            if(stage!=0&&ticks>400)throw new IllegalStateException("Stage stalled: "+stage+", hand="+mc.player.getMainHandItem()+", slot="+mc.player.getInventory().selected+", screen="+mc.screen);
            if(total>6000)throw new IllegalStateException("QA timed out at "+stage+", screen="+mc.screen);
            if(stage==0&&mc.player!=null&&mc.getSingleplayerServer()!=null){
                models(mc);server(mc,p->{
                    var l=p.serverLevel();SolsticeData.get(l).stop();l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,p.server);l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true,p.server);l.setDayTime(6000);l.setWeatherParameters(90000,0,false,false);
                    for(var entity:l.getAllEntities())if(entity instanceof Mob||entity instanceof net.minecraft.world.entity.item.ItemEntity)entity.discard();
                    if(l.getBlockState(SITE).is(RitualContent.SITE.get()))l.destroyBlock(SITE,false);
                    for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++){l.setBlock(new BlockPos(x,64,z),Blocks.DEEPSLATE_BRICKS.defaultBlockState(),3);for(int y=65;y<=73;y++)l.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
                    p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.setData(ArcanaTarot.VOODOO_SLOT,ItemStack.EMPTY);p.setHealth(20);p.getFoodData().setFoodLevel(17);p.getFoodData().setSaturation(0);p.experienceLevel=20;p.getPersistentData().remove("arcanatarot_next_scroll");
                    p.teleportTo(l,.5,65,-2.5,0,20);p.getInventory().selected=0;p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RitualContent.SITE_ITEM.get()));p.getInventory().setItem(3,new ItemStack(RitualContent.CARCASS.get()));p.getInventory().setItem(1,new ItemStack(RitualContent.SALT.get(),4));p.getInventory().setItem(2,new ItemStack(RitualContent.SYRINGE.get()));
                    for(var entity:l.getAllEntities())if(entity instanceof net.minecraft.world.entity.item.ItemEntity)entity.discard();l.setBlock(BENCH,RitualContent.CHANT_TABLE.get().defaultBlockState(),3);l.setBlock(TAROT,ArcanaTarot.TAROT_TABLE.get().defaultBlockState(),3);
                    var b=(ChantTableEntity)l.getBlockEntity(BENCH);b.setItem(0,new ItemStack(Items.DIRT,2));b.setItem(1,new ItemStack(RitualContent.EARTH_SCROLL.get(),2));ItemStack blood=new ItemStack(RitualContent.BLOOD.get());CompoundTag tag=new CompoundTag();tag.putInt("SyringeDraws",3);blood.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,CustomData.of(tag));b.setItem(2,blood);
                    var t=(TarotTableEntity)l.getBlockEntity(TAROT);ItemStack deck=new ItemStack(ArcanaTarot.DECK.get());for(String id:ArcanaTarot.CARD_IDS)DeckState.add(deck,id);t.setItem(0,deck);t.setItem(1,new ItemStack(Items.AMETHYST_SHARD,10));t.setItem(2,new ItemStack(Items.PAPER,2));t.setItem(3,new ItemStack(Items.INK_SAC,2));t.mode(9);for(var entity:l.getAllEntities())if(entity instanceof net.minecraft.world.entity.item.ItemEntity)entity.discard();p.inventoryMenu.broadcastChanges();
                });next(1);
            }else if(stage==1&&ticks>45&&mc.screen==null&&mc.player.getMainHandItem().is(RitualContent.SITE_ITEM.get())){
                mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(new Vec3(.5,65,.5),Direction.UP,SITE.below(),false));next(101);
            }else if(stage==101&&ticks>30&&mc.level.getBlockState(SITE).is(RitualContent.SITE.get())&&mc.player.getMainHandItem().isEmpty()){
                mc.player.getInventory().selected=3;server(mc,p->{check(RitualSiteBlock.complete(p.level(),SITE),"Real client placement created every block");p.getInventory().selected=3;p.inventoryMenu.broadcastChanges();});next(102);
            }else if(stage==102&&ticks>25&&mc.player.getMainHandItem().is(RitualContent.CARCASS.get())){use(mc,SITE);next(2);
            }else if(stage==2&&ticks>35&&mc.level.getBlockEntity(SITE) instanceof RitualSiteEntity t&&!t.carcass().isEmpty()){
                check(mc.player.getMainHandItem().isEmpty(),"RMB hanging consumed exactly the carried body");server(mc,RitualClientSmoke::view);next(3);
            }else if(stage==3&&ticks>40){
                capture(mc,"qa-141-ritual-ritual-site.png");server(mc,p->p.teleportTo(p.serverLevel(),1.55,65.9,-2.05,23,13));next(302);
            }else if(stage==302&&ticks>40){
                capture(mc,"qa-141-ritual-carcass-close.png");server(mc,p->p.teleportTo(p.serverLevel(),-1.9,66.55,-2.05,39,24));next(301);
            }else if(stage==301&&ticks>40){
                capture(mc,"qa-141-ritual-chant-table.png");mc.player.getInventory().selected=2;server(mc,p->{p.getInventory().selected=2;p.inventoryMenu.broadcastChanges();});next(40);
            }else if(stage==40&&ticks>25&&mc.player.getMainHandItem().is(RitualContent.SYRINGE.get())){mc.options.keyShift.setDown(true);next(41);
            }else if(stage==41&&ticks>10){capture(mc,"qa-141-ritual-syringe-held.png");mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);next(42);
            }else if(stage==42&&ticks>30&&mc.player.getMainHandItem().is(RitualContent.BLOOD.get())){
                capture(mc,"qa-141-ritual-blood-held.png");check(mc.player.getHealth()<20,"Actual shift + right-click self blood costs health and keeps the new filled item");mc.options.keyShift.setDown(false);mc.player.getInventory().selected=0;server(mc,p->{p.getInventory().selected=0;p.teleportTo(p.serverLevel(),-3.5,65,-2.5,0,15);p.inventoryMenu.broadcastChanges();});next(4);
            }else if(stage==4&&ticks>30&&mc.screen==null){use(mc,BENCH);next(5);
            }else if(stage==5&&ticks>30&&mc.screen instanceof ChantTableScreen s&&s.getMenu().getSlot(2).hasItem()){
                capture(mc,"qa-141-ritual-incantation-earth.png");mc.gameMode.handleInventoryButtonClick(s.getMenu().containerId,100);next(6);
            }else if(stage==6&&ticks>90&&mc.screen instanceof ChantTableScreen s&&s.getMenu().getSlot(3).getItem().is(RitualContent.EARTH.get())){
                check(s.getMenu().getSlot(4).getItem().getDamageValue()==3,"Real synchronized worn syringe return");capture(mc,"qa-141-ritual-incantation-result.png");mc.gameMode.handleInventoryMouseClick(s.getMenu().containerId,3,0,ClickType.QUICK_MOVE,mc.player);mc.gameMode.handleInventoryButtonClick(s.getMenu().containerId,1);server(mc,p->{var b=(ChantTableEntity)p.level().getBlockEntity(BENCH);b.setItem(0,new ItemStack(RitualContent.CALCINED.get()));b.setItem(1,new ItemStack(RitualContent.SALT_SCROLL.get()));});next(7);
            }else if(stage==7&&ticks>30&&mc.screen instanceof ChantTableScreen s&&s.getMenu().data.get(0)==1&&s.getMenu().getSlot(0).getItem().is(RitualContent.CALCINED.get())){mc.gameMode.handleInventoryButtonClick(s.getMenu().containerId,100);next(8);
            }else if(stage==8&&ticks>90&&mc.screen instanceof ChantTableScreen s&&s.getMenu().getSlot(3).getItem().is(RitualContent.SALT.get())){
                capture(mc,"qa-141-ritual-incantation-salt.png");mc.player.closeContainer();server(mc,p->p.teleportTo(p.serverLevel(),4.5,65,-2.5,0,15));next(9);
            }else if(stage==9&&ticks>30&&mc.screen==null){use(mc,TAROT);next(10);
            }else if(stage==10&&ticks>30&&mc.screen instanceof TarotTableScreen s&&s.getMenu().data.get(0)==9){
                var start=s.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().equals(Component.translatable("gui.arcanatarot.start").getString())).map(w->(net.minecraft.client.gui.components.Button)w).findFirst().orElseThrow();check(start.active,"Synced scroll mode selects the visible scroll page and enables its real Start button");check(s.children().stream().anyMatch(w->w instanceof net.minecraft.client.gui.components.Button b&&b.visible&&b.getMessage().getString().equals(Component.translatable("spread.arcanatarot.9").getString())),"Earth scroll button is on the selected page");capture(mc,"qa-141-ritual-tarot-scrolls.png");start.onPress();next(11);
            }else if(stage==11&&ticks>90&&mc.screen instanceof TarotTableScreen s&&s.getMenu().getSlot(4).getItem().is(RitualContent.EARTH_SCROLL.get())){
                check(s.getMenu().getSlot(1).getItem().getCount()==7&&s.getMenu().getSlot(3).getItem().getCount()==1&&DeckState.count(s.getMenu().getSlot(0).getItem())==78,"Real tarot scroll crafting paid ink/shards and retained all cards");capture(mc,"qa-141-ritual-tarot-scroll-output.png");mc.player.closeContainer();next(12);
            }else if(stage==12&&ticks>30){
                if(ModList.get().isLoaded("jei")){if(!JeiProbe.ready())return;JeiProbe.verifyRitualsAndShow();}next(13);
            }else if(stage==13&&ticks>40){
                if(ModList.get().isLoaded("jei"))capture(mc,"qa-141-ritual-jei-solstice.png");mc.setScreen(null);mc.player.closeContainer();mc.player.getInventory().selected=1;server(mc,p->{p.teleportTo(p.serverLevel(),.5,65,-2.5,0,15);p.getInventory().selected=1;p.inventoryMenu.broadcastChanges();});next(14);
            }else if(stage==14&&ticks>30&&mc.screen==null&&mc.player.getMainHandItem().is(RitualContent.SALT.get())){use(mc,SITE);next(15);
            }else if(stage==15&&ticks>150&&SolsticeClientState.phase==SolsticeData.BLOOD){
                check(mc.level.getBlockEntity(SITE) instanceof RitualSiteEntity local&&local.carcass().isEmpty(),"Consumed offering is removed from the client renderer");server(mc,p->{check(p.getInventory().countItem(RitualContent.SALT.get())==0&&((RitualSiteEntity)p.level().getBlockEntity(SITE)).carcass().isEmpty(),"Actual network ritual paid one body and four salt");view(p);verified=true;});next(16);
            }else if(stage==16&&ticks>110&&verified){
                mc.player.setXRot(-4);capture(mc,"qa-141-ritual-blood-sky.png");server(mc,p->{var l=p.serverLevel();CompoundTag n=SolsticeData.get(l).save(new CompoundTag(),l.registryAccess());check(n.getInt("Phase")==1,"Blood phase authoritative on server");n.putInt("Remaining",1);l.getDataStorage().set(SolsticeData.KEY,SolsticeData.load(n,l.registryAccess()));});next(17);
            }else if(stage==17&&ticks>50&&SolsticeClientState.phase==SolsticeData.DAY){
                capture(mc,"qa-141-ritual-long-day.png");server(mc,p->{var l=p.serverLevel();var d=SolsticeData.get(l);check(d.phase()==2&&d.remaining()>69000&&d.remaining()<=70000&&l.getDayTime()%24000==6000,"70 game hours of locked midday");check(l.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT),"No daylight gamerule corruption");p.server.saveEverything(false,true,true);
                    try{Path f=p.server.getWorldPath(LevelResource.ROOT).resolve("data/"+SolsticeData.KEY+".dat");check(Files.exists(f),"World SavedData file exists");CompoundTag tag=NbtIo.readCompressed(f,NbtAccounter.unlimitedHeap()).getCompound("data");check(tag.getInt("Phase")==2&&tag.getInt("Remaining")>69000,"Actual persisted world phase and remaining ticks");}catch(Exception x){throw new RuntimeException(x);}saved=true;});next(18);
            }else if(stage==18&&ticks>40&&saved){mc.setScreen(new Gallery());next(19);
            }else if(stage==19&&ticks>40){capture(mc,"qa-141-ritual-new-items.png");mc.setScreen(new NativeGallery());next(190);
            }else if(stage==190&&ticks>45){capture(mc,"qa-141-ritual-native-models.png");mc.setScreen(null);mc.player.getInventory().selected=0;server(mc,p->{p.teleportTo(p.serverLevel(),-1.9,66.55,-2.05,39,24);p.getInventory().selected=0;p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RitualContent.EARTH_SCROLL.get()));p.inventoryMenu.broadcastChanges();});next(191);
            }else if(stage==191&&ticks>40&&mc.player.getMainHandItem().is(RitualContent.EARTH_SCROLL.get())){
                capture(mc,"qa-141-ritual-earth-scroll-held.png");server(mc,p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RitualContent.SALT_SCROLL.get()));p.inventoryMenu.broadcastChanges();});next(192);
            }else if(stage==192&&ticks>40&&mc.player.getMainHandItem().is(RitualContent.SALT_SCROLL.get())){
                capture(mc,"qa-141-ritual-salt-scroll-held.png");trace("RITUAL_CLIENT_SUCCESS: native models, real 14-block placement, self blood, real menus, paid scroll and chants, hanging body, world ritual, red sky, 70-hour day, SavedData on disk"+(ModList.get().isLoaded("jei")?", JEI integration":""));mc.stop();next(20);}
        }catch(Throwable t){trace("RITUAL_CLIENT_FAILURE stage="+stage+" "+t);t.printStackTrace();mc.stop();stage=99;}
    }
    private static final class Gallery extends Screen {
        Gallery(){super(Component.literal("Arcana Tarot · Новые иконки · 1.4.1"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void render(GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xed110e19);g.drawCenteredString(font,title,width/2,25,0xffe3c891);
            var items=RitualContent.creativeItems();int sx=width/2-235;
            for(int i=0;i<items.size();i++){int px=sx+(i%7)*68,py=75+(i/7)*125;g.fill(px,py,px+64,py+88,0xff2b2032);g.pose().pushPose();g.pose().translate(px+12,py+8,0);g.pose().scale(2.5f,2.5f,2.5f);g.renderItem(new ItemStack(items.get(i)),0,0);g.pose().popPose();g.drawWordWrap(font,new ItemStack(items.get(i)).getHoverName(),px+3,py+55,59,0xffded0c2);}
            g.drawCenteredString(font,Component.literal("Кровавое небо: 5 минут → День: 70 игровых часов"),width/2,height-35,0xffbb889b);
        }
    }
    private static final class NativeGallery extends Screen {
        NativeGallery(){super(Component.literal("Arcana Tarot · Объёмные модели · 1.4.1"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void render(GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xff100e14);g.drawCenteredString(font,title,width/2,17,0xffe3c891);
            var items=List.of(RitualContent.SYRINGE.get(),RitualContent.BLOOD.get(),RitualContent.EARTH_SCROLL.get(),RitualContent.SALT_SCROLL.get(),RitualContent.CARCASS.get(),RitualContent.ROCK_SALT.get(),RitualContent.MIXTURE.get(),RitualContent.CALCINED.get(),RitualContent.SALT.get(),RitualContent.EARTH.get());
            int cell=width/5, top=45, ch=(height-top-20)/2;
            for(int i=0;i<items.size();i++){
                int px=(i%5)*cell,py=top+(i/5)*ch;g.fill(px+4,py,px+cell-4,py+ch-6,0xff27212c);
                var lines=font.split(new ItemStack(items.get(i)).getHoverName(),cell-14);
                for(int j=0;j<lines.size();j++)g.drawCenteredString(font,lines.get(j),px+cell/2,py+ch-35+j*9,0xffe5d9c8);
                g.pose().pushPose();g.pose().translate(px+cell/2f,py+ch*.43f,180);g.pose().scale(110,-110,110);
                g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(15));g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(152));
                com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
                Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(items.get(i)),ItemDisplayContext.FIXED,15728880,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,g.pose(),g.bufferSource(),Minecraft.getInstance().level,0);
                g.flush();g.pose().popPose();
            }
        }
    }

}
