package com.arcanatarot;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.*;
public final class SealedArcanaItem extends Item {
    public SealedArcanaItem(Properties p){super(p);}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack held=player.getItemInHand(hand);
        if(!level.isClientSide()) {
            ItemStack deck=TarotBonuses.equipped(player);
            List<CardCatalog.Card> pool=CardCatalog.ALL.stream().filter(c->deck.isEmpty()||!DeckState.contains(deck,c.id())).toList();
            if(pool.isEmpty())pool=CardCatalog.ALL;
            // Major arcana are rarer; an incomplete equipped collection never receives a duplicate.
            List<CardCatalog.Card> minors=pool.stream().filter(c->!c.major()).toList();
            if(!minors.isEmpty()&&level.random.nextFloat()>.20f)pool=minors;
            CardCatalog.Card chosen=pool.get(level.random.nextInt(pool.size()));
            ItemStack card=new ItemStack(ArcanaTarot.CARDS.get(chosen.id()).get());
            // Keep the sealed stack non-empty while inserting the reward. Otherwise
            // Inventory.addItem can reuse the hand slot and the use result would
            // overwrite the newly inserted card with the consumed empty stack.
            if(!player.addItem(card))player.drop(card,false);
            if(!player.getAbilities().instabuild)held.shrink(1);
            player.displayClientMessage(Component.translatable("message.arcanatarot.unsealed",chosen.name()),true);
        }
        return InteractionResultHolder.sidedSuccess(held,level.isClientSide());
    }
}
