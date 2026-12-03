package com.arcanatarot;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.*;

public final class TarotBonuses {
    public record Stat(Holder<Attribute> attribute, double cap, boolean percentage, boolean negative) {}
    private static final Map<String, Stat> ATTRIBUTES = Map.ofEntries(
        Map.entry("SPEED", new Stat(Attributes.MOVEMENT_SPEED,.12,true,false)),
        Map.entry("DAMAGE", new Stat(Attributes.ATTACK_DAMAGE,.12,true,false)),
        Map.entry("ATTACK_SPEED", new Stat(Attributes.ATTACK_SPEED,.10,true,false)),
        Map.entry("MINING", new Stat(Attributes.BLOCK_BREAK_SPEED,.15,true,false)),
        Map.entry("ARMOR", new Stat(Attributes.ARMOR,2,false,false)),
        Map.entry("HEALTH", new Stat(Attributes.MAX_HEALTH,2,false,false)),
        Map.entry("TOUGHNESS", new Stat(Attributes.ARMOR_TOUGHNESS,1,false,false)),
        Map.entry("KNOCKBACK", new Stat(Attributes.KNOCKBACK_RESISTANCE,.12,false,false)),
        Map.entry("OXYGEN", new Stat(Attributes.OXYGEN_BONUS,.35,false,false)),
        Map.entry("SWIM", new Stat(Attributes.WATER_MOVEMENT_EFFICIENCY,.20,false,false)),
        Map.entry("FALL", new Stat(Attributes.FALL_DAMAGE_MULTIPLIER,.20,true,true)),
        Map.entry("SAFE_FALL", new Stat(Attributes.SAFE_FALL_DISTANCE,1,false,false)),
        Map.entry("REACH", new Stat(Attributes.BLOCK_INTERACTION_RANGE,.35,false,false)),
        Map.entry("SNEAK", new Stat(Attributes.SNEAKING_SPEED,.08,false,false)),
        Map.entry("FIRE_TIME", new Stat(Attributes.BURNING_TIME,.15,true,true)),
        Map.entry("LUCK", new Stat(Attributes.LUCK,.75,false,false)),
        Map.entry("SUBMERGED_MINING", new Stat(Attributes.SUBMERGED_MINING_SPEED,.08,false,false))
    );
    /** Exactly one deck: first occupied hotbar deck, or the offhand if none. */
    public static ItemStack equipped(Player player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ArcanaTarot.DECK.get())) return stack;
        }
        return player.getOffhandItem().is(ArcanaTarot.DECK.get()) ? player.getOffhandItem() : ItemStack.EMPTY;
    }
    public static Map<String, Double> values(Player player) {
        ItemStack deck = equipped(player);
        Map<String, Double> sum = new HashMap<>();
        if (deck.isEmpty() || !player.isAlive() || player.isSpectator()) return sum;
        for (String id : DeckState.active(deck)) {
            for (CardCatalog.Bonus b : CardCatalog.BY_ID.get(id).bonuses()) {
                if (b.condition().test(player)) sum.merge(b.stat(), b.amount(), Double::sum);
            }
        }
        return sum;
    }
    public static void refresh(Player p) {
        Map<String, Double> sums = values(p);
        ATTRIBUTES.forEach((name, stat) -> {
            AttributeInstance instance = p.getAttribute(stat.attribute());
            if (instance == null) return;
            ResourceLocation id = ArcanaTarot.id("card_bonus/" + name.toLowerCase(Locale.ROOT));
            double amount = Math.min(stat.cap(), sums.getOrDefault(name, 0.0)) * (stat.negative() ? -1 : 1);
            AttributeModifier old = instance.getModifier(id);
            if (old != null && Double.compare(old.amount(), amount) == 0) return;
            if (old != null) instance.removeModifier(id);
            if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, amount,
                stat.percentage() ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE));
        });
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 0) refresh(p);
    }
    @SubscribeEvent public static void heal(LivingHealEvent e) {
        if (e.getEntity() instanceof ServerPlayer p)
            e.setAmount(e.getAmount() * (1 + (float)Math.min(.15, values(p).getOrDefault("HEAL",0.0))));
    }
    @SubscribeEvent public static void damage(LivingIncomingDamageEvent e) {
        float amount = e.getAmount();
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().is(DamageTypeTags.IS_PROJECTILE))
            amount *= 1 + (float)Math.min(.12, values(p).getOrDefault("PROJECTILE_DAMAGE",0.0));
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Map<String,Double> values = values(p);
            double reduction = Math.min(.08, values.getOrDefault("PROTECTION",0.0));
            if (e.getSource().is(DamageTypeTags.IS_EXPLOSION)) reduction += Math.min(.12, values.getOrDefault("EXPLOSION_PROTECTION",0.0));
            amount *= 1 - (float)Math.min(.15,reduction);
        }
        e.setAmount(amount);
    }
    @SubscribeEvent public static void experience(PlayerXpEvent.XpChange e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0) return;
        double bonus = e.getAmount() * Math.min(.12, values(p).getOrDefault("XP",0.0));
        // Carry fractional XP so small orbs receive exactly the advertised average bonus.
        double carry = p.getPersistentData().getDouble("arcanatarot_xp_remainder") + bonus;
        int extra = (int)Math.floor(carry);
        p.getPersistentData().putDouble("arcanatarot_xp_remainder",carry-extra);
        e.setAmount(e.getAmount()+extra);
    }
    private TarotBonuses() {}
}
