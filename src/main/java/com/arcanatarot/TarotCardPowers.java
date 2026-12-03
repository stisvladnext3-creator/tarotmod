package com.arcanatarot;

import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Limited activated cards and hostile projectile effects; existing passive bonuses are unchanged. */
public final class TarotCardPowers {
    public record Ability(int cooldownSeconds,String detail) {}
    public static final Map<String,Ability> ACTIVE=Map.ofEntries(
        Map.entry("fool",new Ability(120,"slow_falling")),
        Map.entry("magician",new Ability(180,"haste")),
        Map.entry("hermit",new Ability(180,"night_vision")),
        Map.entry("chariot",new Ability(160,"speed")),
        Map.entry("strength",new Ability(180,"strength")),
        Map.entry("temperance",new Ability(240,"absorption")),
        Map.entry("tower",new Ability(240,"resistance")),
        Map.entry("star",new Ability(240,"regeneration")),
        Map.entry("moon",new Ability(240,"invisibility")),
        Map.entry("sun",new Ability(210,"fire_resistance")),
        Map.entry("ace_of_cups",new Ability(120,"water_breathing")),
        Map.entry("two_of_wands",new Ability(120,"jump"))
    );
    public static final Map<String,Ability> THROWN=Map.ofEntries(
        Map.entry("death",new Ability(45,"wither")),
        Map.entry("devil",new Ability(35,"weakness")),
        Map.entry("justice",new Ability(30,"glowing")),
        Map.entry("tower",new Ability(45,"slowness")),
        Map.entry("five_of_swords",new Ability(30,"weakness")),
        Map.entry("seven_of_swords",new Ability(45,"blindness")),
        Map.entry("ace_of_swords",new Ability(25,"slowness")),
        Map.entry("nine_of_swords",new Ability(45,"poison"))
    );
    private static final String COOLDOWNS="arcanatarot_card_cooldowns";
    /** Additional shared lock limits rapid rotation through a bag of ability cards. */
    public static boolean use(ServerPlayer player,ItemStack card,String id,boolean throwCard){
        Ability ability=(throwCard?THROWN:ACTIVE).get(id);
        if(ability==null)return false;
        long now=player.server.overworld().getGameTime();
        CompoundTag memory=player.getPersistentData().getCompound(COOLDOWNS);
        String key=(throwCard?"throw_":"activate_")+id;
        long ready=Math.max(memory.getLong(key),player.getPersistentData().getLong("arcanatarot_next_card"));
        if(ready>now){
            player.displayClientMessage(Component.translatable("message.arcanatarot.card_cooldown",(ready-now+19)/20),true);
            return true;
        }
        if(throwCard){
            ThrownTarotCard projectile=new ThrownTarotCard(player.level(),player);
            projectile.setItem(new ItemStack(card.getItem()));
            // Cards travel on a level, straight trajectory instead of the snowball arc.
            var direction=player.getLookAngle();
            projectile.shoot(direction.x,direction.y,direction.z,2.4F,0.0F);
            player.level().addFreshEntity(projectile);
            player.level().playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.TRIDENT_THROW.value(),net.minecraft.sounds.SoundSource.PLAYERS,.65F,1.6F);
        } else {
            applyPositive(player,id);
            ((ServerLevel)player.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,
                player.getX(),player.getY()+1,player.getZ(),15,.35,.6,.35,.04);
            player.level().playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,net.minecraft.sounds.SoundSource.PLAYERS,.7f,1.2f);
        }
        memory.putLong(key,now+ability.cooldownSeconds()*20L);
        player.getPersistentData().put(COOLDOWNS,memory);
        player.getPersistentData().putLong("arcanatarot_next_card",now+(throwCard?20:60));
        player.displayClientMessage(Component.translatable(throwCard?"message.arcanatarot.thrown":"message.arcanatarot.activated",
            Component.translatable("item.arcanatarot."+id)),true);
        return true;
    }
    public static void applyPositive(ServerPlayer player,String id){
        switch(id){
            case "fool"->effect(player,MobEffects.SLOW_FALLING,40,0);
            case "magician"->effect(player,MobEffects.DIG_SPEED,50,0);
            case "hermit"->effect(player,MobEffects.NIGHT_VISION,90,0);
            case "chariot"->effect(player,MobEffects.MOVEMENT_SPEED,20,1);
            case "strength"->effect(player,MobEffects.DAMAGE_BOOST,15,0);
            case "temperance"->effect(player,MobEffects.ABSORPTION,60,0);
            case "tower"->effect(player,MobEffects.DAMAGE_RESISTANCE,20,0);
            case "star"->effect(player,MobEffects.REGENERATION,12,0);
            case "moon"->effect(player,MobEffects.INVISIBILITY,12,0);
            case "sun"->effect(player,MobEffects.FIRE_RESISTANCE,35,0);
            case "ace_of_cups"->effect(player,MobEffects.WATER_BREATHING,60,0);
            case "two_of_wands"->effect(player,MobEffects.JUMP,40,0);
            default->throw new IllegalArgumentException("Not an active card: "+id);
        }
    }
    private static void effect(LivingEntity target,net.minecraft.core.Holder<MobEffect> type,int seconds,int amplifier){
        target.addEffect(new MobEffectInstance(type,seconds*20,amplifier));
    }
    public static void applyNegative(LivingEntity target,String cardId){
        switch(cardId){
            case "death"->effect(target,MobEffects.WITHER,4,0);
            case "devil","five_of_swords"->effect(target,MobEffects.WEAKNESS,14,0);
            case "justice"->effect(target,MobEffects.GLOWING,20,0);
            case "tower"->effect(target,MobEffects.MOVEMENT_SLOWDOWN,8,1);
            case "seven_of_swords"->effect(target,MobEffects.BLINDNESS,4,0);
            case "ace_of_swords"->effect(target,MobEffects.MOVEMENT_SLOWDOWN,9,0);
            case "nine_of_swords"->effect(target,MobEffects.POISON,5,0);
        }
    }
    private TarotCardPowers(){}
}
