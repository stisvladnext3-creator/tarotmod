package com.arcanatarot;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Accept only one safe, sustained beneficial potion; cap level and duration in IncenseItem. */
public final class IncenseRecipe extends CustomRecipe {
    public IncenseRecipe(CraftingBookCategory category){super(category);}
    private ItemStack potion(CraftingInput input){
        int sticks=0,honey=0,coal=0,potions=0;ItemStack result=ItemStack.EMPTY;
        for(int i=0;i<input.size();i++){
            ItemStack s=input.getItem(i);if(s.isEmpty())continue;
            if(s.is(Items.STICK))sticks++;else if(s.is(Items.HONEYCOMB))honey++;else if(s.is(Items.CHARCOAL))coal++;
            else if(s.is(Items.POTION)&&IncenseItem.effect(s)!=null){potions++;result=s;}else return ItemStack.EMPTY;
        }return sticks==1&&honey==1&&coal==1&&potions==1?result:ItemStack.EMPTY;
    }
    @Override public boolean matches(CraftingInput i,Level l){return !potion(i).isEmpty();}
    @Override public ItemStack assemble(CraftingInput i,HolderLookup.Provider registries){
        ItemStack p=potion(i);if(p.isEmpty())return ItemStack.EMPTY;
        ItemStack s=new ItemStack(ArcanaTarot.INCENSE.get());s.set(DataComponents.POTION_CONTENTS,p.get(DataComponents.POTION_CONTENTS));return s;
    }
    @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input){
        var out=NonNullList.withSize(input.size(),ItemStack.EMPTY);
        for(int i=0;i<input.size();i++)if(input.getItem(i).is(Items.POTION))out.set(i,new ItemStack(Items.GLASS_BOTTLE));
        return out;
    }
    @Override public boolean canCraftInDimensions(int x,int y){return x*y>=4;}
    @Override public RecipeSerializer<?> getSerializer(){return ArcanaTarot.INCENSE_RECIPE.get();}
}
