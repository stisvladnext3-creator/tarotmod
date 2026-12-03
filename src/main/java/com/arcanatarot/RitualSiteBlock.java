package com.arcanatarot;
import java.util.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
/** Nine real floor tiles and five frame blocks. Parts always resolve to one inventory and one drop. */
public final class RitualSiteBlock extends BaseEntityBlock {
    public static final MapCodec<RitualSiteBlock> CODEC=simpleCodec(RitualSiteBlock::new);
    public static final List<BlockPos> OFFSETS=List.of(new BlockPos(-1,0,-1),new BlockPos(0,0,-1),new BlockPos(1,0,-1),new BlockPos(-1,0,0),BlockPos.ZERO,new BlockPos(1,0,0),new BlockPos(-1,0,1),new BlockPos(0,0,1),new BlockPos(1,0,1),new BlockPos(0,1,1),new BlockPos(0,2,1),new BlockPos(0,3,1),new BlockPos(0,3,0),new BlockPos(0,3,-1));
    private static final ThreadLocal<Boolean> REMOVING=ThreadLocal.withInitial(()->false);
    public RitualSiteBlock(Properties p){super(p);}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Block.box(0,0,0,16,2,16);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new RitualSiteEntity(p,s);}
    public static boolean isCandle(int part){return part==0||part==2||part==6||part==8;}
    public static BlockState partState(int i){return i==4?RitualContent.SITE.get().defaultBlockState():RitualContent.PART.get().defaultBlockState().setValue(RitualPartBlock.PART,i);}
    public static boolean canBuild(Level l,BlockPos p,Player player){
        if(player!=null&&(!player.mayBuild()||player.isSpectator()))return false;
        for(int i=0;i<OFFSETS.size();i++){
            BlockPos q=p.offset(OFFSETS.get(i));
            if(!l.isInWorldBounds(q)||!l.getWorldBorder().isWithinBounds(q)||!l.hasChunkAt(q)||!l.getBlockState(q).canBeReplaced()||!l.getFluidState(q).isEmpty()||player!=null&&!l.mayInteract(player,q))return false;
            if(i<9&&!l.getBlockState(q.below()).isFaceSturdy(l,q.below(),Direction.UP))return false;
            if(!l.isUnobstructed(partState(i),q,CollisionContext.empty()))return false;
        }
        for(int y=1;y<=2;y++)if(!l.getBlockState(p.above(y)).isAir())return false;
        return true;
    }
    public static boolean build(Level l,BlockPos p,Player player){
        if(!canBuild(l,p,player))return false;
        List<BlockState> old=OFFSETS.stream().map(o->l.getBlockState(p.offset(o))).toList();
        REMOVING.set(true);
        try{
            // Install the owner first. Validate the whole build before any neighbour checks run.
            if(!l.setBlock(p,partState(4),2))return false;
            for(int i=0;i<OFFSETS.size();i++)if(i!=4&&!l.setBlock(p.offset(OFFSETS.get(i)),partState(i),2)){
                for(int j=0;j<OFFSETS.size();j++)l.setBlock(p.offset(OFFSETS.get(j)),old.get(j),2);return false;
            }
        }finally{REMOVING.set(false);}
        for(BlockPos o:OFFSETS)l.updateNeighborsAt(p.offset(o),l.getBlockState(p.offset(o)).getBlock());
        return true;
    }
    public static boolean complete(Level l,BlockPos p){for(int i=0;i<OFFSETS.size();i++){BlockPos q=p.offset(OFFSETS.get(i));if(!l.hasChunkAt(q)||!l.getBlockState(q).equals(partState(i))||i<9&&!l.getBlockState(q.below()).isFaceSturdy(l,q.below(),Direction.UP))return false;}return true;}
    static void removeParts(Level l,BlockPos p){
        if(REMOVING.get())return;REMOVING.set(true);
        try{for(int i=0;i<OFFSETS.size();i++)if(i!=4){BlockPos q=p.offset(OFFSETS.get(i));if(l.getBlockState(q).equals(partState(i)))l.removeBlock(q,false);}}finally{REMOVING.set(false);}
    }
    static void partRemoved(Level l,BlockPos root){if(!l.isClientSide&&!REMOVING.get()&&l.hasChunkAt(root)&&l.getBlockState(root).is(RitualContent.SITE.get()))l.destroyBlock(root,true);}
    @Override protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!s.is(next.getBlock())&&!l.isClientSide&&!REMOVING.get()){
            if(l.getBlockEntity(p) instanceof RitualSiteEntity t&&!t.offering().isEmpty())Block.popResource(l,p,t.offering().copy());
            removeParts(l,p);
        }
        super.onRemove(s,l,p,next,moving);
    }
    public static InteractionResult interact(Level l,BlockPos p,Player player,InteractionHand hand){
        if(l.isClientSide)return InteractionResult.SUCCESS;
        if(l.getBlockEntity(p) instanceof RitualSiteEntity t)t.interact(player,hand);
        return InteractionResult.CONSUME;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){interact(l,p,player,hand);return ItemInteractionResult.sidedSuccess(l.isClientSide);}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){return interact(l,p,player,InteractionHand.MAIN_HAND);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){return l.isClientSide?null:createTickerHelper(type,RitualContent.SITE_ENTITY.get(),RitualSiteEntity::tick);}
    @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block block,BlockPos from,boolean moving){if(!l.isClientSide)l.scheduleTick(p,this,1);}
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,net.minecraft.util.RandomSource r){if(OFFSETS.stream().allMatch(o->l.hasChunkAt(p.offset(o)))&&!complete(l,p))l.destroyBlock(p,true);}
}
