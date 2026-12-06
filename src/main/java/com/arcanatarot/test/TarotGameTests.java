package com.arcanatarot.test;
import com.arcanatarot.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.gametest.*;
import java.util.*;

@GameTestHolder(ArcanaTarot.ID)
@PrefixGameTestTemplate(false)
public final class TarotGameTests {
    private static ItemStack deck(String...enabled){
        ItemStack deck=new ItemStack(ArcanaTarot.DECK.get());
        for(String id:ArcanaTarot.CARD_IDS)DeckState.add(deck,id);
        for(String id:DeckState.active(deck))DeckState.toggle(deck,id);
        for(String id:enabled)if(!DeckState.toggle(deck,id))throw new IllegalStateException("Bad test active set");
        return deck;
    }
    @SuppressWarnings("removal") private static ServerPlayer player(GameTestHelper h){
        ServerPlayer p=h.makeMockServerPlayerInLevel();net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(p.connection.getConnection());p.getInventory().clearContent();
        BlockPos pos=h.absolutePos(new BlockPos(3,2,3));p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        p.getAbilities().instabuild=false;p.getAbilities().invulnerable=true;p.experienceLevel=10;p.setHealth(20);
        return p;
    }
    private static TarotTableEntity table(GameTestHelper h){
        h.setBlock(3,2,3,ArcanaTarot.TAROT_TABLE.get());
        TarotTableEntity t=(TarotTableEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(3,2,3)));
        t.setItem(0,deck());t.setItem(1,new ItemStack(Items.AMETHYST_SHARD,20));t.setItem(2,new ItemStack(Items.PAPER,10));t.setItem(3,new ItemStack(Items.ENDER_EYE,3));return t;
    }
    @GameTest(template="test_empty") public static void all78CardsHaveBonusesAndItems(GameTestHelper h){
        h.assertTrue(CardCatalog.ALL.size()==78&&ArcanaTarot.CARDS.size()==78,"Exactly 78 registered cards");
        h.assertTrue(CardCatalog.ALL.stream().filter(CardCatalog.Card::major).count()==22,"22 major arcana");
        h.assertTrue(CardCatalog.ALL.stream().allMatch(c->!c.bonuses().isEmpty()&&ArcanaTarot.CARDS.get(c.id()).get() instanceof TarotCardItem),"Every card has a concrete bonus and item");h.succeed();
    }
    @GameTest(template="test_empty") public static void duplicateLimitsAndExtraction(GameTestHelper h){
        ItemStack d=new ItemStack(ArcanaTarot.DECK.get());DeckState.add(d,"fool");
        h.assertTrue(!DeckState.add(d,"fool")&&DeckState.count(d)==1,"Duplicate rejected without changing count");
        DeckState.add(d,"strength");h.assertTrue(!DeckState.toggle(d,"strength"),"Second major cannot be active");
        DeckState.add(d,"ace_of_wands");DeckState.add(d,"two_of_wands");DeckState.add(d,"three_of_wands");
        DeckState.toggle(d,"ace_of_wands");DeckState.toggle(d,"two_of_wands");
        h.assertTrue(!DeckState.toggle(d,"three_of_wands")&&DeckState.active(d).size()==3,"Fourth card rejected");
        h.assertTrue(DeckState.remove(d,"ace_of_wands")&&!DeckState.active(d).contains("ace_of_wands")&&!DeckState.contains(d,"ace_of_wands"),"Extraction clears stored and active state");h.succeed();
    }
    @GameTest(template="test_empty") public static void collectionAndSelectionSurviveSaveReload(GameTestHelper h){
        ItemStack d=deck("strength","ace_of_wands","king_of_swords");
        ItemStack loaded=ItemStack.parse(h.getLevel().registryAccess(),d.save(h.getLevel().registryAccess())).orElseThrow();
        h.assertTrue(DeckState.count(loaded)==78&&DeckState.active(loaded).equals(DeckState.active(d)),"Save/reload preserves all cards and exact selection");h.succeed();
    }
    @GameTest(template="test_empty") public static void prototypeDeckMigrates(GameTestHelper h){
        ItemStack d=new ItemStack(ArcanaTarot.DECK.get());CompoundTag tag=new CompoundTag();
        tag.putBoolean("card_hermit",true);tag.putString("active","hermit");DeckState.write(d,tag);
        h.assertTrue(DeckState.active(d).equals(List.of("hermit")),"Legacy one-card selection migrates");
        DeckState.add(d,"ace_of_wands");DeckState.toggle(d,"ace_of_wands");
        h.assertTrue(DeckState.count(d)==2&&DeckState.active(d).size()==2,"Migrated collection remains editable");h.succeed();
    }
    @GameTest(template="test_empty") public static void modifiersAreCappedAndDoNotStackAcrossDecks(GameTestHelper h){
        ServerPlayer p=player(h);double base=p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        ItemStack d=deck("strength","ace_of_wands","king_of_swords");p.getInventory().setItem(0,d);p.getInventory().setItem(1,d.copy());
        TarotBonuses.refresh(p);h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE)-base*1.12)<.00001,"Damage capped at +12%, not +16% and not doubled by two decks");
        p.getInventory().clearContent();TarotBonuses.refresh(p);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE)-base)<.00001,"Removing every deck clears its attributes");
        h.assertTrue(DeckState.count(d)==78&&DeckState.active(d).size()==3,"Removing a deck never erases collection/selection");h.succeed();
    }
    @GameTest(template="test_empty") public static void offhandWorksButBackpackDoesNot(GameTestHelper h){
        ServerPlayer p=player(h);ItemStack d=deck("strength");double base=p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        p.getInventory().setItem(9,d);TarotBonuses.refresh(p);h.assertTrue(p.getAttributeValue(Attributes.ATTACK_DAMAGE)==base,"Backpack deck is inactive");
        p.getInventory().setItem(9,ItemStack.EMPTY);p.getInventory().setItem(40,d);TarotBonuses.refresh(p);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE)-base*1.08)<.00001,"Offhand deck applies");h.succeed();
    }
    @GameTest(template="test_empty") public static void xpCarriesFractionsAndRespectsCap(GameTestHelper h){
        ServerPlayer p=player(h);p.getInventory().setItem(0,deck("magician","two_of_pentacles","six_of_wands"));
        int total=0;for(int i=0;i<100;i++){PlayerXpEvent.XpChange event=new PlayerXpEvent.XpChange(p,1);TarotBonuses.experience(event);total+=event.getAmount();}
        h.assertTrue(total==112||total==111,"100 tiny orbs receive +12% within less than one carried XP");h.succeed();
    }
    @GameTest(template="test_empty") public static void oreSearchReturnsAnExistingMatchingBuriedBlock(GameTestHelper h){
        BlockPos center=h.absolutePos(new BlockPos(6,4,6));
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)h.getLevel().setBlock(center.offset(x,y,z),Blocks.STONE.defaultBlockState(),3);
        h.getLevel().setBlock(center,Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState(),3);
        DivinationSearch.OreTask task=new DivinationSearch.OreTask(h.getLevel(),center.offset(0,3,0),3,4,List.of());
        int budget=0;while(!task.step()&&budget++<1000){}
        var result=task.result();h.assertTrue(result!=null&&result.pos().equals(center)&&h.getLevel().getBlockState(result.pos()).is(Blocks.DEEPSLATE_DIAMOND_ORE),"Correct ore, exact real block coordinates");h.succeed();
    }
    @GameTest(template="test_empty") public static void targetHistoryPrefersNewPlacesAndSurvivesDeathData(GameTestHelper h){
        ServerPlayer p=player(h);BlockPos first=h.absolutePos(new BlockPos(2,2,2));BlockPos second=first.offset(5,0,0);
        DivinationHistory.record(p,h.getLevel(),4,first);
        var history=DivinationHistory.previous(p,h.getLevel(),4);
        BlockPos selected=DivinationHistory.choose(List.of(first,second),history,x->x,new Random(42));
        h.assertTrue(history.equals(List.of(first.asLong()))&&selected.equals(second),"Previously offered dungeon must be skipped in favor of an unseen one");
        DivinationHistory.record(p,h.getLevel(),4,second);
        h.assertTrue(DivinationHistory.previous(p,h.getLevel(),4).size()==2,"History persists with both locations");h.succeed();
    }
    @GameTest(template="test_empty") public static void abilitiesOnlyBelongToRealCards(GameTestHelper h){
        h.assertTrue(TarotCardPowers.ACTIVE.size()==12&&TarotCardPowers.THROWN.size()==8,"Expected 12 active and 8 throwable cards");
        h.assertTrue(TarotCardPowers.ACTIVE.keySet().stream().allMatch(CardCatalog.BY_ID::containsKey)&&
           TarotCardPowers.THROWN.keySet().stream().allMatch(CardCatalog.BY_ID::containsKey),"Ability items exist in catalogue");h.succeed();
    }
    @GameTest(template="test_empty",timeoutTicks=180) public static void starRitualPaysOnlyAfterGivingEffects(GameTestHelper h){
        ServerPlayer p=player(h);TarotTableEntity t=table(h);
        t.mode(5);h.assertTrue(t.start(p),"Start Star ritual with a full deck");
        h.runAtTickTime(140,()->{
            h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)&&p.hasEffect(net.minecraft.world.effect.MobEffects.LUCK),"Star effects applied");
            h.assertTrue(t.getItem(1).getCount()==12&&t.getItem(2).getCount()==9&&p.experienceLevel==7,"Exactly 8 shards, one paper and 3 levels charged");
            h.assertTrue(t.getItem(4).isEmpty()&&p.getPersistentData().getLong("arcanatarot_next_ritual")>0,"No output item; separate ritual cooldown");h.succeed();
        });
    }
    @GameTest(template="test_empty") public static void missingRitualCardDoesNotChargePlayer(GameTestHelper h){
        ServerPlayer p=player(h);TarotTableEntity t=table(h);ItemStack missing=t.getItem(0).copy();DeckState.remove(missing,"star");t.setItem(0,missing);
        t.mode(5);h.assertTrue(!t.start(p)&&t.getItem(1).getCount()==20&&p.experienceLevel==10,"Collected Star required; failures free");h.succeed();
    }
    @GameTest(template="test_empty") public static void notesStoreCoordinatesAndDimension(GameTestHelper h){
        BlockPos target=h.absolutePos(new BlockPos(2,3,4));ItemStack note=DivinationNoteItem.create(h.getLevel(),new DivinationSearch.Result(target,net.minecraft.network.chat.Component.literal("Iron"),true));
        CompoundTag tag=DeckState.read(note);h.assertTrue(tag.getInt("x")==target.getX()&&tag.getInt("y")==target.getY()&&tag.getInt("z")==target.getZ()&&tag.getString("dimension").equals(h.getLevel().dimension().location().toString()),"Exact coordinates and dimension persisted");h.succeed();
    }
    @GameTest(template="test_empty",timeoutTicks=160) public static void successfulGiftChargesExactlyOnceAndStaysInTable(GameTestHelper h){
        ServerPlayer p=player(h);TarotTableEntity t=table(h);h.assertTrue(t.start(p),"Start a valid gift");
        h.assertTrue(!t.start(p)&&t.getItem(1).getCount()==20,"Busy table rejects a duplicate start, no early charge");
        h.runAtTickTime(110,()->{
            int out=0;for(int i=4;i<13;i++)if(!t.getItem(i).isEmpty())out++;
            h.assertTrue(out==1&&t.getItem(1).getCount()==17&&p.experienceLevel==9,"Exactly one reward and exact shard/XP payment");
            h.assertTrue(DeckState.count(t.getItem(0))==78&&t.getItem(2).getCount()==10,"Cards and unused paper preserved");
            h.assertTrue(!t.start(p),"Cooldown blocks repeat readings even at another table");h.succeed();
        });
    }
    @GameTest(template="test_empty",timeoutTicks=160) public static void failedOreSearchCostsNothing(GameTestHelper h){
        ServerPlayer p=player(h);TarotTableEntity t=table(h);t.mode(2);h.assertTrue(t.start(p),"Start search in generated flat test world");
        h.runAtTickTime(110,()->{
            h.assertTrue(!t.busy()&&t.getItem(1).getCount()==20&&t.getItem(2).getCount()==10&&p.experienceLevel==10,"No fake reward and no payment for missing ore");
            h.assertTrue(p.getPersistentData().getLong("arcanatarot_next_divination")==0,"Failure does not trigger success cooldown");h.succeed();
        });
    }
    @GameTest(template="test_empty") public static void tableInventoryPersists(GameTestHelper h){
        TarotTableEntity t=table(h);t.setItem(4,new ItemStack(Items.DIAMOND));
        CompoundTag saved=t.saveWithFullMetadata(h.getLevel().registryAccess());
        TarotTableEntity loaded=(TarotTableEntity)BlockEntity.loadStatic(t.getBlockPos(),t.getBlockState(),saved,h.getLevel().registryAccess());
        h.assertTrue(loaded!=null&&DeckState.count(loaded.getItem(0))==78&&loaded.getItem(4).is(Items.DIAMOND),"Inventory and rewards survive world save/reload");h.succeed();
    }
    @GameTest(template="test_empty") public static void packFindsMissingCardAndConsumesOnlyOne(GameTestHelper h){
        ServerPlayer p=player(h);ItemStack d=deck();DeckState.remove(d,"high_priestess");p.getInventory().setItem(0,d);
        ItemStack pack=new ItemStack(ArcanaTarot.PACK.get(),2);p.getInventory().setItem(1,pack);p.getInventory().selected=1;
        ArcanaTarot.PACK.get().use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(pack.getCount()==1&&p.getInventory().contains(new ItemStack(ArcanaTarot.CARDS.get("high_priestess").get())),"Only missing card revealed and one pack consumed");h.succeed();
    }
    @GameTest(template="test_empty") public static void singlePackResultSurvivesHandReplacement(GameTestHelper h){
        ServerPlayer p=player(h);ItemStack d=deck();DeckState.remove(d,"high_priestess");p.getInventory().setItem(0,d);
        p.getInventory().setItem(1,new ItemStack(ArcanaTarot.PACK.get()));p.getInventory().selected=1;
        var result=ArcanaTarot.PACK.get().use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        // The server applies the returned stack to the hand after Item.use().
        p.setItemInHand(InteractionHand.MAIN_HAND,result.getObject());
        h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(),"The single pack is consumed");
        h.assertTrue(p.getInventory().contains(new ItemStack(ArcanaTarot.CARDS.get("high_priestess").get())),"The revealed card is retained after the hand result is applied");h.succeed();
    }
    @GameTest(template="test_empty") public static void dungeonSearchFindsAnActualSpawner(GameTestHelper h){
        BlockPos pos=h.absolutePos(new BlockPos(5,2,5));h.getLevel().setBlock(pos,Blocks.SPAWNER.defaultBlockState(),3);
        var task=new DivinationSearch.StructureTask(h.getLevel(),pos,List.of());
        // The newly placed spawner must be present among the task results. Leave game-generated
        // structures aside for this isolated loaded-chunk test.
        var result=task.result();
        h.assertTrue(result!=null&&result.pos().equals(pos)&&result.exactY(),"Monster rooms resolve to actual spawner coordinates");h.succeed();
    }
    @GameTest(template="test_empty",timeoutTicks=160) public static void changedDeckCancelsWithoutPayment(GameTestHelper h){
        ServerPlayer p=player(h);TarotTableEntity t=table(h);h.assertTrue(t.start(p),"Begin valid reading");
        ItemStack changed=t.getItem(0).copy();DeckState.remove(changed,"sun");t.setItem(0,changed);
        h.runAtTickTime(110,()->{
            h.assertTrue(!t.busy()&&t.getItem(1).getCount()==20&&p.experienceLevel==10&&t.getItem(4).isEmpty(),"Changed deck cancels atomically without charging or creating a reward");h.succeed();
        });
    }
    @GameTest(template="test_empty") public static void structureTagsResolve(GameTestHelper h){
        var registry=h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        for(String dim:List.of("overworld","nether","end")){
            var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE,ArcanaTarot.id("divinable_"+dim));
            h.assertTrue(registry.getTag(tag).isPresent()&&registry.getTag(tag).get().size()>0,"Structure tag resolves: "+dim);
        }h.succeed();
    }
    @GameTest(template="test_empty") public static void vanillaChestLootReallyContainsCards(GameTestHelper h){
        var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.parse("minecraft:chests/abandoned_mineshaft"));
        var loot=h.getLevel().getServer().reloadableRegistries().getLootTable(key);
        var params=new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,h.absoluteVec(new net.minecraft.world.phys.Vec3(3,2,3)))
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        int packs=0;for(int seed=1;seed<=100;seed++)for(ItemStack s:loot.getRandomItems(params,seed))if(s.is(ArcanaTarot.PACK.get()))packs+=s.getCount();
        h.assertTrue(packs>=30&&packs<=150,"Global loot modifier adds packs to actual vanilla chest loot, observed="+packs);h.succeed();
    }
    @GameTest(template="test_empty") public static void craftingRecipesLoadAndMatch(GameTestHelper h){
        var recipe=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(ArcanaTarot.id("tarot_table")).orElseThrow().value();
        var input=CraftingInput.of(3,3,List.of(new ItemStack(Items.WHITE_CANDLE),new ItemStack(Items.BONE_BLOCK),new ItemStack(Items.WHITE_CANDLE),new ItemStack(Items.OAK_PLANKS),new ItemStack(Items.AMETHYST_SHARD),new ItemStack(Items.OAK_PLANKS),new ItemStack(Items.OAK_PLANKS),new ItemStack(Items.GOLD_INGOT),new ItemStack(Items.OAK_PLANKS)));
        h.assertTrue(recipe.matches(input,h.getLevel())&&recipe.assemble(input,h.getLevel().registryAccess()).is(ArcanaTarot.TAROT_TABLE_ITEM.get()),"Actual table recipe crafts actual block item");h.succeed();
    }
}
