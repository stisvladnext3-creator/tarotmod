package com.arcanatarot;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class TarotEvents {
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event) {
        var old=event.getOriginal().getPersistentData();
        var data=event.getEntity().getPersistentData();
        for(String key:old.getAllKeys())if(key.startsWith("arcanatarot_"))data.put(key,old.get(key).copy());
        data.putLong("arcanatarot_next_divination",old.getLong("arcanatarot_next_divination"));
        data.putDouble("arcanatarot_xp_remainder",old.getDouble("arcanatarot_xp_remainder"));
        data.putLong("arcanatarot_next_ritual",old.getLong("arcanatarot_next_ritual"));
        data.putLong("arcanatarot_next_card",old.getLong("arcanatarot_next_card"));
        if(old.contains("arcanatarot_targets_v2"))data.put("arcanatarot_targets_v2",old.getCompound("arcanatarot_targets_v2").copy());
        if(old.contains("arcanatarot_card_cooldowns"))data.put("arcanatarot_card_cooldowns",old.getCompound("arcanatarot_card_cooldowns").copy());
    }
    private TarotEvents() {}
}
