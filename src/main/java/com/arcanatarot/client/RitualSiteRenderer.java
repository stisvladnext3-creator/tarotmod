package com.arcanatarot.client;
import com.arcanatarot.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;
public final class RitualSiteRenderer implements BlockEntityRenderer<RitualSiteEntity> {
    public RitualSiteRenderer(BlockEntityRendererProvider.Context c){}
    @Override public void render(RitualSiteEntity t,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(t.offering().isEmpty())return;
        pose.pushPose();pose.translate(.5,1.79,.5);pose.mulPose(Axis.YP.rotationDegrees(5*(float)Math.sin((t.getLevel().getGameTime()+partial)*.025)));float scale=t.rite()==RitualSiteEntity.Rite.PIG_SOLSTICE||t.rite()==RitualSiteEntity.Rite.COW_HARVEST||t.rite()==RitualSiteEntity.Rite.SHEEP_MOON?1.7f:0.72f;pose.scale(scale,scale,scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(t.offering(),ItemDisplayContext.FIXED,light,overlay,pose,buffers,t.getLevel(),0);pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(RitualSiteEntity t){return true;}
    @Override public int getViewDistance(){return 64;}
}
