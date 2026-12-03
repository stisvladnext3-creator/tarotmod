package com.arcanatarot.client;
import com.arcanatarot.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.*;

/** Attachment is synchronized to tracking players, including players who join later. */
public final class VoodooBeltLayer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    public VoodooBeltLayer(RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> parent){super(parent);}
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,float swing,float amount,float partial,float age,float yaw,float pitch){
        ItemStack doll=player.getData(ArcanaTarot.VOODOO_SLOT);
        if(!(doll.getItem() instanceof VoodooDollItem)||player.isInvisible()||player.isSpectator())return;
        pose.pushPose();getParentModel().body.translateAndRotate(pose);
        pose.translate(-.22,.79,-.21);pose.mulPose(Axis.ZP.rotationDegrees(180));pose.mulPose(Axis.YP.rotationDegrees(180));pose.scale(.38f,.38f,.38f);
        Minecraft.getInstance().getItemRenderer().renderStatic(doll,ItemDisplayContext.FIXED,light,OverlayTexture.NO_OVERLAY,pose,buffers,player.level(),player.getId());
        pose.popPose();
    }
}
