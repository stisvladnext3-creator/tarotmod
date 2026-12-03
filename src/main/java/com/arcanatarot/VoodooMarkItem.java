package com.arcanatarot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;

public final class VoodooMarkItem extends Item {
    public VoodooMarkItem(Properties p){super(p);}
    @Override public InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,Player p,InteractionHand hand){
        ItemStack s=p.getItemInHand(hand);
        if(level.isClientSide)return InteractionResultHolder.success(s);
        var eye=p.getEyePosition();var end=eye.add(p.getViewVector(1).scale(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE)));
        var block=level.clip(new net.minecraft.world.level.ClipContext(eye,end,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p));
        if(block.getType()!=net.minecraft.world.phys.HitResult.Type.MISS)end=block.getLocation();
        var hit=net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p,eye,end,p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),e->(e instanceof Mob||e instanceof net.minecraft.world.entity.boss.EnderDragonPart)&&e.isPickable(),eye.distanceToSqr(end));
        Mob target=hit==null?null:hit.getEntity() instanceof net.minecraft.world.entity.boss.EnderDragonPart part?part.parentMob:hit.getEntity() instanceof Mob mob?mob:null;
        if(target!=null&&interactLivingEntity(s,p,target,hand).consumesAction())return InteractionResultHolder.consume(s);
        return InteractionResultHolder.pass(s);
    }
    @Override public InteractionResult interactLivingEntity(ItemStack stack,Player p,LivingEntity target,InteractionHand hand){
        if(!(target instanceof Mob)||!target.isAlive())return InteractionResult.PASS;
        String id=BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
        if(!VoodooCatalog.BY_MOB.containsKey(id)||!BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getNamespace().equals("minecraft"))return InteractionResult.PASS;
        if(p.level().isClientSide)return InteractionResult.SUCCESS;
        if(p.getCooldowns().isOnCooldown(this))return InteractionResult.FAIL;
        ItemStack mark=new ItemStack(ArcanaTarot.MOB_MARKS.get(id).get());
        if(!p.getAbilities().instabuild)stack.shrink(1);
        if(!p.getInventory().add(mark))p.drop(mark,false);
        p.getCooldowns().addCooldown(this,40);
        p.displayClientMessage(Component.translatable("message.arcanatarot.mark",VoodooCatalog.BY_MOB.get(id).mobName()),true);
        p.inventoryMenu.broadcastChanges();return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> t,TooltipFlag f){t.add(Component.translatable("tooltip.arcanatarot.blank_mark_symbol").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));t.add(Component.translatable("tooltip.arcanatarot.blank_mark"));}
}
