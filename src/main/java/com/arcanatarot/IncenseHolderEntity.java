package com.arcanatarot;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class IncenseHolderEntity extends BlockEntity {
    private ItemStack incense=ItemStack.EMPTY;
    public IncenseHolderEntity(BlockPos p,BlockState s){super(ArcanaTarot.INCENSE_HOLDER_ENTITY.get(),p,s);}
    public ItemStack contents(){return incense;}
    public boolean insert(ItemStack from,Player p){
        if(!incense.isEmpty()||!from.is(ArcanaTarot.INCENSE.get())||IncenseItem.effect(from)==null)return false;
        // Even creative players transfer the real item, so copying never resets its fuel.
        incense=from.split(1);changed();return true;
    }
    public boolean ignite(){if(!IncenseItem.ignite(incense))return false;changed();return true;}
    public void snuff(){IncenseItem.snuff(incense);changed();}
    public void take(Player p){
        if(incense.isEmpty())return;
        ItemStack out=incense;incense=ItemStack.EMPTY;IncenseItem.snuff(out);
        if(!p.getInventory().add(out))p.drop(out,false);changed();
    }
    private void changed(){
        setChanged();if(level!=null&&!level.isClientSide){
            BlockState next=getBlockState().setValue(IncenseHolderBlock.LIT,IncenseItem.lit(incense)).setValue(IncenseHolderBlock.OCCUPIED,!incense.isEmpty());
            if(!next.equals(getBlockState()))level.setBlock(worldPosition,next,3);
        }
    }
    public static void tick(Level l,BlockPos p,BlockState s,IncenseHolderEntity holder){
        if(!IncenseItem.lit(holder.incense)){if(s.getValue(IncenseHolderBlock.LIT))holder.changed();return;}
        if(l.isRainingAt(p.above())){holder.snuff();return;}
        IncenseItem.burn(holder.incense);holder.setChanged();
        if(holder.incense.isEmpty()){holder.changed();return;}
        if(l.getGameTime()%20==0)IncenseItem.aura((ServerLevel)l,Vec3.atCenterOf(p),10,IncenseItem.effect(holder.incense));
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.saveAdditional(tag,lookup);if(!incense.isEmpty())tag.put("Incense",incense.save(lookup));}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.loadAdditional(tag,lookup);incense=ItemStack.parseOptional(lookup,tag.getCompound("Incense"));}
}
