package com.arcanatarot.client;
import com.arcanatarot.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
/** An actual sky dome: terrain, hands, GUI and other dimensions keep their normal colours. */
@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class SolsticeSky {
    private static boolean overworld(){Minecraft mc=Minecraft.getInstance();return mc.level!=null&&mc.level.dimension().equals(Level.OVERWORLD);}
    private static float strength(){return Math.min(1,Math.min(SolsticeClientState.remaining/100f,(SolsticeData.BLOOD_TICKS-SolsticeClientState.remaining)/100f));}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){SolsticeClientState.clear();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){if(overworld()&&!Minecraft.getInstance().isPaused()&&SolsticeClientState.remaining>0)SolsticeClientState.remaining--;}
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e){
        if(!overworld()||SolsticeClientState.phase!=SolsticeData.BLOOD)return;float a=.75f*strength();
        double wave=Math.sin(Minecraft.getInstance().level.getGameTime()*.018);
        e.setRed(e.getRed()*(1-a)+(.45f+(float)wave*.08f)*a);e.setGreen(e.getGreen()*(1-a)+.025f*a);e.setBlue(e.getBlue()*(1-a)+.09f*a);
    }
    @SubscribeEvent public static void sky(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_SKY||!overworld()||SolsticeClientState.phase!=SolsticeData.BLOOD||e.getCamera().getFluidInCamera()!=FogType.NONE)return;
        float a=strength();if(a<=0)return;
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.disableDepthTest();RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);RenderSystem.setShaderColor(1,1,1,1);
        BufferBuilder b=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);Matrix4f matrix=e.getModelViewMatrix();double time=Minecraft.getInstance().level.getGameTime()*.012;
        for(int j=0;j<12;j++)for(int i=0;i<48;i++){
            vertex(b,matrix,i,j,time,a);vertex(b,matrix,i+1,j,time,a);vertex(b,matrix,i+1,j+1,time,a);vertex(b,matrix,i,j+1,time,a);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());RenderSystem.depthMask(true);RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.setShaderColor(1,1,1,1);
    }
    private static void vertex(BufferBuilder b,Matrix4f matrix,int i,int j,double t,float a){
        double angle=i*Math.PI*2/48,lat=-Math.PI/2+j*Math.PI/12;float x=(float)(Math.cos(angle)*Math.cos(lat)*100),y=(float)(Math.sin(lat)*100),z=(float)(Math.sin(angle)*Math.cos(lat)*100);
        float pulse=(float)(.5+.5*Math.sin(angle*3+lat*4+t)),r=.30f+.38f*pulse,g=.014f+.025f*pulse,blue=.055f+.12f*(1-pulse);
        b.addVertex(matrix,x,y,z).setColor(r,g,blue,.94f*a);
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post e){
        Minecraft mc=Minecraft.getInstance();if(!overworld()||SolsticeClientState.phase==0||mc.options.hideGui)return;
        int ticks=SolsticeClientState.remaining;Component line=SolsticeClientState.phase==1?Component.translatable("gui.arcanatarot.blood_timer",ticks/1200,(ticks/20)%60):Component.translatable("gui.arcanatarot.day_timer",ticks/1000,(ticks%1000)*60/1000);
        var g=e.getGuiGraphics();int w=mc.font.width(line);g.fill(6,6,w+18,23,0xa0220c19);g.drawString(mc.font,line,12,11,SolsticeClientState.phase==1?0xffeb8c91:0xffefd397,false);
    }
}
