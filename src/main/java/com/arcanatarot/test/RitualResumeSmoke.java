package com.arcanatarot.test;
import com.arcanatarot.*;
import net.minecraft.client.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;
/** Rejoin the world in a fresh JVM. Does not start, reset or accelerate the ritual. */
@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class RitualResumeSmoke {
    private static int ticks,stage;private static volatile boolean checked;private static volatile Throwable failure;
    private static void check(boolean b,String s){if(!b)throw new IllegalStateException(s);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(!Boolean.getBoolean("arcanatarot.resumeSmoke"))return;Minecraft mc=Minecraft.getInstance();ticks++;
        try{
            if(failure!=null)throw new IllegalStateException("Resume verification",failure);
            if(ticks>2400)throw new IllegalStateException("Resume timed out, screen="+mc.screen+", phase="+SolsticeClientState.phase);
            if(stage==0&&mc.player!=null&&mc.getSingleplayerServer()!=null&&SolsticeClientState.phase==SolsticeData.DAY){
                check(SolsticeClientState.remaining>68000&&SolsticeClientState.remaining<70000,"Login synchronizes saved 70-hour phase");var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                    try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var l=p.serverLevel();var state=SolsticeData.get(l);Path file=p.server.getWorldPath(LevelResource.ROOT).resolve("data/"+SolsticeData.KEY+".dat");int saved=NbtIo.readCompressed(file,NbtAccounter.unlimitedHeap()).getCompound("data").getInt("Remaining");
                        check(state.phase()==2&&state.remaining()<=saved&&state.remaining()>saved-160,"Offline time does not spend the saved ritual; no restart at 70,000");check(l.getDayTime()%24000==6000,"Midday survives a fresh server and client");System.out.println("RITUAL_RESUME_SERVER_SUCCESS: saved="+saved+", resumed="+state.remaining());checked=true;
                    }catch(Throwable t){failure=t;}
                });stage=1;ticks=0;mc.player.setXRot(18);
            }else if(stage==1&&ticks>30&&checked){
                Screenshot.grab(mc.gameDirectory,"qa-130-resume-day.png",mc.getMainRenderTarget(),c->{});System.out.println("RITUAL_RESUME_SUCCESS: fresh JVM, saved phase, login sync, remaining duration and locked midday verified");mc.stop();stage=2;
            }
        }catch(Throwable t){System.out.println("RITUAL_RESUME_FAILURE "+t);t.printStackTrace();mc.stop();stage=99;}
    }
}
