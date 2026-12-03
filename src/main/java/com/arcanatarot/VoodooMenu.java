package com.arcanatarot;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class VoodooMenu extends AbstractContainerMenu {
    public final Container belt;
    public VoodooMenu(int id,Inventory inv){this(id,inv,new SimpleContainer(1));}
    public VoodooMenu(int id,Inventory inv,Container belt){
        super(ArcanaTarot.VOODOO_MENU.get(),id);this.belt=belt;
        addSlot(new Slot(belt,0,80,35){@Override public boolean mayPlace(ItemStack s){return s.getItem() instanceof VoodooDollItem;}@Override public int getMaxStackSize(){return 1;}});
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,col+row*9+9,8+col*18,81+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,139));
    }
    @Override public boolean stillValid(Player p){return p.isAlive()&&belt.stillValid(p);}
    @Override public boolean clickMenuButton(Player p,int button){
        if(!(p instanceof net.minecraft.server.level.ServerPlayer server)||!stillValid(p))return false;
        boolean ok=button==20?VoodooPowers.stow(server):button==21&&VoodooPowers.wear(server);broadcastChanges();return ok;
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
        ItemStack item=slot.getItem(),old=item.copy();
        if(index==0){if(!moveItemStackTo(item,1,37,true))return ItemStack.EMPTY;p.getPersistentData().putBoolean(VoodooPowers.STOWED,true);}
        else if(!(item.getItem() instanceof VoodooDollItem)||!moveItemStackTo(item,0,1,false))return ItemStack.EMPTY;
        if(item.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,item);return old;
    }
    public static final class Belt implements Container {
        private final Player p;
        public Belt(Player p){this.p=p;}
        @Override public int getContainerSize(){return 1;}
        @Override public boolean isEmpty(){return getItem(0).isEmpty();}
        @Override public ItemStack getItem(int i){return i==0?p.getData(ArcanaTarot.VOODOO_SLOT):ItemStack.EMPTY;}
        @Override public ItemStack removeItem(int i,int n){ItemStack old=getItem(i);ItemStack out=old.split(n);setChanged();return out;}
        @Override public ItemStack removeItemNoUpdate(int i){ItemStack old=getItem(i);setItem(i,ItemStack.EMPTY);return old;}
        @Override public void setItem(int i,ItemStack s){if(i==0){if(!s.isEmpty())p.getPersistentData().remove(VoodooPowers.STOWED);p.setData(ArcanaTarot.VOODOO_SLOT,s);setChanged();}}
        @Override public void setChanged(){if(!p.level().isClientSide)p.syncData(ArcanaTarot.VOODOO_SLOT);}
        @Override public boolean stillValid(Player who){return who==p;}
        @Override public void clearContent(){setItem(0,ItemStack.EMPTY);}
        @Override public int getMaxStackSize(){return 1;}
        @Override public boolean canPlaceItem(int i,ItemStack s){return i==0&&s.getItem() instanceof VoodooDollItem;}
    }
}
