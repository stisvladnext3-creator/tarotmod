package com.arcanatarot;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
public final class RitualSiteItem extends BlockItem {
    public RitualSiteItem(Block b,Properties p){super(b,p);}
    @Override public InteractionResult place(BlockPlaceContext c){
        // The server places all fourteen blocks atomically; avoid client-only ghost parts on denial.
        if(c.getLevel().isClientSide)return InteractionResult.SUCCESS;
        BlockPos pos=c.getClickedPos();
        if(!RitualSiteBlock.canBuild(c.getLevel(),pos,c.getPlayer())){if(c.getPlayer()!=null&&!c.getLevel().isClientSide)c.getPlayer().displayClientMessage(Component.translatable("message.arcanatarot.site_space"),true);return InteractionResult.FAIL;}
        return super.place(c);
    }
    @Override protected boolean placeBlock(BlockPlaceContext c,BlockState s){
        if(!RitualSiteBlock.canBuild(c.getLevel(),c.getClickedPos(),c.getPlayer()))return false;
        return RitualSiteBlock.build(c.getLevel(),c.getClickedPos(),c.getPlayer());
    }
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> t,TooltipFlag f){t.add(Component.translatable("tip.arcanatarot.site").withStyle(ChatFormatting.GRAY));t.add(Component.translatable("tip.arcanatarot.solstice").withStyle(ChatFormatting.DARK_RED));}
}
