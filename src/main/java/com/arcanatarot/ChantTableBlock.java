package com.arcanatarot;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
public final class ChantTableBlock extends BaseEntityBlock {
    public static final MapCodec<ChantTableBlock> CODEC=simpleCodec(ChantTableBlock::new);
    private static final VoxelShape SHAPE=Shapes.or(box(.6,10.3,.6,15.4,12.1,15.4),
        box(1.4,0,1.4,3.3,10.3,3.3),box(12.7,0,1.4,14.6,10.3,3.3),box(1.4,0,12.7,3.3,10.3,14.6),box(12.7,0,12.7,14.6,10.3,14.6),
        box(1.4,12.1,11.7,3.4,17.2,13.7),box(12.3,12.1,11.7,14.5,17.9,13.9),box(10,12.1,12.5,11.6,15.85,14.1));
    public ChantTableBlock(Properties p){super(p);}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return SHAPE;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new ChantTableEntity(p,s);}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){if(p instanceof ServerPlayer sp&&l.getBlockEntity(pos) instanceof ChantTableEntity table)sp.openMenu(table);return InteractionResult.sidedSuccess(l.isClientSide);}
    @Override protected void onRemove(BlockState s,Level l,BlockPos pos,BlockState next,boolean moving){if(!s.is(next.getBlock())&&l.getBlockEntity(pos) instanceof ChantTableEntity t)Containers.dropContents(l,pos,t);super.onRemove(s,l,pos,next,moving);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){return l.isClientSide?null:createTickerHelper(type,RitualContent.CHANT_ENTITY.get(),ChantTableEntity::tick);}
    private static final double[][] WICKS={{2.4,17.2,12.7},{13.4,17.9,12.8},{10.8,15.85,13.3}};
    @Override public void animateTick(BlockState s,Level l,BlockPos p,net.minecraft.util.RandomSource r){
        for(double[] wick:WICKS){double x=p.getX()+wick[0]/16,y=p.getY()+wick[1]/16,z=p.getZ()+wick[2]/16;
            l.addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME,x,y,z,0,0,0);
            if(r.nextInt(9)==0)l.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,x,y+.04,z,0,.01,0);
        }
    }
}
