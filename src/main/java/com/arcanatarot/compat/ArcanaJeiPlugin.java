package com.arcanatarot.compat;
import com.arcanatarot.*;
import com.arcanatarot.client.TarotTableScreen;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import java.util.*;
/** JEI discovers this class only when JEI is installed; common code never references it. */
@JeiPlugin
public final class ArcanaJeiPlugin implements IModPlugin {
    public record Spread(int mode) {}
    public record Chant(int mode) {}
    public record Rite(int mode) {}
    public static final RecipeType<Chant> CHANTS=RecipeType.create(ArcanaTarot.ID,"incantations",Chant.class);
    public static final RecipeType<Rite> RITES=RecipeType.create(ArcanaTarot.ID,"world_rituals",Rite.class);
    public record Incense(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> potion) {}
    public static final RecipeType<Incense> INCENSE=RecipeType.create(ArcanaTarot.ID,"incense",Incense.class);
    public static final RecipeType<Spread> SPREADS=RecipeType.create(ArcanaTarot.ID,"tarot_spreads",Spread.class);
    @Override public ResourceLocation getPluginUid(){return ArcanaTarot.id("jei");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()),new IncenseCategory(r.getJeiHelpers().getGuiHelper()),new ChantCategory(r.getJeiHelpers().getGuiHelper()),new RiteCategory(r.getJeiHelpers().getGuiHelper()));}
    @Override public void registerRecipes(IRecipeRegistration r){
        r.addRecipes(CHANTS,List.of(new Chant(0),new Chant(1)));r.addRecipes(RITES,List.of(new Rite(0),new Rite(1),new Rite(2),new Rite(3),new Rite(4),new Rite(5)));
        r.addItemStackInfo(new ItemStack(RitualContent.CARCASS.get()),Component.translatable("tip.arcanatarot.carcass"));
        r.addItemStackInfo(new ItemStack(RitualContent.COW_CARCASS.get()),Component.translatable("tip.arcanatarot.cow_carcass"));
        r.addItemStackInfo(new ItemStack(RitualContent.SHEEP_CARCASS.get()),Component.translatable("tip.arcanatarot.sheep_carcass"));
        r.addItemStackInfo(new ItemStack(RitualContent.SYRINGE.get()),Component.translatable("tip.arcanatarot.syringe"));
        r.addItemStackInfo(new ItemStack(RitualContent.SALT_ORE_ITEM.get()),Component.translatable("tip.arcanatarot.rock_salt"));
        var potions=List.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS,net.minecraft.world.item.alchemy.Potions.STRENGTH,net.minecraft.world.item.alchemy.Potions.REGENERATION,net.minecraft.world.item.alchemy.Potions.FIRE_RESISTANCE,net.minecraft.world.item.alchemy.Potions.WATER_BREATHING,net.minecraft.world.item.alchemy.Potions.NIGHT_VISION,net.minecraft.world.item.alchemy.Potions.LEAPING,net.minecraft.world.item.alchemy.Potions.SLOW_FALLING,net.minecraft.world.item.alchemy.Potions.INVISIBILITY,net.minecraft.world.item.alchemy.Potions.LUCK);
        r.addRecipes(INCENSE,potions.stream().map(Incense::new).toList());
        r.addItemStackInfo(new ItemStack(ArcanaTarot.INCENSE_HOLDER_ITEM.get()),Component.translatable("jei.arcanatarot.holder_info"));
        r.addItemStackInfo(new ItemStack(ArcanaTarot.BLANK_MARK.get()),Component.translatable("jei.arcanatarot.mark_info"));
        for(var potion:potions)r.addItemStackInfo(incense(potion),Component.translatable("jei.arcanatarot.incense_info"));
        for(var doll:VoodooCatalog.ALL){
            r.addItemStackInfo(new ItemStack(ArcanaTarot.MOB_MARKS.get(doll.mob()).get()),Component.translatable("jei.arcanatarot.mark_info"));
            r.addItemStackInfo(new ItemStack(ArcanaTarot.DOLLS.get(doll.mob()).get()),doll.description(),Component.translatable("jei.arcanatarot.doll_info"));
            r.addItemStackInfo(new ItemStack(ArcanaTarot.ATTACK_DOLLS.get(doll.mob()).get()),Component.translatable("jei.arcanatarot.doll_info"));
        }
        r.addRecipes(SPREADS,List.of(new Spread(0),new Spread(1),new Spread(2),new Spread(3),new Spread(4),new Spread(5),new Spread(6),new Spread(7),new Spread(8),new Spread(9),new Spread(10)));
        for(CardCatalog.Card card:CardCatalog.ALL)r.addItemStackInfo(new ItemStack(ArcanaTarot.CARDS.get(card.id()).get()),card.description(),Component.translatable("jei.arcanatarot.card_info"));
        r.addItemStackInfo(new ItemStack(ArcanaTarot.PACK.get()),Component.translatable("jei.arcanatarot.pack_info"));
        r.addItemStackInfo(new ItemStack(ArcanaTarot.DECK.get()),Component.translatable("jei.arcanatarot.deck_info"));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){r.addRecipeCatalyst(new ItemStack(ArcanaTarot.TAROT_TABLE_ITEM.get()),SPREADS);r.addRecipeCatalyst(new ItemStack(Items.CRAFTING_TABLE),INCENSE);r.addRecipeCatalyst(new ItemStack(RitualContent.CHANT_TABLE_ITEM.get()),CHANTS);r.addRecipeCatalyst(new ItemStack(RitualContent.SITE_ITEM.get()),RITES);}
    @Override public void registerGuiHandlers(IGuiHandlerRegistration r){r.addRecipeClickArea(TarotTableScreen.class,170,73,48,17,SPREADS);}
    public static ItemStack incense(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> potion){
        ItemStack s=new ItemStack(ArcanaTarot.INCENSE.get());s.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS,new net.minecraft.world.item.alchemy.PotionContents(potion));return s;
    }
    public static final class IncenseCategory implements IRecipeCategory<Incense> {
        private final IDrawable icon;
        IncenseCategory(IGuiHelper gui){icon=gui.createDrawableItemStack(incense(net.minecraft.world.item.alchemy.Potions.SWIFTNESS));}
        @Override public RecipeType<Incense> getRecipeType(){return INCENSE;}
        @Override public Component getTitle(){return Component.translatable("jei.arcanatarot.incense");}
        @Override public int getWidth(){return 164;}
        @Override public int getHeight(){return 91;}
        @Override public IDrawable getIcon(){return icon;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,Incense r,IFocusGroup focus){
            b.addSlot(RecipeIngredientRole.INPUT,2,17).addItemStack(new ItemStack(Items.STICK));
            b.addSlot(RecipeIngredientRole.INPUT,24,17).addItemStack(new ItemStack(Items.CHARCOAL));
            b.addSlot(RecipeIngredientRole.INPUT,46,17).addItemStack(new ItemStack(Items.HONEYCOMB));
            ItemStack potion=new ItemStack(Items.POTION);potion.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS,new net.minecraft.world.item.alchemy.PotionContents(r.potion()));
            b.addSlot(RecipeIngredientRole.INPUT,68,17).addItemStack(potion);
            b.addSlot(RecipeIngredientRole.OUTPUT,126,17).addItemStack(incense(r.potion()));
            b.addSlot(RecipeIngredientRole.OUTPUT,145,17).addItemStack(new ItemStack(Items.GLASS_BOTTLE));
        }
        @Override public void draw(Incense r,IRecipeSlotsView v,GuiGraphics g,double x,double y){
            var font=Minecraft.getInstance().font;g.drawString(font,Component.translatable("jei.arcanatarot.incense"),2,2,0xffad793c,false);g.drawString(font,"→",102,21,0xffad793c,false);
            g.drawWordWrap(font,Component.translatable("jei.arcanatarot.incense_level"),2,40,160,0xff555555);
            g.drawWordWrap(font,Component.translatable("jei.arcanatarot.incense_radius"),2,64,160,0xff555555);
        }
    }

    public static final class ChantCategory implements IRecipeCategory<Chant> {
        private final IDrawable icon;
        ChantCategory(IGuiHelper gui){icon=gui.createDrawableItemStack(new ItemStack(RitualContent.CHANT_TABLE_ITEM.get()));}
        @Override public RecipeType<Chant> getRecipeType(){return CHANTS;}
        @Override public Component getTitle(){return Component.translatable("block.arcanatarot.chant_table");}
        @Override public int getWidth(){return 164;}
        @Override public int getHeight(){return 104;}
        @Override public IDrawable getIcon(){return icon;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,Chant r,IFocusGroup focus){
            boolean earth=r.mode()==0;
            b.addSlot(RecipeIngredientRole.INPUT,3,20).addItemStack(new ItemStack(earth?Items.DIRT:RitualContent.CALCINED.get()));
            b.addSlot(RecipeIngredientRole.INPUT,25,20).addItemStack(new ItemStack(earth?RitualContent.EARTH_SCROLL.get():RitualContent.SALT_SCROLL.get()));
            if(earth)b.addSlot(RecipeIngredientRole.INPUT,47,20).addItemStack(new ItemStack(RitualContent.BLOOD.get()));
            b.addSlot(RecipeIngredientRole.OUTPUT,117,20).addItemStack(new ItemStack(earth?RitualContent.EARTH.get():RitualContent.SALT.get()));
            if(earth)b.addSlot(RecipeIngredientRole.OUTPUT,139,20).addItemStack(BloodSyringeItem.returned(new ItemStack(RitualContent.BLOOD.get())));
        }
        @Override public void draw(Chant r,IRecipeSlotsView v,GuiGraphics g,double x,double y){
            var font=Minecraft.getInstance().font;g.drawString(font,Component.translatable("gui.arcanatarot.chant_"+(r.mode()==0?"earth":"salt")),3,3,0xffad793c,false);g.drawString(font,"→",88,24,0xffad793c,false);
            g.drawWordWrap(font,Component.translatable("gui.arcanatarot.chant_hint_"+r.mode()),3,44,158,0xff555555);
            g.drawWordWrap(font,Component.translatable("jei.arcanatarot.chant_cost"),3,77,158,0xff555555);
        }
    }
    public static final class RiteCategory implements IRecipeCategory<Rite> {
        private final IDrawable icon;
        RiteCategory(IGuiHelper gui){icon=gui.createDrawableItemStack(new ItemStack(RitualContent.SITE_ITEM.get()));}
        @Override public RecipeType<Rite> getRecipeType(){return RITES;}
        @Override public Component getTitle(){return Component.translatable("jei.arcanatarot.world_rituals");}
        @Override public int getWidth(){return 164;}
        @Override public int getHeight(){return 118;}
        @Override public IDrawable getIcon(){return icon;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,Rite r,IFocusGroup focus){
            RitualSiteEntity.Rite rite=RitualSiteEntity.Rite.values()[r.mode()];
            Item offering=switch(rite){case PIG_SOLSTICE->RitualContent.CARCASS.get();case COW_HARVEST->RitualContent.COW_CARCASS.get();case SHEEP_MOON->RitualContent.SHEEP_CARCASS.get();case BLACK_FLAME->RitualContent.BLACK_FLAME_SIGIL.get();case VOID_HEART->RitualContent.VOID_HEART.get();case BONE_ORACLE->RitualContent.BONE_ORACLE.get();};
            b.addSlot(RecipeIngredientRole.CATALYST,7,20).addItemStack(new ItemStack(RitualContent.SITE_ITEM.get()));b.addSlot(RecipeIngredientRole.INPUT,43,20).addItemStack(new ItemStack(offering));b.addSlot(RecipeIngredientRole.INPUT,79,20).addItemStack(new ItemStack(RitualContent.SALT.get(),rite.saltCost()));
        }
        @Override public void draw(Rite r,IRecipeSlotsView v,GuiGraphics g,double x,double y){
            var rite=RitualSiteEntity.Rite.values()[r.mode()];var font=Minecraft.getInstance().font;
            g.drawString(font,Component.translatable("rite.arcanatarot."+rite.id()),3,3,0xffad793c,false);
            g.drawWordWrap(font,Component.translatable("jei.arcanatarot.rite_general",rite.duration()/20),3,44,158,0xff555555);
            g.drawWordWrap(font,Component.translatable("jei.arcanatarot.rite_effect_"+rite.id()),3,78,158,0xff8e414c);
        }
    }
    public static final class Category implements IRecipeCategory<Spread> {
        private final IDrawable icon;
        Category(IGuiHelper gui){icon=gui.createDrawableItemStack(new ItemStack(ArcanaTarot.TAROT_TABLE_ITEM.get()));}
        @Override public RecipeType<Spread> getRecipeType(){return SPREADS;}
        @Override public Component getTitle(){return Component.translatable("jei.arcanatarot.spreads");}
        @Override public int getWidth(){return 164;}
        @Override public int getHeight(){return 116;}
        @Override public IDrawable getIcon(){return icon;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,Spread r,IFocusGroup focus){
            b.addSlot(RecipeIngredientRole.CATALYST,3,20).addItemStack(new ItemStack(ArcanaTarot.DECK.get()));
            b.addSlot(RecipeIngredientRole.INPUT,25,20).addItemStack(new ItemStack(Items.AMETHYST_SHARD,TarotTableEntity.SHARDS[r.mode()]));
            if(r.mode()!=0)b.addSlot(RecipeIngredientRole.INPUT,47,20).addItemStack(new ItemStack(Items.PAPER));
            if(r.mode()==4||r.mode()==8)b.addSlot(RecipeIngredientRole.INPUT,69,20).addItemStack(new ItemStack(Items.ENDER_EYE));
            if(r.mode()>=9)b.addSlot(RecipeIngredientRole.INPUT,69,20).addItemStack(new ItemStack(Items.INK_SAC));
            if(r.mode()>=5)b.addSlot(RecipeIngredientRole.CATALYST,92,20).addItemStack(new ItemStack(ArcanaTarot.CARDS.get(TarotTableEntity.requiredArcana(r.mode())).get()));
            if(r.mode()==0)b.addSlot(RecipeIngredientRole.OUTPUT,137,20).addItemStacks(List.of(new ItemStack(Items.IRON_INGOT,3),new ItemStack(Items.GOLD_INGOT,2),new ItemStack(Items.EMERALD),new ItemStack(Items.DIAMOND),new ItemStack(ArcanaTarot.PACK.get())));
            else if(r.mode()>=9)b.addSlot(RecipeIngredientRole.OUTPUT,137,20).addItemStack(new ItemStack(TarotTableEntity.scroll(r.mode())));
            else if(r.mode()<5)b.addSlot(RecipeIngredientRole.OUTPUT,137,20).addItemStack(new ItemStack(ArcanaTarot.NOTE.get()));
            // Rituals grant temporary player effects directly; nothing is put into an output slot.
        }
        @Override public void draw(Spread r,IRecipeSlotsView view,GuiGraphics g,double x,double y){
            var font=Minecraft.getInstance().font;
            g.drawString(font,Component.translatable("spread.arcanatarot."+r.mode()),3,3,0xffad793c,false);
            g.drawString(font,"→",111,24,0xffad793c,false);
            g.drawString(font,Component.translatable("jei.arcanatarot.levels",TarotTableEntity.LEVELS[r.mode()]),3,43,0xff555555,false);
            g.drawString(font,Component.translatable("gui.arcanatarot.required",TarotTableEntity.REQUIRED[r.mode()]),3,55,0xff555555,false);
            g.drawString(font,Component.translatable("jei.arcanatarot.cooldown",TarotTableEntity.COOLDOWN[r.mode()]/20),3,67,0xff555555,false);
            g.drawWordWrap(font,Component.translatable("jei.arcanatarot.spread_"+r.mode()),3,81,158,0xff555555);
        }
    }
}
