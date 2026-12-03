package com.arcanatarot.test;
import com.arcanatarot.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import java.util.*;
@GameTestHolder(ArcanaTarot.ID)
@PrefixGameTestTemplate(false)
public final class RitualGameTests {
    private static ServerPlayer player(GameTestHelper h){
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"ritual-test"),false);
        var p=new ServerPlayer(h.getLevel().getServer(),h.getLevel(),cookie.gameProfile(),cookie.clientInformation());var c=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(c);NetworkRegistry.configureMockConnection(c);h.getLevel().getServer().getPlayerList().placeNewPlayer(c,p,cookie);
        p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.setHealth(20);p.getAbilities().invulnerable=false;p.experienceLevel=20;
        BlockPos pos=h.absolutePos(new BlockPos(7,3,7));p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);for(int i=0;i<61;i++)p.tick();p.invulnerableTime=0;return p;
    }
    private static ItemStack blood(int n){ItemStack s=new ItemStack(RitualContent.BLOOD.get());CompoundTag tag=new CompoundTag();tag.putInt("SyringeDraws",n);s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return s;}
    private static ChantTableEntity bench(GameTestHelper h,ServerPlayer p){BlockPos pos=p.blockPosition().offset(1,0,0);h.getLevel().setBlock(pos,RitualContent.CHANT_TABLE.get().defaultBlockState(),3);return (ChantTableEntity)h.getLevel().getBlockEntity(pos);}
    private static void finish(ChantTableEntity b,GameTestHelper h){for(int i=0;i<ChantTableEntity.DURATION;i++)ChantTableEntity.tick(h.getLevel(),b.getBlockPos(),b.getBlockState(),b);}
    private static BlockPos base(GameTestHelper h){BlockPos p=h.absolutePos(new BlockPos(4,2,4));for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){h.getLevel().setBlock(p.offset(x,-1,z),Blocks.STONE.defaultBlockState(),3);for(int y=0;y<4;y++)h.getLevel().setBlock(p.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);}return p;}
    private static TarotTableEntity scrollTable(GameTestHelper h,ServerPlayer p){BlockPos pos=p.blockPosition().offset(1,0,0);h.getLevel().setBlock(pos,ArcanaTarot.TAROT_TABLE.get().defaultBlockState(),3);TarotTableEntity t=(TarotTableEntity)h.getLevel().getBlockEntity(pos);ItemStack deck=new ItemStack(ArcanaTarot.DECK.get());for(String id:ArcanaTarot.CARD_IDS)DeckState.add(deck,id);t.setItem(0,deck);t.setItem(1,new ItemStack(Items.AMETHYST_SHARD,16));t.setItem(2,new ItemStack(Items.PAPER,4));t.setItem(3,new ItemStack(Items.INK_SAC,4));return t;}
    @GameTest(template="test_empty") public static void bloodDrawsActualAnimalHealthAndCannotSpam(GameTestHelper h){
        ServerPlayer p=player(h);Pig pig=EntityType.PIG.create(h.getLevel());pig.setPos(p.position());h.getLevel().addFreshEntity(pig);ItemStack s=new ItemStack(RitualContent.SYRINGE.get());p.setItemInHand(InteractionHand.MAIN_HAND,s);float health=pig.getHealth();
        h.assertTrue(BloodSyringeItem.draw(p,pig,s)&&pig.getHealth()<health&&s.isEmpty(),"Draw takes actual health and exactly one empty syringe");
        h.assertTrue(p.getInventory().countItem(RitualContent.BLOOD.get())==1,"Exactly one filled syringe");ItemStack again=new ItemStack(RitualContent.SYRINGE.get());h.assertTrue(!BloodSyringeItem.draw(p,pig,again)&&!again.isEmpty(),"Per-donor and player cooldown prevent spam");h.succeed();
    }
    @GameTest(template="test_empty") public static void selfBloodWorksWithPvpDisabledAndNeverKills(GameTestHelper h){
        ServerPlayer p=player(h);boolean was=p.server.isPvpAllowed();p.server.setPvpAllowed(false);
        try{ItemStack s=new ItemStack(RitualContent.SYRINGE.get());p.setItemInHand(InteractionHand.MAIN_HAND,s);h.assertTrue(BloodSyringeItem.draw(p,p,s)&&p.getHealth()==18,"Self draw works with PvP disabled");p.getPersistentData().remove(BloodSyringeItem.NEXT);p.invulnerableTime=0;p.setHealth(2);s=new ItemStack(RitualContent.SYRINGE.get());h.assertTrue(!BloodSyringeItem.draw(p,p,s)&&p.getHealth()==2&&!s.isEmpty(),"Weak donor cannot be killed or drained");}finally{p.server.setPvpAllowed(was);}h.succeed();
    }
    @GameTest(template="test_empty") public static void bloodHonoursPvpTeamsAndInvulnerability(GameTestHelper h){
        ServerPlayer p=player(h),other=player(h);ItemStack s=new ItemStack(RitualContent.SYRINGE.get());boolean was=p.server.isPvpAllowed();p.server.setPvpAllowed(false);
        try{h.assertTrue(!BloodSyringeItem.draw(p,other,s)&&other.getHealth()==20,"Cannot bypass disabled PvP");p.server.setPvpAllowed(true);other.getAbilities().invulnerable=true;h.assertTrue(!BloodSyringeItem.draw(p,other,s),"Protected players cannot donate");other.getAbilities().invulnerable=false;var scoreboard=p.getScoreboard();var team=scoreboard.addPlayerTeam("ritual_no_ff");scoreboard.addPlayerToTeam(p.getScoreboardName(),team);scoreboard.addPlayerToTeam(other.getScoreboardName(),team);team.setAllowFriendlyFire(false);try{h.assertTrue(!BloodSyringeItem.draw(p,other,s),"Cannot bypass team friendly-fire protection");}finally{scoreboard.removePlayerTeam(team);}h.assertTrue(BloodSyringeItem.draw(p,other,s)&&other.getHealth()<20,"Permitted player draw succeeds");}finally{p.server.setPvpAllowed(was);}h.succeed();
    }
    @GameTest(template="test_empty") public static void selfUseReturnsTheActualFilledHandStack(GameTestHelper h){
        ServerPlayer p=player(h);p.setShiftKeyDown(true);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(RitualContent.SYRINGE.get()));var result=RitualContent.SYRINGE.get().use(h.getLevel(),p,InteractionHand.MAIN_HAND);h.assertTrue(result.getResult().consumesAction()&&result.getObject().is(RitualContent.BLOOD.get())&&p.getMainHandItem().is(RitualContent.BLOOD.get())&&p.getInventory().countItem(RitualContent.BLOOD.get())==1,"Use returns the new filled hand stack, never an empty stale reference");h.succeed();
    }
    @GameTest(template="test_empty") public static void syringeLedgerSurvivesSaveAndBreaksAfterSixteenth(GameTestHelper h){
        ItemStack s=blood(15);s=ItemStack.parse(h.getLevel().registryAccess(),s.save(h.getLevel().registryAccess())).orElseThrow();ItemStack back=BloodSyringeItem.returned(s);h.assertTrue(back.is(RitualContent.SYRINGE.get())&&back.getDamageValue()==15&&!back.isRepairable(),"Save and non-repairable syringe retain fifteen draws");h.assertTrue(BloodSyringeItem.returned(blood(16)).isEmpty(),"Sixteenth use breaks the syringe");h.succeed();
    }
    @GameTest(template="test_empty") public static void earthChantConsumesThreeInputsAndReturnsSyringe(GameTestHelper h){
        ServerPlayer p=player(h);var b=bench(h,p);b.setItem(0,new ItemStack(Items.DIRT,2));b.setItem(1,new ItemStack(RitualContent.EARTH_SCROLL.get(),2));b.setItem(2,blood(3));h.assertTrue(b.start(p),"Valid chant starts");h.assertTrue(b.removeItem(0,1).isEmpty(),"Busy inputs cannot be extracted");finish(b,h);
        h.assertTrue(b.getItem(0).getCount()==1&&b.getItem(1).getCount()==1&&b.getItem(2).isEmpty()&&b.getItem(3).is(RitualContent.EARTH.get())&&b.getItem(4).getDamageValue()==3,"One transaction creates earth and returns the same worn syringe");h.succeed();
    }
    @GameTest(template="test_empty") public static void saltChantAndLastSyringeHaveNoFreeOutputs(GameTestHelper h){
        ServerPlayer p=player(h);var b=bench(h,p);b.mode(1);b.setItem(0,new ItemStack(RitualContent.CALCINED.get(),2));b.setItem(1,new ItemStack(RitualContent.SALT_SCROLL.get(),2));h.assertTrue(b.start(p),"Salt chant starts without blood");finish(b,h);h.assertTrue(b.getItem(3).is(RitualContent.SALT.get())&&b.getItem(0).getCount()==1&&b.getItem(1).getCount()==1,"Salt requires one calcined mixture and one scroll");
        b.clearContent();b.mode(0);b.setItem(0,new ItemStack(Items.DIRT));b.setItem(1,new ItemStack(RitualContent.EARTH_SCROLL.get()));b.setItem(2,blood(16));h.assertTrue(b.start(p),"Last syringe starts");finish(b,h);h.assertTrue(b.getItem(3).is(RitualContent.EARTH.get())&&b.getItem(4).isEmpty(),"Final syringe is consumed without free replacement");h.succeed();
    }
    @GameTest(template="test_empty") public static void chantCancelsOnDistanceOrInputChangeWithoutPayment(GameTestHelper h){
        ServerPlayer p=player(h);var b=bench(h,p);b.setItem(0,new ItemStack(Items.DIRT));b.setItem(1,new ItemStack(RitualContent.EARTH_SCROLL.get()));b.setItem(2,blood(1));h.assertTrue(b.start(p),"Starts");p.setPos(p.getX()+20,p.getY(),p.getZ());finish(b,h);h.assertTrue(!b.busy()&&!b.getItem(0).isEmpty()&&!b.getItem(1).isEmpty()&&!b.getItem(2).isEmpty()&&b.getItem(3).isEmpty(),"Walking away cancels with no charge");h.succeed();
    }
    @GameTest(template="test_empty") public static void chantRequiresOutputSpaceAndPersistsOnlyRealInputs(GameTestHelper h){
        ServerPlayer p=player(h);var b=bench(h,p);b.setItem(0,new ItemStack(Items.DIRT));b.setItem(1,new ItemStack(RitualContent.EARTH_SCROLL.get()));b.setItem(2,blood(8));b.setItem(4,new ItemStack(Items.STONE));h.assertTrue(!b.start(p),"No loss when syringe return slot is blocked");b.setItem(4,ItemStack.EMPTY);h.assertTrue(b.start(p),"Starts after clearing slot");CompoundTag n=b.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(ChantTableEntity)BlockEntity.loadStatic(b.getBlockPos(),b.getBlockState(),n,h.getLevel().registryAccess());h.assertTrue(!loaded.busy()&&loaded.getItem(2).is(RitualContent.BLOOD.get())&&loaded.getItem(3).isEmpty(),"Reload cancels progress without generating an item or losing inputs");h.succeed();
    }
    @GameTest(template="test_empty") public static void bothScrollsArePaidForAndKeepTheCollectedDeck(GameTestHelper h){
        ServerPlayer p=player(h);var t=scrollTable(h,p);for(int mode=9;mode<=10;mode++){p.getPersistentData().remove("arcanatarot_next_scroll");t.mode(mode);int shards=t.getItem(1).getCount(),ink=t.getItem(3).getCount();h.assertTrue(t.start(p),"New scroll mode starts "+mode);for(int i=0;i<80;i++)TarotTableEntity.serverTick(h.getLevel(),t.getBlockPos(),t.getBlockState(),t);h.assertTrue(t.getItem(4+mode-9).is(TarotTableEntity.scroll(mode)),"Real output scroll "+mode);h.assertTrue(t.getItem(1).getCount()==shards-TarotTableEntity.SHARDS[mode]&&t.getItem(3).getCount()==ink-1&&DeckState.count(t.getItem(0))==78,"Exact cost; cards are preserved");}h.succeed();
    }
    @GameTest(template="test_empty") public static void scrollModesRejectWrongInkAndMissingMajorArcana(GameTestHelper h){
        ServerPlayer p=player(h);var t=scrollTable(h,p);t.mode(9);t.setItem(3,new ItemStack(Items.ENDER_EYE));h.assertTrue(!t.start(p),"Eye is not ink");t.setItem(3,new ItemStack(Items.INK_SAC));DeckState.remove(t.getItem(0),"magician");h.assertTrue(!t.start(p),"Collected Magician is required");h.succeed();
    }
    @GameTest(template="test_empty") public static void ritualSitePlacesFourteenBlocksAndKeepsTheFloor(GameTestHelper h){
        BlockPos pos=base(h);h.assertTrue(RitualSiteBlock.build(h.getLevel(),pos,null)&&RitualSiteBlock.complete(h.getLevel(),pos),"Full 3×3 floor and hanging frame placed");for(BlockPos o:RitualSiteBlock.OFFSETS)h.assertTrue(h.getLevel().getBlockState(pos.offset(o)).is(o.equals(BlockPos.ZERO)?RitualContent.SITE.get():RitualContent.PART.get()),"All real parts exist");h.assertTrue(h.getLevel().getBlockState(pos.below()).is(Blocks.STONE),"Support not overwritten");h.getLevel().destroyBlock(pos,false);h.succeed();
    }
    @GameTest(template="test_empty") public static void ritualSiteItemPlacesEverythingAndConsumesExactlyOne(GameTestHelper h){
        ServerPlayer p=player(h);BlockPos pos=base(h);p.setPos(pos.getX()+3,pos.getY()+1,pos.getZ());ItemStack item=new ItemStack(RitualContent.SITE_ITEM.get());p.setItemInHand(InteractionHand.MAIN_HAND,item);
        var context=new net.minecraft.world.item.context.UseOnContext(p,InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(pos.getX()+.5,pos.getY(),pos.getZ()+.5),Direction.UP,pos.below(),false));
        h.assertTrue(RitualContent.SITE_ITEM.get().useOn(context).consumesAction()&&RitualSiteBlock.complete(h.getLevel(),pos)&&item.isEmpty(),"The real BlockItem places all fourteen parts for exactly one survival item");h.getLevel().destroyBlock(pos,false);h.succeed();
    }
    @GameTest(template="test_empty") public static void blockedRitualSiteDoesNotPartiallyPlaceOrOverwrite(GameTestHelper h){
        BlockPos pos=base(h);h.getLevel().setBlock(pos.offset(1,0,1),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);h.assertTrue(!RitualSiteBlock.build(h.getLevel(),pos,null)&&h.getLevel().getBlockState(pos).isAir()&&h.getLevel().getBlockState(pos.offset(1,0,1)).is(Blocks.DIAMOND_BLOCK),"Obstruction leaves everything intact");h.getLevel().removeBlock(pos.offset(1,0,1),false);h.getLevel().removeBlock(pos.offset(-1,-1,0),false);h.assertTrue(!RitualSiteBlock.build(h.getLevel(),pos,null),"Missing support rejects placement");h.succeed();
    }
    @GameTest(template="test_empty") public static void breakingAnyPartDropsOneSiteAndOneCarcass(GameTestHelper h){
        BlockPos pos=base(h);h.assertTrue(RitualSiteBlock.build(h.getLevel(),pos,null),"Built");var t=(RitualSiteEntity)h.getLevel().getBlockEntity(pos);ItemStack carcass=new ItemStack(RitualContent.CARCASS.get());h.assertTrue(t.hang(carcass)&&carcass.isEmpty(),"Real carcass transferred");h.getLevel().destroyBlock(pos.offset(-1,0,-1),true);
        h.assertTrue(h.getLevel().getBlockState(pos).isAir(),"Owner removed by part break");for(BlockPos o:RitualSiteBlock.OFFSETS)h.assertTrue(h.getLevel().getBlockState(pos.offset(o)).isAir(),"No orphan parts");var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3));int sites=0,bodies=0;for(var e:drops){if(e.getItem().is(RitualContent.SITE_ITEM.get()))sites+=e.getItem().getCount();if(e.getItem().is(RitualContent.CARCASS.get()))bodies+=e.getItem().getCount();}h.assertTrue(sites==1&&bodies==1,"Exactly one site and carcass, not nine duplicate drops: "+sites+" / "+bodies);h.succeed();
    }
    @GameTest(template="test_empty") public static void carcassSaveAndRitualInterruptionPreserveOfferings(GameTestHelper h){
        ServerPlayer p=player(h);BlockPos pos=base(h);p.setPos(pos.getX()+3,pos.getY()+1,pos.getZ());h.assertTrue(RitualSiteBlock.build(h.getLevel(),pos,null),"Built");var t=(RitualSiteEntity)h.getLevel().getBlockEntity(pos);t.hang(new ItemStack(RitualContent.CARCASS.get()));p.getInventory().setItem(0,new ItemStack(RitualContent.SALT.get(),4));SolsticeData.get(h.getLevel()).stop();h.assertTrue(t.start(p),"Rite starts with offerings");p.setPos(p.getX()+20,p.getY(),p.getZ());RitualSiteEntity.tick(h.getLevel(),pos,t.getBlockState(),t);h.assertTrue(!t.busy()&&!t.carcass().isEmpty()&&p.getInventory().countItem(RitualContent.SALT.get())==4,"Interrupted rite spends nothing");var loaded=(RitualSiteEntity)BlockEntity.loadStatic(pos,t.getBlockState(),t.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());h.assertTrue(!loaded.carcass().isEmpty()&&!loaded.busy(),"Hanging body persists, incomplete rite does not");var empty=new RitualSiteEntity(pos,t.getBlockState());var update=empty.getUpdateTag(h.getLevel().registryAccess());h.assertTrue(!update.isEmpty(),"An empty pedestal still sends nonempty update NBT so NeoForge does not ignore the removal");loaded.loadWithComponents(update,h.getLevel().registryAccess());h.assertTrue(loaded.carcass().isEmpty(),"Empty update removes the previously displayed body");h.getLevel().destroyBlock(pos,false);h.succeed();
    }
    @GameTest(template="test_empty") public static void completedRiteConsumesOfferingsOnceAndCannotStack(GameTestHelper h){
        ServerPlayer p=player(h);BlockPos pos=base(h);p.setPos(pos.getX()+3,pos.getY()+1,pos.getZ());h.assertTrue(RitualSiteBlock.build(h.getLevel(),pos,null),"Built");var t=(RitualSiteEntity)h.getLevel().getBlockEntity(pos);t.hang(new ItemStack(RitualContent.CARCASS.get()));p.getInventory().setItem(0,new ItemStack(RitualContent.SALT.get(),8));SolsticeData d=SolsticeData.get(h.getLevel());d.stop();h.assertTrue(t.start(p),"Starts");for(int i=0;i<120;i++)RitualSiteEntity.tick(h.getLevel(),pos,t.getBlockState(),t);h.assertTrue(d.phase()==SolsticeData.BLOOD&&d.remaining()==6000&&p.getInventory().countItem(RitualContent.SALT.get())==4&&t.carcass().isEmpty(),"Exactly one carcass, four salt, five minute blood phase");t.hang(new ItemStack(RitualContent.CARCASS.get()));h.assertTrue(!t.start(p)&&!t.carcass().isEmpty()&&p.getInventory().countItem(RitualContent.SALT.get())==4,"Cannot stack or consume a second offering while world event is active");h.getLevel().destroyBlock(pos,false);h.assertTrue(d.phase()==1,"Completed world rite survives destruction of its original site");d.stop();h.succeed();
    }
    @GameTest(template="test_empty") public static void newRitesConsumeExactOfferingsAndGrantEffects(GameTestHelper h){
        ServerPlayer p=player(h);BlockPos pos=base(h);p.setPos(pos.getX()+3,pos.getY()+1,pos.getZ());
        h.assertTrue(RitualSiteBlock.build(h.getLevel(),pos,null),"Built");var t=(RitualSiteEntity)h.getLevel().getBlockEntity(pos);
        Item[] offerings={RitualContent.COW_CARCASS.get(),RitualContent.SHEEP_CARCASS.get(),RitualContent.BLACK_FLAME_SIGIL.get(),RitualContent.VOID_HEART.get(),RitualContent.BONE_ORACLE.get()};
        var effects=List.of(net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE,net.minecraft.world.effect.MobEffects.SLOW_FALLING,net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE,net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED,net.minecraft.world.effect.MobEffects.ABSORPTION);
        for(int i=0;i<offerings.length;i++){
            p.removeAllEffects();p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(RitualContent.SALT.get(),16));
            h.assertTrue(t.hang(new ItemStack(offerings[i])),"Offering accepted "+i);var rite=t.rite();
            var loaded=(RitualSiteEntity)BlockEntity.loadStatic(pos,t.getBlockState(),t.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
            h.assertTrue(loaded.offering().is(offerings[i])&&!loaded.busy(),"Offering persists "+i);
            h.assertTrue(t.start(p),"Rite starts "+i);for(int tick=0;tick<rite.duration();tick++)RitualSiteEntity.tick(h.getLevel(),pos,t.getBlockState(),t);
            h.assertTrue(t.offering().isEmpty()&&p.getInventory().countItem(RitualContent.SALT.get())==16-rite.saltCost()&&p.hasEffect(effects.get(i)),"Exactly one offering and correct salt produce the effect "+i);
        }
        h.getLevel().destroyBlock(pos,false);h.succeed();
    }
    @GameTest(template="test_empty") public static void solsticeUsesExactlySeventyMinecraftHoursAndSavesBothPhases(GameTestHelper h){
        var l=h.getLevel();long before=l.getDayTime();boolean rule=l.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);SolsticeData d=new SolsticeData();h.assertTrue(d.start(l),"Starts in Overworld");
        for(int i=0;i<5999;i++)d.advance(l);h.assertTrue(d.phase()==1&&d.remaining()==1,"Five minute blood phase is exactly 6,000 ticks");d=SolsticeData.load(d.save(new CompoundTag(),l.registryAccess()),l.registryAccess());d.advance(l);h.assertTrue(d.phase()==2&&d.remaining()==70000&&l.getDayTime()%24000==6000,"70 Minecraft hours = 70,000 ticks, not 70 real hours");
        for(int i=0;i<69999;i++)d.advance(l);h.assertTrue(d.phase()==2&&d.remaining()==1,"Day remains active for its full duration");d=SolsticeData.load(d.save(new CompoundTag(),l.registryAccess()),l.registryAccess());d.advance(l);h.assertTrue(!d.active()&&d.remaining()==0&&l.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)==rule,"Exact end and gamerule preservation after save/load");l.setDayTime(before);h.succeed();
    }
    @GameTest(template="test_empty") public static void saltOreIsAddedToBiomesAndReallyGenerates(GameTestHelper h){
        var l=h.getLevel();var oreKey=net.minecraft.resources.ResourceKey.create(Registries.PLACED_FEATURE,ArcanaTarot.id("rock_salt_ore"));
        var biome=l.registryAccess().registryOrThrow(Registries.BIOME).get(net.minecraft.world.level.biome.Biomes.PLAINS);
        h.assertTrue(biome.getGenerationSettings().features().stream().flatMap(set->set.stream()).anyMatch(holder->holder.is(oreKey)),"Biome modifier really installs salt in Overworld generation");
        for(int x=0;x<=12;x++)for(int y=0;y<=12;y++)for(int z=0;z<=12;z++)l.setBlock(h.absolutePos(new BlockPos(x,y,z)),Blocks.STONE.defaultBlockState(),2);
        var feature=l.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ArcanaTarot.id("rock_salt_ore"));
        for(int i=0;i<8;i++)feature.place(l,l.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(246+i),h.absolutePos(new BlockPos(6,6,6)));
        int count=0;for(int x=0;x<=12;x++)for(int y=0;y<=12;y++)for(int z=0;z<=12;z++)if(l.getBlockState(h.absolutePos(new BlockPos(x,y,z))).is(RitualContent.SALT_ORE.get()))count++;
        h.assertTrue(count>0,"The configured ore generator creates real rock salt blocks: "+count);h.succeed();
    }
    @GameTest(template="test_empty") public static void amethystKnifeCraftsAndRepairsWithAmethyst(GameTestHelper h){
        var level=h.getLevel();var cells=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));
        for(int slot:new int[]{2,4,6})cells.set(slot,new ItemStack(Items.AMETHYST_SHARD));
        var input=CraftingInput.of(3,3,cells);
        var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
        ItemStack result=recipe.value().assemble(input,level.registryAccess());
        h.assertTrue(result.is(RitualContent.KNIFE.get())&&result.getCount()==1,"Real three-shard recipe yields one ritual knife");
        h.assertTrue(result.getItem().isValidRepairItem(result,new ItemStack(Items.AMETHYST_SHARD)),"Knife repairs with amethyst");
        h.assertTrue(!result.getItem().isValidRepairItem(result,new ItemStack(Items.IRON_INGOT)),"Iron is no longer the knife material");h.succeed();
    }
    @GameTest(template="test_empty") public static void saltRecipesOreWorldgenAndSilkLootAreRegistered(GameTestHelper h){
        var l=h.getLevel();CraftingRecipe mix=(CraftingRecipe)l.getRecipeManager().byKey(ArcanaTarot.id("salt_mixture")).orElseThrow().value();var input=CraftingInput.of(3,1,List.of(new ItemStack(RitualContent.ROCK_SALT.get()),new ItemStack(RitualContent.EARTH.get()),new ItemStack(Items.CHARCOAL)));h.assertTrue(mix.matches(input,l)&&mix.assemble(input,l.registryAccess()).is(RitualContent.MIXTURE.get()),"Actual shapeless mixture recipe");
        var smelt=(SmeltingRecipe)l.getRecipeManager().byKey(ArcanaTarot.id("calcined_salt")).orElseThrow().value();h.assertTrue(smelt.getCookingTime()==200&&smelt.getResultItem(l.registryAccess()).is(RitualContent.CALCINED.get()),"Actual furnace recipe");
        h.assertTrue(l.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(ArcanaTarot.id("rock_salt_ore")),"Ore feature parsed by Minecraft");var drops=Block.getDrops(RitualContent.SALT_ORE.get().defaultBlockState(),l,h.absolutePos(BlockPos.ZERO),null,null,new ItemStack(Items.IRON_PICKAXE));h.assertTrue(drops.size()==1&&drops.getFirst().is(RitualContent.ROCK_SALT.get())&&drops.getFirst().getCount()>=2&&drops.getFirst().getCount()<=4,"Actual ore loot parsed and applied");
        ItemStack silk=new ItemStack(Items.IRON_PICKAXE);silk.enchant(l.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH),1);
        var intact=Block.getDrops(RitualContent.SALT_ORE.get().defaultBlockState(),l,h.absolutePos(BlockPos.ZERO),null,null,silk);h.assertTrue(intact.size()==1&&intact.getFirst().is(RitualContent.SALT_ORE_ITEM.get())&&intact.getFirst().getCount()==1,"Silk Touch returns exactly the ore block");
        ItemStack fortune=new ItemStack(Items.IRON_PICKAXE);fortune.enchant(l.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.FORTUNE),3);int max=0;
        for(int i=0;i<64;i++){var more=Block.getDrops(RitualContent.SALT_ORE.get().defaultBlockState(),l,h.absolutePos(BlockPos.ZERO),null,null,fortune);max=Math.max(max,more.getFirst().getCount());}h.assertTrue(max>4&&max<=7,"Fortune III applies a bounded salt bonus");h.succeed();
    }
}
