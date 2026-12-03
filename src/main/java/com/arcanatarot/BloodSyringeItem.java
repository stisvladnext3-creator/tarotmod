package com.arcanatarot;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
/** Blood is an actual consumable with a sixteen-use syringe ledger, never a renewable bottle. */
public final class BloodSyringeItem extends Item {
    public static final int USES=16;
    public static final String NEXT="arcanatarot_next_blood";
    public BloodSyringeItem(Properties p){super(p);}
    public static int draws(ItemStack full){return Math.clamp(full.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("SyringeDraws"),1,USES);}
    public static ItemStack returned(ItemStack full){int n=draws(full);if(n>=USES)return ItemStack.EMPTY;ItemStack s=new ItemStack(RitualContent.SYRINGE.get());s.setDamageValue(n);return s;}
    public static boolean draw(ServerPlayer p,LivingEntity donor,ItemStack empty){
        if(!empty.is(RitualContent.SYRINGE.get())||empty.getDamageValue()>=USES||!p.isAlive()||p.isSpectator()||!donor.isAlive()||donor.level()!=p.level()||p.distanceToSqr(donor)>36||!(donor instanceof Animal||donor instanceof Player))return false;
        long now=p.server.overworld().getGameTime();
        if(p.getPersistentData().getLong(NEXT)>now||donor.getPersistentData().getLong(NEXT)>now){p.displayClientMessage(Component.translatable("message.arcanatarot.blood_cooldown"),true);return false;}
        if(donor instanceof Player other&&other!=p&&(!p.server.isPvpAllowed()||!p.canHarmPlayer(other))){p.displayClientMessage(Component.translatable("message.arcanatarot.blood_pvp"),true);return false;}
        if(donor.getHealth()<=2||donor.isInvulnerable()||donor instanceof Player other&&other.getAbilities().invulnerable){p.displayClientMessage(Component.translatable("message.arcanatarot.blood_weak"),true);return false;}
        // generic damage is deliberate: it does not bypass armour, resistance or PvP protections.
        float before=donor.getHealth();
        if(!donor.hurt(donor==p?donor.damageSources().generic():donor.damageSources().playerAttack(p),2)||donor.getHealth()>=before)return false;
        ItemStack filled=new ItemStack(RitualContent.BLOOD.get());CompoundTag tag=new CompoundTag();tag.putInt("SyringeDraws",empty.getDamageValue()+1);tag.putUUID("Donor",donor.getUUID());filled.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        InteractionHand held=p.getMainHandItem()==empty?InteractionHand.MAIN_HAND:p.getOffhandItem()==empty?InteractionHand.OFF_HAND:null;
        empty.shrink(1);if(held!=null)p.setItemInHand(held,filled);else if(!p.getInventory().add(filled))p.drop(filled,false);
        p.getPersistentData().putLong(NEXT,now+400);donor.getPersistentData().putLong(NEXT,now+400);
        p.level().playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvents.BOTTLE_FILL,net.minecraft.sounds.SoundSource.PLAYERS,.45f,.7f);return true;
    }
    @Override public InteractionResult interactLivingEntity(ItemStack s,Player p,LivingEntity donor,InteractionHand hand){
        if(!(donor instanceof Animal||donor instanceof Player))return InteractionResult.PASS;
        if(p.level().isClientSide)return InteractionResult.SUCCESS;
        return p instanceof ServerPlayer sp&&draw(sp,donor,s)?InteractionResult.CONSUME:InteractionResult.FAIL;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
        if(!p.isShiftKeyDown())return InteractionResultHolder.pass(p.getItemInHand(hand));
        ItemStack s=p.getItemInHand(hand);boolean ok=l.isClientSide||p instanceof ServerPlayer sp&&draw(sp,p,s);
        return ok?InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),l.isClientSide):InteractionResultHolder.fail(p.getItemInHand(hand));
    }
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> t,TooltipFlag f){t.add(Component.translatable("tip.arcanatarot.syringe").withStyle(ChatFormatting.GRAY));t.add(Component.translatable("tip.arcanatarot.syringe_uses",USES-s.getDamageValue()).withStyle(ChatFormatting.DARK_RED));}
}
