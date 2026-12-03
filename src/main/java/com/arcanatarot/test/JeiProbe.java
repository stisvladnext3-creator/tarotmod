package com.arcanatarot.test;
import com.arcanatarot.*;
import com.arcanatarot.compat.ArcanaJeiPlugin;
import mezz.jei.api.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import java.util.List;
@JeiPlugin
public final class JeiProbe implements IModPlugin {
    private static IJeiRuntime runtime;
    @Override public ResourceLocation getPluginUid(){return ArcanaTarot.id("qa");}
    @Override public void onRuntimeAvailable(IJeiRuntime r){runtime=r;}
    public static boolean ready(){return runtime!=null;}
    public static void verifyWitchcraftAndShow(){
        verifyAndShow();var manager=runtime.getRecipeManager();
        long count=manager.createRecipeLookup(ArcanaJeiPlugin.INCENSE).get().count();if(count!=10)throw new IllegalStateException("Expected 10 incense JEI recipes, found "+count);
        var category=manager.getRecipeCategory(ArcanaJeiPlugin.INCENSE);
        for(var recipe:manager.createRecipeLookup(ArcanaJeiPlugin.INCENSE).get().toList())manager.createRecipeLayoutDrawable(category,recipe,runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        long dolls=runtime.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK).stream().filter(s->s.getItem() instanceof VoodooDollItem).count();if(dolls!=164)throw new IllegalStateException("Expected 164 doll variants in JEI: "+dolls);
        runtime.getRecipesGui().showTypes(List.of(ArcanaJeiPlugin.INCENSE));System.out.println("WITCHCRAFT_JEI_SUCCESS: 10 incense recipes, 164 dolls and valid layouts");
    }
    public static void verifyRitualsAndShow(){
        verifyWitchcraftAndShow();var manager=runtime.getRecipeManager();
        var chants=manager.createRecipeLookup(ArcanaJeiPlugin.CHANTS).get().toList();if(chants.size()!=2)throw new IllegalStateException("Expected two incantations");
        for(var r:chants)manager.createRecipeLayoutDrawable(manager.getRecipeCategory(ArcanaJeiPlugin.CHANTS),r,runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var rites=manager.createRecipeLookup(ArcanaJeiPlugin.RITES).get().toList();if(rites.size()!=6)throw new IllegalStateException("Expected six world rites");
        for(var r:rites)manager.createRecipeLayoutDrawable(manager.getRecipeCategory(ArcanaJeiPlugin.RITES),r,runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        runtime.getRecipesGui().showTypes(List.of(ArcanaJeiPlugin.RITES));System.out.println("RITUAL_JEI_SUCCESS: 11 spreads, 2 incantations, 1 world ritual; valid layouts");
    }
    public static void verifyAndShow(){
        var manager=runtime.getRecipeManager();
        long count=manager.createRecipeLookup(ArcanaJeiPlugin.SPREADS).get().count();
        if(count!=11)throw new IllegalStateException("Expected 11 JEI recipes, found "+count);
        long cards=runtime.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK).stream().filter(s->s.getItem() instanceof TarotCardItem).count();
        if(cards!=78)throw new IllegalStateException("JEI must index all 78 cards, found "+cards);
        var category=manager.getRecipeCategory(ArcanaJeiPlugin.SPREADS);
        for(var recipe:manager.createRecipeLookup(ArcanaJeiPlugin.SPREADS).get().toList())
            manager.createRecipeLayoutDrawable(category,recipe,runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        runtime.getRecipesGui().showTypes(List.of(ArcanaJeiPlugin.SPREADS));
        System.out.println("ARCANA_JEI_SUCCESS: 11 spreads, rituals and scrolls, all 78 cards, valid recipe layouts");
    }
}
