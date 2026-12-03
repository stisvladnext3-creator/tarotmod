package com.arcanatarot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

public final class VoodooDollItem extends Item {
    public final VoodooCatalog.Doll doll;
    public final boolean attacking;
    public VoodooDollItem(VoodooCatalog.Doll d,boolean attacking,Properties p){super(p);this.doll=d;this.attacking=attacking;}
    @Override public Component getName(ItemStack s){return Component.translatable(attacking?"item.arcanatarot.attack_doll":"item.arcanatarot.voodoo_doll",doll.mobName());}
    @Override public boolean isFoil(ItemStack s){return attacking;}
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
        if(p instanceof ServerPlayer server){p.getPersistentData().remove(VoodooPowers.STOWED);VoodooPowers.normalize(server);if(attacking&&!p.isShiftKeyDown())VoodooPowers.cast(server);else VoodooNetwork.open(server);}
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(h),l.isClientSide);
    }
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> t,TooltipFlag f){
        t.add((attacking?Component.translatable("tooltip.arcanatarot.attack_doll"):doll.description()).copy().withStyle(ChatFormatting.GOLD));
        t.add(Component.translatable("tooltip.arcanatarot.one_doll").withStyle(ChatFormatting.GRAY));
        if(attacking){t.add(Component.translatable("tooltip.arcanatarot.attack_cost").withStyle(ChatFormatting.GRAY));t.add(Component.translatable("tooltip.arcanatarot.attack_boss").withStyle(ChatFormatting.GRAY));}
    }
}
