package com.arcanatarot;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
public final class ChantScrollItem extends Item {
    public final int chant;
    public ChantScrollItem(int chant,Properties p){super(p);this.chant=chant;}
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
        if(!l.isClientSide)p.displayClientMessage(Component.translatable("chant.arcanatarot."+chant),false);
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),l.isClientSide);
    }
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> t,TooltipFlag f){t.add(Component.translatable("tip.arcanatarot.scroll").withStyle(ChatFormatting.GRAY));t.add(Component.translatable("chant.arcanatarot."+chant).withStyle(ChatFormatting.DARK_PURPLE));}
}
