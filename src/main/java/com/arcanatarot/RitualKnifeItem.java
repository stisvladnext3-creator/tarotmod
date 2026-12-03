package com.arcanatarot;
import net.minecraft.world.item.*;
/** Original combat balance, with amethyst repair material. */
public final class RitualKnifeItem extends SwordItem {
    public RitualKnifeItem(Properties properties){super(Tiers.IRON,properties);}
    @Override public boolean isValidRepairItem(ItemStack knife,ItemStack material){return material.is(Items.AMETHYST_SHARD);}
}
