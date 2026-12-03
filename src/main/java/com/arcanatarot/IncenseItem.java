package com.arcanatarot;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import java.util.*;

/** Fuel and ignition counters live on the item and survive moving it into a holder. */
public final class IncenseItem extends Item {
    public static final int FUEL=3600, IGNITIONS=3;
    public static final Set<Holder<MobEffect>> ALLOWED=Set.of(MobEffects.MOVEMENT_SPEED,MobEffects.DAMAGE_BOOST,
        MobEffects.REGENERATION,MobEffects.FIRE_RESISTANCE,MobEffects.WATER_BREATHING,MobEffects.NIGHT_VISION,
        MobEffects.INVISIBILITY,MobEffects.SLOW_FALLING,MobEffects.JUMP,MobEffects.LUCK);
    public IncenseItem(Properties p){super(p);}
    public static Holder<MobEffect> effect(ItemStack s){
        PotionContents c=s.getOrDefault(DataComponents.POTION_CONTENTS,PotionContents.EMPTY);
        Holder<MobEffect> chosen=null;
        for(MobEffectInstance e:c.getAllEffects()){
            if(!ALLOWED.contains(e.getEffect())||chosen!=null&&!chosen.equals(e.getEffect()))return null;
            chosen=e.getEffect();
        }
        return chosen;
    }
    public static boolean lit(ItemStack s){return s.is(ArcanaTarot.INCENSE.get())&&DeckState.read(s).getBoolean("incense_lit");}
    public static int spent(ItemStack s){return Math.max(s.getDamageValue(),DeckState.read(s).getInt("incense_burned"));}
    public static int lights(ItemStack s){return DeckState.read(s).getInt("incense_lights");}
    public static void snuff(ItemStack s){if(!s.isEmpty()){CompoundTag t=DeckState.read(s);t.putBoolean("incense_lit",false);DeckState.write(s,t);}}
    public static boolean ignite(ItemStack s){
        if(!s.is(ArcanaTarot.INCENSE.get())||lit(s)||effect(s)==null||spent(s)>=FUEL||lights(s)>=IGNITIONS)return false;
        CompoundTag t=DeckState.read(s);t.putBoolean("incense_lit",true);t.putInt("incense_lights",lights(s)+1);DeckState.write(s,t);return true;
    }
    public static void aura(ServerLevel level,Vec3 center,double radius,Holder<MobEffect> effect){
        if(effect==null)return;
        for(Player p:level.getEntitiesOfClass(Player.class,new AABB(center,center).inflate(radius),p->p.isAlive()&&!p.isSpectator()&&p.distanceToSqr(center)<=radius*radius)){
            MobEffectInstance old=p.getEffect(effect);
            int threshold=effect.equals(MobEffects.NIGHT_VISION)?220:40;
            // Do not refresh Regeneration every second: that would accelerate its healing tick.
            if(old==null||old.getAmplifier()<0||old.getAmplifier()==0&&old.getDuration()<threshold)
                p.addEffect(new MobEffectInstance(effect,effect.equals(MobEffects.NIGHT_VISION)?240:effect.equals(MobEffects.REGENERATION)&&old!=null?100+Math.max(0,old.getDuration()):100,0,true,true,true));
        }
    }
    public static boolean burn(ItemStack s){
        if(!lit(s))return false;
        int used=Math.min(FUEL,spent(s)+1);s.setDamageValue(used);
        CompoundTag data=DeckState.read(s);data.putInt("incense_burned",used);DeckState.write(s,data);
        if(spent(s)>=FUEL){s.shrink(1);return false;}return true;
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity entity,int slot,boolean selected){
        if(level.isClientSide||!lit(stack)||!(entity instanceof Player p))return;
        if(p.getMainHandItem()!=stack&&p.getOffhandItem()!=stack||p.isInWaterOrBubble()){snuff(stack);return;}
        if(!burn(stack))return;
        ServerLevel server=(ServerLevel)level;
        if(p.tickCount%20==0)aura(server,p.position().add(0,1,0),6,effect(stack));
        if(p.tickCount%8==0)server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,p.getX()+.25,p.getY()+1.1,p.getZ(),1,.04,.03,.04,.01);
    }
    @Override public boolean onEntityItemUpdate(ItemStack s,net.minecraft.world.entity.item.ItemEntity e){
        if(!e.level().isClientSide&&lit(s)){ItemStack extinguished=s.copy();snuff(extinguished);e.setItem(extinguished);}return false;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        ItemStack s=p.getItemInHand(hand);
        if(level.isClientSide)return InteractionResultHolder.success(s);
        if(lit(s)){snuff(s);p.displayClientMessage(Component.translatable("message.arcanatarot.incense_out"),true);return InteractionResultHolder.consume(s);}
        ItemStack flint=p.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
        if(!flint.is(Items.FLINT_AND_STEEL)){p.displayClientMessage(Component.translatable("message.arcanatarot.incense_flint"),true);return InteractionResultHolder.fail(s);}
        if(!ignite(s)){p.displayClientMessage(Component.translatable("message.arcanatarot.incense_spent"),true);return InteractionResultHolder.fail(s);}
        if(!p.getAbilities().instabuild)flint.hurtAndBreak(1,p,LivingEntity.getSlotForHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND));
        level.playSound(null,p.blockPosition(),SoundEvents.FLINTANDSTEEL_USE,SoundSource.PLAYERS,1,1);
        return InteractionResultHolder.consume(s);
    }
    @Override public InteractionResult useOn(UseOnContext c){
        if(c.getLevel().getBlockEntity(c.getClickedPos()) instanceof IncenseHolderEntity holder){
            if(!c.getLevel().isClientSide)return holder.insert(c.getItemInHand(),c.getPlayer())?InteractionResult.CONSUME:InteractionResult.FAIL;
            return InteractionResult.SUCCESS;
        }return super.useOn(c);
    }
    @Override public Component getName(ItemStack s){var e=effect(s);return e==null?super.getName(s):Component.translatable("item.arcanatarot.incense_effect",e.value().getDisplayName());}
    @Override public boolean isEnchantable(ItemStack s){return false;}
    @Override public boolean isValidRepairItem(ItemStack s,ItemStack material){return false;}
    @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> tip,TooltipFlag flag){
        tip.add(Component.translatable("tooltip.arcanatarot.incense_power").withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("tooltip.arcanatarot.incense_fuel",(FUEL-spent(s)+19)/20,Math.max(0,IGNITIONS-lights(s))).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.arcanatarot.incense_use").withStyle(ChatFormatting.GRAY));
        if(lit(s))tip.add(Component.translatable("tooltip.arcanatarot.incense_lit").withStyle(ChatFormatting.RED));
    }
}
