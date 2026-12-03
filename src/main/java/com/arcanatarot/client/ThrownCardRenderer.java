package com.arcanatarot.client;

import com.arcanatarot.ThrownTarotCard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** A spinning physical card, oriented in the world rather than facing the camera. */
public final class ThrownCardRenderer extends EntityRenderer<ThrownTarotCard> {
    public ThrownCardRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public void render(ThrownTarotCard card,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((card.tickCount+partial)*55.0f));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(.8f,.8f,.8f);
        Minecraft.getInstance().getItemRenderer().renderStatic(card.getItem(),ItemDisplayContext.FIXED,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,pose,buffers,card.level(),card.getId());
        pose.popPose();
        super.render(card,yaw,partial,pose,buffers,light);
    }
    @Override public ResourceLocation getTextureLocation(ThrownTarotCard card){return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;}
}
