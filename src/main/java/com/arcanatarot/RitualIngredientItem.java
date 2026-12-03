package com.arcanatarot;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.*;
public final class RitualIngredientItem extends Item {
    private final String kind;
    public RitualIngredientItem(String kind,Properties p){super(p);this.kind=kind;}
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> tips,TooltipFlag f){
        tips.add(Component.translatable("tip.arcanatarot."+kind).withStyle(ChatFormatting.GRAY));
        if(s.is(RitualContent.BLOOD.get()))tips.add(Component.translatable("tip.arcanatarot.syringe_uses",Math.max(0,BloodSyringeItem.USES-BloodSyringeItem.draws(s))).withStyle(ChatFormatting.DARK_RED));
    }
}
