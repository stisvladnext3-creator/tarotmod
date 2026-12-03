package com.arcanatarot.client;

import com.arcanatarot.ArcanaTarot;
import com.arcanatarot.RitualContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** Draw the actual skin and sleeve at a model-space grip point. Vanilla keeps
 * rendering the item and handling use, equip and attacks; no hand is cancelled. */
@EventBusSubscriber(modid=ArcanaTarot.ID,value=Dist.CLIENT)
public final class ArcanaHands {
    @SubscribeEvent public static void hand(RenderHandEvent event){
        var mc=Minecraft.getInstance();var player=mc.player;var stack=event.getItemStack();
        if(player==null||player.isInvisible()||player.isSpectator()||stack.isEmpty()
            ||!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(ArcanaTarot.ID))return;
        if(!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer))return;
        HumanoidArm side=event.getHand()==InteractionHand.MAIN_HAND?player.getMainArm():player.getMainArm().getOpposite();
        boolean left=side==HumanoidArm.LEFT;float sign=left?-1:1,swing=event.getSwingProgress(),equip=event.getEquipProgress();
        float root=Mth.sqrt(swing),wave=Mth.sin(root*Mth.PI);
        // Ordinary-item transforms from ItemInHandRenderer, including the actual
        // baked model's selected hand perspective and left-hand mirror.
        PoseStack item=new PoseStack();
        item.translate(sign*(-.4F*wave+.56F),.2F*Mth.sin(root*Mth.TWO_PI)-.52F-.6F*equip,-.2F*Mth.sin(swing*Mth.PI)-.72F);
        item.mulPose(Axis.YP.rotationDegrees(sign*(45-20*Mth.sin(swing*swing*Mth.PI))));
        item.mulPose(Axis.ZP.rotationDegrees(sign*(-20*wave)));
        item.mulPose(Axis.XP.rotationDegrees(-80*wave));item.mulPose(Axis.YP.rotationDegrees(sign*-45));
        var context=left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        mc.getItemRenderer().getModel(stack,mc.level,player,0).applyTransform(context,item,left);
        item.translate(-.5,-.5,-.5);Vector3f grip=grip(stack,left);item.last().pose().transformPosition(grip);
        boolean slim=player.getSkin().model()==PlayerSkin.Model.SLIM;
        Vector3f tip=new Vector3f(sign*(slim?-5.5F:-6F)/16F,12F/16F,0);
        var pose=event.getPoseStack();pose.pushPose();
        try{
            // Put the wrist at the grip. The forearm recedes towards the lower
            // outside corner, leaving narrow objects (in particular blood in
            // the syringe) visible on the inside of the hand.
            pose.translate(grip.x,grip.y,grip.z-.035F);
            pose.mulPose(Axis.ZP.rotationDegrees(sign*32));
            pose.mulPose(Axis.XP.rotationDegrees(-22));
            pose.mulPose(Axis.YP.rotationDegrees(sign*-18));
            pose.scale(.78F,.78F,.78F);pose.translate(-tip.x,-tip.y,-tip.z);
            if(ClientHooks.renderSpecificFirstPersonArm(pose,event.getMultiBufferSource(),event.getPackedLight(),player,side))return;
            var model=renderer.getModel();ModelPart part=left?model.leftArm:model.rightArm,sleeve=left?model.leftSleeve:model.rightSleeve;
            var buffer=event.getMultiBufferSource().getBuffer(RenderType.entitySolid(player.getSkin().texture()));
            renderPart(part,pose,buffer,event.getPackedLight(),sign);
            if(player.isModelPartShown(left?PlayerModelPart.LEFT_SLEEVE:PlayerModelPart.RIGHT_SLEEVE))renderPart(sleeve,pose,event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkin().texture())),event.getPackedLight(),sign);
        }finally{pose.popPose();}
    }
    private static void renderPart(ModelPart part,PoseStack pose,com.mojang.blaze3d.vertex.VertexConsumer buffer,int light,float sign){
        var previous=part.storePose();boolean visible=part.visible;
        try{
            part.setPos(sign*-5,2,0);part.setRotation(0,0,0);part.visible=true;
            part.render(pose,buffer,light,OverlayTexture.NO_OVERLAY);
        }finally{part.loadPose(previous);part.visible=visible;}
    }
    private static Vector3f grip(ItemStack s,boolean left){
        // OBJ perspectives keep their readable face rather than mirroring the
        // mesh, so the opposite hand must take the opposite finger ring/edge.
        if(s.is(RitualContent.SYRINGE.get())||s.is(RitualContent.BLOOD.get()))return new Vector3f((left?11.5F:4.5F)/16,11.3F/16,8F/16);
        if(s.is(RitualContent.EARTH_SCROLL.get())||s.is(RitualContent.SALT_SCROLL.get()))return new Vector3f((left?12.2F:3.8F)/16,3.4F/16,9F/16);
        if(s.is(RitualContent.CARCASS.get()))return new Vector3f(.5F,15.5F/16,.5F);
        if(s.is(RitualContent.KNIFE.get()))return new Vector3f(.26F,.22F,.5F);
        if(s.is(RitualContent.ROCK_SALT.get())||s.is(RitualContent.EARTH.get())||s.is(RitualContent.MIXTURE.get())||s.is(RitualContent.CALCINED.get())||s.is(RitualContent.SALT.get()))return new Vector3f(.5F,3.7F/16,9F/16);
        return new Vector3f(.5F,.18F,.5F);
    }
    private ArcanaHands(){}
}
