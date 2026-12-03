package com.arcanatarot;

import com.google.gson.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** A single catalogue drives registration, tooltips, the album and balance. */
public final class CardCatalog {
    public enum Condition {
        ALWAYS, DAY, NIGHT, UNDERGROUND, LOW_HEALTH, HEALTHY, WATER, SPRINTING,
        SNEAKING, NETHER, RAIN, SURFACE, STILL;
        public boolean test(Player p) {
            return switch (this) {
                case ALWAYS -> true;
                case DAY -> p.level().isDay();
                case NIGHT -> !p.level().isDay();
                case UNDERGROUND -> p.getY() < 32;
                case LOW_HEALTH -> p.getHealth() <= p.getMaxHealth() * .5f;
                case HEALTHY -> p.getHealth() >= p.getMaxHealth() * .9f;
                case WATER -> p.isInWaterOrBubble();
                case SPRINTING -> p.isSprinting();
                case SNEAKING -> p.isShiftKeyDown();
                case NETHER -> p.level().dimension() == net.minecraft.world.level.Level.NETHER;
                case RAIN -> p.level().isRainingAt(p.blockPosition());
                case SURFACE -> p.level().canSeeSky(p.blockPosition());
                case STILL -> p.getDeltaMovement().horizontalDistanceSqr() < .001;
            };
        }
    }
    public record Bonus(String stat, double amount, Condition condition) {}
    public record Card(String id, boolean major, String suit, List<Bonus> bonuses) {
        public Component name() { return Component.translatable("item.arcanatarot." + id); }
        public Component description() { return Component.translatable("bonus.arcanatarot." + id); }
    }
    public static final List<Card> ALL = load();
    public static final Map<String, Card> BY_ID;
    static {
        Map<String, Card> map = new LinkedHashMap<>();
        ALL.forEach(c -> { if (map.put(c.id(), c) != null) throw new IllegalStateException("Duplicate tarot card"); });
        BY_ID = Collections.unmodifiableMap(map);
    }
    private static List<Card> load() {
        try (InputStream in = CardCatalog.class.getResourceAsStream("/assets/arcanatarot/cards.json")) {
            if (in == null) throw new IllegalStateException("Missing tarot catalogue");
            JsonArray array = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
            List<Card> cards = new ArrayList<>();
            for (JsonElement element : array) {
                JsonObject obj = element.getAsJsonObject();
                List<Bonus> bonuses = new ArrayList<>();
                for (JsonElement b : obj.getAsJsonArray("bonuses")) {
                    JsonObject bonus = b.getAsJsonObject();
                    bonuses.add(new Bonus(bonus.get("stat").getAsString(), bonus.get("amount").getAsDouble(),
                        Condition.valueOf(bonus.get("condition").getAsString())));
                }
                cards.add(new Card(obj.get("id").getAsString(), obj.get("major").getAsBoolean(),
                    obj.get("suit").getAsString(), List.copyOf(bonuses)));
            }
            if (cards.size() != 78 || cards.stream().filter(Card::major).count() != 22)
                throw new IllegalStateException("A tarot deck must contain 22 major and 56 minor arcana");
            return List.copyOf(cards);
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
    }
    private CardCatalog() {}
}
