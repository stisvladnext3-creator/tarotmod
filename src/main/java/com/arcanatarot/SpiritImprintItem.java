package com.arcanatarot;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.List;
public final class SpiritImprintItem extends Item {
    private final String mob;
    public SpiritImprintItem(String mob,Properties p){super(p);this.mob=mob;}
    @Override public Component getName(ItemStack s){return Component.translatable("item.arcanatarot.spirit_mark",Component.translatable("entity.minecraft."+mob));}
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> t,TooltipFlag f){t.add(Component.translatable("jei.arcanatarot.mark_short"));}
}
