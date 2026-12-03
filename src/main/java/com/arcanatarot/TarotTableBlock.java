package com.arcanatarot;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import org.jetbrains.annotations.Nullable;

public final class TarotTableBlock extends BaseEntityBlock {
    public static final MapCodec<TarotTableBlock> CODEC=simpleCodec(TarotTableBlock::new);
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE=Shapes.or(box(0,8,0,16,11,16),box(2,0,2,4,8,4),box(12,0,2,14,8,4),box(2,0,12,4,8,14),box(12,0,12,14,8,14),box(5,11,9,11,16,15));
    public TarotTableBlock(Properties p) {super(p);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){return defaultBlockState().setValue(FACING,ctx.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.rotate(m.getRotation(s.getValue(FACING)));}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return SHAPE;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new TarotTableEntity(pos,state);}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof TarotTableEntity table) server.openMenu(table);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof TarotTableEntity table){Containers.dropContents(level,pos,table);level.updateNeighbourForOutputSignal(pos,this);}
        super.onRemove(state,level,pos,next,moving);
    }
    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){
        return l.isClientSide() ? null : createTickerHelper(type,ArcanaTarot.TABLE_ENTITY.get(),TarotTableEntity::serverTick);
    }
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,net.minecraft.util.RandomSource random){
        Direction f=state.getValue(FACING);
        for(double[] xy:new double[][]{{.16,.75},{.84,.70}}){
            double x=xy[0]-.5,z=xy[1]-.5;
            int turns=f==Direction.EAST?1:f==Direction.SOUTH?2:f==Direction.WEST?3:0;
            for(int i=0;i<turns;i++){double t=x;x=-z;z=t;}
            level.addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME,pos.getX()+.5+x,pos.getY()+1.02,pos.getZ()+.5+z,0,0,0);
        }
    }
}
