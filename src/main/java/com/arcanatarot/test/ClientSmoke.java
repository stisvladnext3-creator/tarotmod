package com.arcanatarot.test;
import com.arcanatarot.*;
import com.arcanatarot.client.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class ClientSmoke {
    private static int stage,ticks,total;
    private static volatile Throwable serverFailure;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void trace(String s){try{java.nio.file.Files.writeString(Minecraft.getInstance().gameDirectory.toPath().resolve("arcana-qa-status.txt"),s+"\n",java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.APPEND);}catch(java.io.IOException e){throw new RuntimeException(e);}}
    private static void next(int s){stage=s;ticks=0;trace("STAGE "+s);System.out.println("ARCANA_QA_STAGE "+s);}
    private static void capture(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),c->System.out.println("ARCANA_SCREENSHOT "+name));}
    private static void button(net.minecraft.client.gui.screens.Screen screen,String key){screen.children().stream().filter(c->c instanceof Button).map(c->(Button)c).filter(b->b.getMessage().getString().equals(Component.translatable(key).getString())).findFirst().orElseThrow().onPress();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("arcanatarot.clientSmoke"))return;
        Minecraft mc=Minecraft.getInstance();ticks++;total++;
        try {
            if(serverFailure!=null)throw new IllegalStateException("Server-side QA setup failed",serverFailure);
            if(total>3600)throw new IllegalStateException("QA timeout, stage="+stage+", screen="+mc.screen);
            if(stage==0&&mc.player!=null&&mc.getSingleplayerServer()!=null){
                var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                    try{
                        var player=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=player.serverLevel();
                        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,level.getServer());level.setDayTime(6000);
                        for(int x=-6;x<=6;x++)for(int z=-7;z<=7;z++)level.setBlock(new BlockPos(x,64,z),Blocks.DARK_OAK_PLANKS.defaultBlockState(),3);
                        player.setGameMode(GameType.SURVIVAL);player.getInventory().clearContent();player.setHealth(20);player.experienceLevel=10;
                        player.getPersistentData().remove("arcanatarot_next_divination");
                        player.teleportTo(level,.5,65,-4.5,0,18);
                        for(int x:new int[]{-2,0,2})level.setBlock(new BlockPos(x,65,0),ArcanaTarot.TAROT_TABLE.get().defaultBlockState(),3);
                        ItemStack deck=new ItemStack(ArcanaTarot.DECK.get());for(String id:ArcanaTarot.CARD_IDS)DeckState.add(deck,id);
                        DeckState.toggle(deck,"fool");DeckState.toggle(deck,"strength");
                        player.getInventory().setItem(0,deck);player.getInventory().selected=0;player.inventoryMenu.broadcastChanges();
                    }catch(Throwable e){serverFailure=e;}
                });next(1);
            }else if(stage==1&&ticks>40&&mc.player.getMainHandItem().is(ArcanaTarot.DECK.get())&&mc.screen==null){
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);next(2);
            }else if(stage==2&&ticks>30&&mc.screen instanceof DeckScreen screen&&DeckState.count(screen.getMenu().deck())==78){
                capture(mc,"qa-album-major.png");button(screen,"suit.arcanatarot.wands");next(3);
            }else if(stage==3&&ticks>20&&mc.screen instanceof DeckScreen screen){
                capture(mc,"qa-album-wands.png");screen.mouseClicked((screen.width-312)/2.0+25,(screen.height-230)/2.0+70,0);next(4);
            }else if(stage==4&&ticks>20&&mc.screen instanceof DeckScreen screen&&DeckState.active(screen.getMenu().deck()).contains("ace_of_wands")){
                screen.mouseClicked((screen.width-312)/2.0+25,(screen.height-230)/2.0+70,1);next(5);
            }else if(stage==5&&ticks>20&&mc.screen instanceof DeckScreen screen&&DeckState.count(screen.getMenu().deck())==77){
                check(!DeckState.active(screen.getMenu().deck()).contains("ace_of_wands"),"Extracted card must stop being active");button(screen,"gui.arcanatarot.absorb");next(6);
            }else if(stage==6&&ticks>20&&mc.screen instanceof DeckScreen screen&&DeckState.count(screen.getMenu().deck())==78){
                System.out.println("ARCANA_ALBUM_SUCCESS: real menu buttons select, extract, return and synchronize cards");mc.player.closeContainer();
                var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                    try{
                        var player=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=player.serverLevel();
                        var table=(TarotTableEntity)level.getBlockEntity(new BlockPos(0,65,0));
                        table.setItem(0,player.getInventory().removeItemNoUpdate(0));table.setItem(1,new ItemStack(Items.AMETHYST_SHARD,20));table.setItem(2,new ItemStack(Items.PAPER,10));table.setItem(3,new ItemStack(Items.ENDER_EYE));
                        player.openMenu(table);
                    }catch(Throwable e){serverFailure=e;}
                });next(7);
            }else if(stage==7&&ticks>30&&mc.screen instanceof TarotTableScreen screen&&screen.getMenu().getSlot(0).hasItem()){
                capture(mc,"qa-tarot-table-menu.png");button(screen,"gui.arcanatarot.start");next(8);
            }else if(stage==8&&ticks>100&&mc.screen instanceof TarotTableScreen screen&&screen.getMenu().data.get(3)==2){
                check(screen.getMenu().getSlot(1).getItem().getCount()==17&&mc.player.experienceLevel==9,"Real server reading must charge exactly 3 shards and 1 XP level");
                capture(mc,"qa-reading-result.png");mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId,4,0,ClickType.QUICK_MOVE,mc.player);next(9);
            }else if(stage==9&&ticks>30&&mc.screen instanceof TarotTableScreen screen&&!screen.getMenu().getSlot(4).hasItem()){
                System.out.println("ARCANA_TABLE_SUCCESS: real server reading, payment, output-slot delivery and shift-click collection");
                if(ModList.get().isLoaded("jei")){if(JeiProbe.ready()){JeiProbe.verifyAndShow();next(10);}}
                else{mc.player.closeContainer();next(11);}
            }else if(stage==10&&ticks>30){capture(mc,"qa-jei-spreads.png");mc.player.closeContainer();mc.setScreen(null);next(11);
            }else if(stage==11&&ticks>35&&mc.screen==null){
                mc.options.hideGui=true;mc.player.setYRot(0);mc.player.setXRot(18);next(12);
            }else if(stage==12&&ticks>30){
                var missing=net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation();
                for(var id:java.util.List.of(ArcanaTarot.id("block/table_cloth"),ArcanaTarot.id("cards/back"),net.minecraft.resources.ResourceLocation.parse("minecraft:entity/skeleton/skeleton"),ArcanaTarot.id("item/fool")))
                    check(!mc.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(id).contents().name().equals(missing),"Missing stitched sprite: "+id);
                capture(mc,"qa-tarot-table-world.png");trace("SUCCESS: album, table, 78 cards, model textures and optional JEI");System.out.println("ARCANA_CLIENT_SMOKE_SUCCESS: album, table, 78 cards, model textures and optional JEI");next(13);
            }else if(stage==13&&ticks>30)mc.stop();
        }catch(Throwable e){trace("FAILED: "+e);e.printStackTrace();System.out.println("ARCANA_CLIENT_SMOKE_FAILED");mc.stop();}
    }
}
