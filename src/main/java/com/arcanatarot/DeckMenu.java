package com.arcanatarot;

import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import net.minecraft.network.chat.Component;

public final class DeckMenu extends AbstractContainerMenu {
    private final Player owner;
    private final ItemStack original;
    private final int inventoryIndex;
    private final SimpleContainer display = new SimpleContainer(1);
    public DeckMenu(int id, Inventory inventory) {
        this(id,inventory,ItemStack.EMPTY,-1);
    }
    public DeckMenu(int id, Inventory inventory, ItemStack deck, int index) {
        super(ArcanaTarot.DECK_MENU.get(),id);
        owner=inventory.player; original=deck; inventoryIndex=index;
        display.setItem(0,deck.copy());
        addSlot(new Slot(display,0,-1000,-1000) {
            @Override public boolean mayPickup(Player p) { return false; }
            @Override public boolean mayPlace(ItemStack s) { return false; }
        });
    }
    public ItemStack deck() { return owner.level().isClientSide() ? display.getItem(0) : original; }
    @Override public boolean stillValid(Player p) {
        return p == owner && inventoryIndex >= 0 && p.getInventory().getItem(inventoryIndex) == original
            && original.is(ArcanaTarot.DECK.get());
    }
    @Override public boolean clickMenuButton(Player p, int button) {
        if (!stillValid(p)) return false;
        if (button == 200) DeckState.absorb(original,p);
        else {
            boolean remove=button >= 100;
            int index=remove ? button-100 : button;
            if (index < 0 || index >= CardCatalog.ALL.size()) return false;
            String id=CardCatalog.ALL.get(index).id();
            if (remove) {
                if (DeckState.remove(original,id)) {
                    ItemStack card=new ItemStack(ArcanaTarot.CARDS.get(id).get());
                    if (!p.addItem(card)) p.drop(card,false);
                }
            } else if (!DeckState.toggle(original,id))
                p.displayClientMessage(Component.translatable("message.arcanatarot.active_limit"),true);
        }
        p.getInventory().setChanged();
        p.inventoryMenu.broadcastChanges();
        TarotBonuses.refresh(p);
        display.setItem(0,original.copy()); broadcastChanges(); return true;
    }
    @Override public void clicked(int slot, int button, ClickType type, Player p) { /* Album buttons own all mutations. */ }
    @Override public ItemStack quickMoveStack(Player p, int index) { return ItemStack.EMPTY; }
}
