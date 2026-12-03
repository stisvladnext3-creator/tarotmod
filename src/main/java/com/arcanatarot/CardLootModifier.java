package com.arcanatarot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.*;

public final class CardLootModifier extends LootModifier {
    public static final MapCodec<CardLootModifier> CODEC=RecordCodecBuilder.mapCodec(instance->codecStart(instance).apply(instance,CardLootModifier::new));
    public CardLootModifier(LootItemCondition[] conditions){super(conditions);}
    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot,LootContext context){
        loot.add(new ItemStack(ArcanaTarot.PACK.get(),1+(context.getRandom().nextFloat()<.25f?1:0)));return loot;
    }
    @Override public MapCodec<? extends IGlobalLootModifier> codec(){return CODEC;}
}
