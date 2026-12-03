package com.arcanatarot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;
public final class DeckItem extends Item {
    public DeckItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            if (player.isShiftKeyDown()) {
                int n=DeckState.absorb(stack,player);
                player.displayClientMessage(Component.translatable("message.arcanatarot.absorbed",n),true);
            } else {
                int slot=hand==InteractionHand.OFF_HAND ? 40 : player.getInventory().selected;
                server.openMenu(new SimpleMenuProvider((id,inv,p)->new DeckMenu(id,inv,stack,slot),getName(stack)));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide());
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.arcanatarot.collection",DeckState.count(stack)).withStyle(ChatFormatting.GOLD));
        for (String card:DeckState.active(stack)) {
            tooltip.add(Component.translatable("item.arcanatarot."+card).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("bonus.arcanatarot."+card).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("message.arcanatarot.deck_hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.arcanatarot.one_deck").withStyle(ChatFormatting.DARK_GRAY));
    }
}
