package com.arcanatarot;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Timed, non-permanent rituals: paid once on the table after a successful cast. */
public final class TarotRituals {
    public static void apply(ServerPlayer player,int mode){
        switch(mode){
            case 5 -> { // Star: exploration, 3 minutes
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,3600,0));
                player.addEffect(new MobEffectInstance(MobEffects.LUCK,2400,0));
            }
            case 6 -> { // Sun: a short combat blessing, not permanent immunity
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,1800,0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,900,0));
            }
            case 7 -> { // Moon: protection and safe escape
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,1200,0));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,1800,0));
            }
            case 8 -> { // Wheel of fortune: a working/exploration bonus
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,2400,0));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED,1800,0));
            }
            default -> throw new IllegalArgumentException("Not a ritual: "+mode);
        }
    }
    private TarotRituals(){}
}
