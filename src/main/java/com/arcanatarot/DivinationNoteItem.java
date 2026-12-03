package com.arcanatarot;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.level.Level;
import java.util.List;

public final class DivinationNoteItem extends Item {
    public DivinationNoteItem(Properties p){super(p);}
    public static ItemStack create(ServerLevel level,DivinationSearch.Result result) {
        ItemStack note=new ItemStack(ArcanaTarot.NOTE.get());BlockPos pos=result.pos();
        CompoundTag tag=new CompoundTag();tag.putInt("x",pos.getX());tag.putInt("y",pos.getY());tag.putInt("z",pos.getZ());
        tag.putString("dimension",level.dimension().location().toString());tag.putBoolean("exact_y",result.exactY());
        note.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        note.set(DataComponents.LORE,new ItemLore(List.of(result.name(),Component.literal("X: "+pos.getX()+"  Y: "+pos.getY()+"  Z: "+pos.getZ()),
            Component.translatable("tooltip.arcanatarot.dimension",level.dimension().location().toString()),
            Component.translatable(result.exactY()?"tooltip.arcanatarot.exact":"tooltip.arcanatarot.approximate"))));
        return note;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);CompoundTag tag=DeckState.read(stack);
        if(!level.isClientSide()&&tag.contains("dimension")) {
            BlockPos pos=new BlockPos(tag.getInt("x"),tag.getInt("y"),tag.getInt("z"));
            if(!level.dimension().location().toString().equals(tag.getString("dimension")))
                player.displayClientMessage(Component.translatable("message.arcanatarot.other_dimension",tag.getString("dimension")),false);
            else player.displayClientMessage(Component.translatable("message.arcanatarot.coordinates",pos.getX(),pos.getY(),pos.getZ(),(int)Math.sqrt(pos.distSqr(player.blockPosition()))),false);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide());
    }
}
