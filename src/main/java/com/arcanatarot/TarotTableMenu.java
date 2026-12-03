package com.arcanatarot;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.server.level.ServerPlayer;

public final class TarotTableMenu extends AbstractContainerMenu {
    public final Container table;
    public final ContainerData data;
    public TarotTableMenu(int id,Inventory inventory){this(id,inventory,new SimpleContainer(TarotTableEntity.SIZE),new SimpleContainerData(12));}
    public TarotTableMenu(int id,Inventory inventory,Container table,ContainerData data){
        super(ArcanaTarot.TABLE_MENU.get(),id);this.table=table;this.data=data;
        checkContainerSize(table,TarotTableEntity.SIZE);checkContainerDataCount(data,12);
        for(int i=0;i<4;i++){
            final int slot=i;
            addSlot(new Slot(table,i,22+i*36,38){
                @Override public boolean mayPlace(ItemStack stack){return !busy()&&switch(slot){case 0->stack.is(ArcanaTarot.DECK.get());case 1->stack.is(Items.AMETHYST_SHARD);case 2->stack.is(Items.PAPER);case 3->stack.is(Items.ENDER_EYE)||stack.is(Items.INK_SAC);default->false;};}
                @Override public boolean mayPickup(Player p){return !busy();}
                @Override public int getMaxStackSize(){return slot==0?1:64;}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<3;col++)addSlot(new Slot(table,4+row*3+col,230+col*18,38+row*18){@Override public boolean mayPlace(ItemStack stack){return false;}});
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,col+row*9+9,76+col*18,153+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,76+col*18,211));
        addDataSlots(data);
    }
    public boolean busy(){return data.get(3)==1;}
    @Override public boolean stillValid(Player player){return table.stillValid(player);}
    @Override public boolean clickMenuButton(Player player,int button){
        if(!(table instanceof TarotTableEntity entity)||!stillValid(player)||!(player instanceof ServerPlayer server))return false;
        if(button>=0&&button<11)entity.mode(button);else if(button==100)entity.start(server);else return false;
        broadcastChanges();return true;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;
        ItemStack stack=slot.getItem(),original=stack.copy();
        if(index<13){if(!moveItemStackTo(stack,13,49,true))return ItemStack.EMPTY;}
        else {
            int dest=stack.is(ArcanaTarot.DECK.get())?0:stack.is(Items.AMETHYST_SHARD)?1:stack.is(Items.PAPER)?2:(stack.is(Items.ENDER_EYE)||stack.is(Items.INK_SAC))?3:-1;
            if(dest<0||!moveItemStackTo(stack,dest,dest+1,false))return ItemStack.EMPTY;
        }
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;
    }
}
