package com.arcanatarot;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class RitualPartBlock extends Block {
    public static final IntegerProperty PART=IntegerProperty.create("part",0,13);
    public RitualPartBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(PART,0));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(PART);}
    public static BlockPos root(BlockPos p,BlockState s){return p.subtract(RitualSiteBlock.OFFSETS.get(s.getValue(PART)));}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        int i=s.getValue(PART);VoxelShape floor=box(0,0,0,16,2,16);
        if(i==7)return Shapes.or(floor,box(4.8,2,4.8,11.2,3.9,11.2),box(6,3.9,6,10,16,10));
        if(i<9)return RitualSiteBlock.isCandle(i)?Shapes.or(floor,
            box(6.65,2,6.65,9.35,11,9.35),box(3.1,2,4,5.1,7.1,6),box(10.7,2,9.5,12.7,6.1,11.5)):floor;
        return i<11?box(6,0,6,10,16,10):box(5,6,0,11,12,16);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){RitualSiteBlock.interact(l,root(p,s),player,hand);return ItemInteractionResult.sidedSuccess(l.isClientSide);}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){return RitualSiteBlock.interact(l,root(p,s),player,InteractionHand.MAIN_HAND);}
    @Override public BlockState playerWillDestroy(Level l,BlockPos p,BlockState s,Player player){
        if(!l.isClientSide&&player.isCreative()&&l.getBlockState(root(p,s)).is(RitualContent.SITE.get()))l.destroyBlock(root(p,s),false);
        return super.playerWillDestroy(l,p,s,player);
    }
    @Override protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){if(!s.is(next.getBlock()))RitualSiteBlock.partRemoved(l,root(p,s));super.onRemove(s,l,p,next,moving);}
    @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block block,BlockPos from,boolean moving){if(!l.isClientSide)l.scheduleTick(p,this,1);}
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,net.minecraft.util.RandomSource r){BlockPos root=root(p,s);if(l.hasChunkAt(root)){if(l.getBlockState(root).is(RitualContent.SITE.get()))l.scheduleTick(root,RitualContent.SITE.get(),1);else l.removeBlock(p,false);}}
    @Override public ItemStack getCloneItemStack(LevelReader l,BlockPos p,BlockState s){return new ItemStack(RitualContent.SITE_ITEM.get());}
    private static final double[][] WICKS={{8,11,8},{4.1,7.1,5},{11.7,6.1,10.5}};
    @Override public void animateTick(BlockState s,Level l,BlockPos p,net.minecraft.util.RandomSource r){
        if(!RitualSiteBlock.isCandle(s.getValue(PART)))return;
        for(double[] wick:WICKS){double x=p.getX()+wick[0]/16,y=p.getY()+wick[1]/16,z=p.getZ()+wick[2]/16;
            l.addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME,x,y,z,0,0,0);
            if(r.nextInt(7)==0)l.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,x,y+.04,z,0,.01,0);
        }
    }
}
