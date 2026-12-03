package com.arcanatarot;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class ChantTableEntity extends BaseContainerBlockEntity {
    public static final int SIZE=5,DURATION=80;
    private NonNullList<ItemStack> items=NonNullList.withSize(SIZE,ItemStack.EMPTY);
    private final int[] fields=new int[3]; // mode, progress, status: idle / chanting / finished / interrupted
    public final ContainerData data=new ContainerData(){public int get(int i){return fields[i];}public void set(int i,int v){fields[i]=v;}public int getCount(){return 3;}};
    private UUID caster;
    private List<ItemStack> expected=List.of();
    public ChantTableEntity(BlockPos p,BlockState s){super(RitualContent.CHANT_ENTITY.get(),p,s);}
    @Override protected NonNullList<ItemStack> getItems(){return items;}
    @Override protected void setItems(NonNullList<ItemStack> l){items=l;}
    @Override public int getContainerSize(){return SIZE;}
    @Override protected Component getDefaultName(){return Component.translatable("block.arcanatarot.chant_table");}
    @Override protected AbstractContainerMenu createMenu(int id,Inventory inv){return new ChantTableMenu(id,inv,this,data);}
    @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider p){super.saveAdditional(t,p);ContainerHelper.saveAllItems(t,items,p);t.putInt("Chant",fields[0]);}
    @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider p){super.loadAdditional(t,p);items=NonNullList.withSize(SIZE,ItemStack.EMPTY);ContainerHelper.loadAllItems(t,items,p);fields[0]=Math.clamp(t.getInt("Chant"),0,1);fields[1]=fields[2]=0;caster=null;}
    public boolean busy(){return fields[2]==1;}
    public int mode(){return fields[0];}
    public void mode(int m){if(!busy()){fields[0]=Math.clamp(m,0,1);fields[2]=0;setChanged();}}
    @Override public boolean canPlaceItem(int i,ItemStack s){return !busy()&&switch(i){case 0->s.is(Items.DIRT)||s.is(RitualContent.CALCINED.get());case 1->s.is(RitualContent.EARTH_SCROLL.get())||s.is(RitualContent.SALT_SCROLL.get());case 2->s.is(RitualContent.BLOOD.get());default->false;};}
    @Override public ItemStack removeItem(int i,int n){return busy()&&i<3?ItemStack.EMPTY:super.removeItem(i,n);}
    @Override public ItemStack removeItemNoUpdate(int i){return busy()&&i<3?ItemStack.EMPTY:super.removeItemNoUpdate(i);}
    private boolean fits(int i,ItemStack result){return result.isEmpty()||items.get(i).isEmpty()||ItemStack.isSameItemSameComponents(items.get(i),result)&&items.get(i).getCount()+result.getCount()<=items.get(i).getMaxStackSize();}
    private boolean ready(){
        boolean earth=mode()==0;
        return items.get(0).is(earth?Items.DIRT:RitualContent.CALCINED.get())&&items.get(1).is(earth?RitualContent.EARTH_SCROLL.get():RitualContent.SALT_SCROLL.get())
            &&(!earth||items.get(2).is(RitualContent.BLOOD.get()))&&fits(3,new ItemStack(earth?RitualContent.EARTH.get():RitualContent.SALT.get()))&&(!earth||fits(4,BloodSyringeItem.returned(items.get(2))));
    }
    private void output(int i,ItemStack s){if(s.isEmpty())return;if(items.get(i).isEmpty())items.set(i,s);else items.get(i).grow(s.getCount());}
    public boolean start(ServerPlayer p){
        if(level==null||level.isClientSide||busy()||!stillValid(p)||!p.isAlive()||p.isSpectator())return false;
        if(!ready()){p.displayClientMessage(Component.translatable("message.arcanatarot.chant_inputs"),true);return false;}
        caster=p.getUUID();expected=List.of(items.get(0).copy(),items.get(1).copy(),items.get(2).copy());fields[1]=0;fields[2]=1;setChanged();return true;
    }
    public static void tick(Level l,BlockPos pos,BlockState s,ChantTableEntity t){
        if(!(l instanceof ServerLevel world)||!t.busy())return;
        ServerPlayer p=world.getServer().getPlayerList().getPlayer(t.caster);
        boolean valid=p!=null&&p.isAlive()&&!p.isSpectator()&&p.level()==l&&t.stillValid(p)&&t.ready();
        for(int i=0;i<3&&valid;i++)valid=ItemStack.matches(t.items.get(i),t.expected.get(i));
        if(!valid){t.fields[2]=3;t.setChanged();return;}
        if(++t.fields[1]%20==0){p.displayClientMessage(Component.translatable("chant.arcanatarot."+t.mode()),true);world.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,12,.3,.15,.3,.03);world.playSound(null,pos,net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,net.minecraft.sounds.SoundSource.BLOCKS,.35f,.7f+t.fields[1]/160f);}
        if(t.fields[1]<DURATION)return;
        boolean earth=t.mode()==0;ItemStack empty=earth?BloodSyringeItem.returned(t.items.get(2)):ItemStack.EMPTY;
        // All validation precedes the single commit. Reopening or breaking never creates free products.
        t.items.get(0).shrink(1);t.items.get(1).shrink(1);if(earth)t.items.get(2).shrink(1);
        t.output(3,new ItemStack(earth?RitualContent.EARTH.get():RitualContent.SALT.get()));t.output(4,empty);t.fields[2]=2;t.setChanged();
    }
}
