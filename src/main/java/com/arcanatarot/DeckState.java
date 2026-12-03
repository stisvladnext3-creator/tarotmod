package com.arcanatarot;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import java.util.*;

/** Collection flags keep compatibility with the source prototype. */
public final class DeckState {
    public static final int MAX_ACTIVE = 3;
    public static CompoundTag read(ItemStack deck) {
        CustomData data = deck.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }
    public static void write(ItemStack deck, CompoundTag tag) { deck.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); }
    public static boolean contains(ItemStack deck, String id) {
        return CardCatalog.BY_ID.containsKey(id) && read(deck).getBoolean("card_" + id);
    }
    public static int count(ItemStack deck) {
        CompoundTag tag = read(deck);
        return (int) CardCatalog.ALL.stream().filter(c -> tag.getBoolean("card_" + c.id())).count();
    }
    public static boolean add(ItemStack deck, String id) {
        if (!CardCatalog.BY_ID.containsKey(id) || contains(deck, id)) return false;
        CompoundTag tag = read(deck); tag.putBoolean("card_" + id, true); write(deck, tag);
        if (active(deck).isEmpty()) toggle(deck, id);
        return true;
    }
    public static List<String> active(ItemStack deck) {
        CompoundTag tag = read(deck);
        List<String> list = new ArrayList<>();
        ListTag raw = tag.getList("active_cards", Tag.TAG_STRING);
        // Migrate the one-card selection from v0.1 without resetting the collection.
        if (!tag.contains("active_cards") && !tag.getString("active").isEmpty()) raw.add(StringTag.valueOf(tag.getString("active")));
        int majors = 0;
        for (int i = 0; i < raw.size() && list.size() < MAX_ACTIVE; i++) {
            String id = raw.getString(i);
            if (!contains(deck, id) || list.contains(id)) continue;
            if (CardCatalog.BY_ID.get(id).major() && ++majors > 1) continue;
            list.add(id);
        }
        return List.copyOf(list);
    }
    public static boolean toggle(ItemStack deck, String id) {
        if (!contains(deck, id)) return false;
        List<String> current = new ArrayList<>(active(deck));
        if (!current.remove(id)) {
            if (current.size() >= MAX_ACTIVE) return false;
            if (CardCatalog.BY_ID.get(id).major() && current.stream().anyMatch(c -> CardCatalog.BY_ID.get(c).major())) return false;
            current.add(id);
        }
        ListTag list = new ListTag(); current.forEach(c -> list.add(StringTag.valueOf(c)));
        CompoundTag tag = read(deck); tag.put("active_cards", list); tag.remove("active"); write(deck, tag); return true;
    }
    public static boolean remove(ItemStack deck, String id) {
        if (!contains(deck, id)) return false;
        if (active(deck).contains(id)) toggle(deck, id);
        CompoundTag tag = read(deck); tag.remove("card_" + id); write(deck, tag); return true;
    }
    public static int absorb(ItemStack deck, net.minecraft.world.entity.player.Player player) {
        int added = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack card = player.getInventory().getItem(i);
            if (card.getItem() instanceof TarotCardItem tarot && add(deck, tarot.cardId())) {
                card.shrink(1); added++;
            }
        }
        player.getInventory().setChanged(); return added;
    }
    private DeckState() {}
}
