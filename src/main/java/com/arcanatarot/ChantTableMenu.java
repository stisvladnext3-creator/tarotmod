package com.arcanatarot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
public final class ChantTableMenu extends AbstractContainerMenu {
    public final Container table;public final ContainerData data;
    public ChantTableMenu(int id,Inventory inv){this(id,inv,new SimpleContainer(5),new SimpleContainerData(3));}
    public ChantTableMenu(int id,Inventory inv,Container table,ContainerData data){
        super(RitualContent.CHANT_MENU.get(),id);this.table=table;this.data=data;checkContainerSize(table,5);checkContainerDataCount(data,3);
        for(int i=0;i<5;i++){final int n=i;addSlot(new Slot(table,i,i<3?20+i*28:154+(i-3)*24,47){
            @Override public boolean mayPlace(ItemStack s){return data.get(2)!=1&&switch(n){case 0->s.is(Items.DIRT)||s.is(RitualContent.CALCINED.get());case 1->s.is(RitualContent.EARTH_SCROLL.get())||s.is(RitualContent.SALT_SCROLL.get());case 2->s.is(RitualContent.BLOOD.get());default->false;};}
            @Override public boolean mayPickup(Player p){return n>=3||data.get(2)!=1;}
        });}
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,26+col*18,130+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,26+col*18,188));addDataSlots(data);
    }
    @Override public boolean stillValid(Player p){return table.stillValid(p);}
    @Override public boolean clickMenuButton(Player p,int button){if(!(p instanceof ServerPlayer sp)||!stillValid(p)||!(table instanceof ChantTableEntity t))return false;if(button==100)t.start(sp);else if(button==0||button==1)t.mode(button);else return false;broadcastChanges();return true;}
    @Override public ItemStack quickMoveStack(Player p,int i){
        if(i<0||i>=slots.size())return ItemStack.EMPTY;Slot slot=slots.get(i);if(!slot.hasItem()||!slot.mayPickup(p))return ItemStack.EMPTY;
        ItemStack s=slot.getItem(),copy=s.copy();if(i<5){if(!moveItemStackTo(s,5,41,true))return ItemStack.EMPTY;}
        else {int n=s.is(RitualContent.BLOOD.get())?2:s.is(RitualContent.EARTH_SCROLL.get())||s.is(RitualContent.SALT_SCROLL.get())?1:s.is(Items.DIRT)||s.is(RitualContent.CALCINED.get())?0:-1;if(n<0||!moveItemStackTo(s,n,n+1,false))return ItemStack.EMPTY;}
        if(s.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,s);return copy;
    }
}
