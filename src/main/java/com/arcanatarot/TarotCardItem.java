package com.arcanatarot;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;
import net.minecraft.ChatFormatting;

public class TarotCardItem extends Item {
    private final String id;
    public TarotCardItem(String id, Properties properties) { super(properties); this.id = id; }
    public String cardId() { return id; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!other.is(ArcanaTarot.DECK.get())) {
            boolean throwing=player.isShiftKeyDown();
            boolean supported=(throwing?TarotCardPowers.THROWN:TarotCardPowers.ACTIVE).containsKey(id);
            if(!supported)return InteractionResultHolder.pass(stack);
            if(player instanceof net.minecraft.server.level.ServerPlayer server)TarotCardPowers.use(server,stack,id,throwing);
            return InteractionResultHolder.sidedSuccess(stack,level.isClientSide());
        }
        if (!level.isClientSide) {
            if (DeckState.add(other, id)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                player.displayClientMessage(Component.translatable("message.arcanatarot.added", Component.translatable("item.arcanatarot." + id), DeckState.count(other)), true);
            } else player.displayClientMessage(Component.translatable("message.arcanatarot.duplicate"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("bonus.arcanatarot." + id).withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("message.arcanatarot.insert_hint").withStyle(ChatFormatting.GRAY));
        TarotCardPowers.Ability active=TarotCardPowers.ACTIVE.get(id),thrown=TarotCardPowers.THROWN.get(id);
        if(active!=null)tooltip.add(Component.translatable("tooltip.arcanatarot.power_"+id,active.cooldownSeconds()).withStyle(ChatFormatting.AQUA));
        if(thrown!=null)tooltip.add(Component.translatable("tooltip.arcanatarot.throw_"+id,thrown.cooldownSeconds()).withStyle(ChatFormatting.RED));
    }
}
