package com.arcanatarot;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class IncenseHolderBlock extends BaseEntityBlock {
    public static final MapCodec<IncenseHolderBlock> CODEC=simpleCodec(IncenseHolderBlock::new);
    public static final BooleanProperty LIT=BlockStateProperties.LIT, OCCUPIED=BooleanProperty.create("occupied");
    public IncenseHolderBlock(Properties p){super(p);registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(OCCUPIED,false));}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(LIT,OCCUPIED);}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return box(3,0,3,13,10,13);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new IncenseHolderEntity(p,s);}
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!(level.getBlockEntity(pos) instanceof IncenseHolderEntity holder))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(stack.is(ArcanaTarot.INCENSE.get())){
            if(!level.isClientSide)return holder.insert(stack,player)?ItemInteractionResult.CONSUME:ItemInteractionResult.FAIL;
            return ItemInteractionResult.SUCCESS;
        }
        if(stack.is(Items.FLINT_AND_STEEL)){
            if(!level.isClientSide&&holder.ignite()){
                if(!player.getAbilities().instabuild)stack.hurtAndBreak(1,player,LivingEntity.getSlotForHand(hand));
                level.playSound(null,pos,SoundEvents.FLINTANDSTEEL_USE,SoundSource.BLOCKS,1,1);
            }return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player p,BlockHitResult hit){
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof IncenseHolderEntity holder){
            if(p.isShiftKeyDown())holder.take(p);else holder.snuff();
        }return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!s.is(next.getBlock())&&l.getBlockEntity(p) instanceof IncenseHolderEntity holder){ItemStack item=holder.contents();IncenseItem.snuff(item);if(!item.isEmpty())popResource(l,p,item);}
        super.onRemove(s,l,p,next,moving);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){return l.isClientSide?null:createTickerHelper(type,ArcanaTarot.INCENSE_HOLDER_ENTITY.get(),IncenseHolderEntity::tick);}
    @Override public void animateTick(BlockState s,Level l,BlockPos p,net.minecraft.util.RandomSource random){
        if(s.getValue(LIT)&&random.nextInt(3)==0){l.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,p.getX()+.5,p.getY()+.65,p.getZ()+.5,0,.035,0);l.addParticle(ParticleTypes.SMALL_FLAME,p.getX()+.5,p.getY()+.62,p.getZ()+.5,0,0,0);}
    }
}
