package com.arcanatarot.test;
import com.arcanatarot.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.gametest.*;
import java.util.*;

@GameTestHolder(ArcanaTarot.ID)
@PrefixGameTestTemplate(false)
public final class WitchcraftGameTests {
    @SuppressWarnings("removal") private static ServerPlayer player(GameTestHelper h){
        ServerPlayer p=h.makeMockServerPlayerInLevel();net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(p.connection.getConnection());p.getInventory().clearContent();p.setData(ArcanaTarot.VOODOO_SLOT,ItemStack.EMPTY);
        var pos=h.absolutePos(new BlockPos(2,2,2));p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        p.getAbilities().instabuild=false;p.getAbilities().invulnerable=true;p.getPersistentData().remove(VoodooPowers.NEXT);return p;
    }
    private static ItemStack incense(Holder<Potion> potion){ItemStack s=new ItemStack(ArcanaTarot.INCENSE.get());s.set(DataComponents.POTION_CONTENTS,new PotionContents(potion));return s;}
    private static ItemStack potion(Holder<Potion> potion){ItemStack s=new ItemStack(Items.POTION);s.set(DataComponents.POTION_CONTENTS,new PotionContents(potion));return s;}
    private static void equip(ServerPlayer p,String mob,boolean attack){p.setData(ArcanaTarot.VOODOO_SLOT,new ItemStack((attack?ArcanaTarot.ATTACK_DOLLS:ArcanaTarot.DOLLS).get(mob).get()));}
    private static <T extends Mob> T mob(GameTestHelper h,EntityType<T> type,ServerPlayer p){T m=type.create(h.getLevel());m.setPos(p.getX(),p.getY(),p.getZ()+3);m.setNoAi(true);h.getLevel().addFreshEntity(m);return m;}
    @GameTest(template="test_empty") public static void everyVanillaMobHasBothDollsAndImprint(GameTestHelper h){
        List<String> missing=new ArrayList<>();int mobs=0;
        for(var type:BuiltInRegistries.ENTITY_TYPE){
            var key=BuiltInRegistries.ENTITY_TYPE.getKey(type);if(!key.getNamespace().equals("minecraft")||type==EntityType.PLAYER)continue;
            Entity e=type.create(h.getLevel());
            if(e instanceof Mob){mobs++;if(!VoodooCatalog.BY_MOB.containsKey(key.getPath()))missing.add(key.getPath());}
            if(e!=null)e.discard();
        }
        h.assertTrue(missing.isEmpty(),"Missing vanilla Mob types: "+missing);
        h.assertTrue(mobs==VoodooCatalog.ALL.size()&&mobs==ArcanaTarot.DOLLS.size()&&mobs==ArcanaTarot.ATTACK_DOLLS.size()&&mobs==ArcanaTarot.MOB_MARKS.size(),"Exactly one passive doll, attacking doll and imprint for every mob: "+mobs);h.succeed();
    }
    @GameTest(template="test_empty") public static void allSpeciesHaveRealSurvivalRecipes(GameTestHelper h){
        for(var d:VoodooCatalog.ALL){
            var passive=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(ArcanaTarot.id("voodoo_"+d.mob())).orElseThrow().value();
            var input=CraftingInput.of(3,1,List.of(new ItemStack(ArcanaTarot.BLANK_DOLL.get()),new ItemStack(ArcanaTarot.MOB_MARKS.get(d.mob()).get()),new ItemStack(Items.POPPY)));
            h.assertTrue(passive.matches(input,h.getLevel())&&passive.assemble(input,h.getLevel().registryAccess()).is(ArcanaTarot.DOLLS.get(d.mob()).get()),"Passive crafting "+d.mob());
            var attack=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(ArcanaTarot.id("attacking_voodoo_"+d.mob())).orElseThrow().value();
            input=CraftingInput.of(2,2,List.of(new ItemStack(ArcanaTarot.DOLLS.get(d.mob()).get()),new ItemStack(Items.ECHO_SHARD),new ItemStack(Items.FERMENTED_SPIDER_EYE),new ItemStack(Items.IRON_INGOT)));
            h.assertTrue(attack.matches(input,h.getLevel())&&attack.assemble(input,h.getLevel().registryAccess()).is(ArcanaTarot.ATTACK_DOLLS.get(d.mob()).get()),"Attacking crafting "+d.mob());
        }h.succeed();
    }
    @GameTest(template="test_empty") public static void spiritSealCollectsWithoutHurtingMob(GameTestHelper h){
        ServerPlayer p=player(h);Zombie z=mob(h,EntityType.ZOMBIE,p);float health=z.getHealth();ItemStack seal=new ItemStack(ArcanaTarot.BLANK_MARK.get(),2);
        p.getInventory().setItem(0,seal);p.getInventory().selected=0;
        var result=ArcanaTarot.BLANK_MARK.get().interactLivingEntity(seal,p,z,InteractionHand.MAIN_HAND);
        h.assertTrue(result.consumesAction()&&seal.getCount()==1&&z.getHealth()==health&&p.getInventory().contains(new ItemStack(ArcanaTarot.MOB_MARKS.get("zombie").get())),"One seal becomes the right imprint without damage");h.succeed();
    }
    @GameTest(template="test_empty") public static void incenseCraftPreservesPotionAndReturnsBottle(GameTestHelper h){
        var recipe=(IncenseRecipe)h.getLevel().getRecipeManager().byKey(ArcanaTarot.id("incense")).orElseThrow().value();
        var input=CraftingInput.of(2,2,List.of(new ItemStack(Items.STICK),new ItemStack(Items.CHARCOAL),new ItemStack(Items.HONEYCOMB),potion(Potions.STRONG_SWIFTNESS)));
        ItemStack result=recipe.assemble(input,h.getLevel().registryAccess());
        h.assertTrue(recipe.matches(input,h.getLevel())&&result.is(ArcanaTarot.INCENSE.get())&&IncenseItem.effect(result).equals(MobEffects.MOVEMENT_SPEED),"Real custom recipe keeps useful effect");
        h.assertTrue(recipe.getRemainingItems(input).get(3).is(Items.GLASS_BOTTLE),"Bottle returned");
        var bad=CraftingInput.of(2,2,List.of(new ItemStack(Items.STICK),new ItemStack(Items.CHARCOAL),new ItemStack(Items.HONEYCOMB),potion(Potions.HARMING)));
        h.assertTrue(!recipe.matches(bad,h.getLevel()),"Harming rejected");
        bad=CraftingInput.of(2,2,List.of(new ItemStack(Items.STICK),new ItemStack(Items.CHARCOAL),new ItemStack(Items.HONEYCOMB),potion(Potions.HEALING)));
        h.assertTrue(!recipe.matches(bad,h.getLevel()),"Instant healing cannot turn into an unlimited aura");h.succeed();
    }
    @GameTest(template="test_empty") public static void incenseAuraCapsLevelAndRadius(GameTestHelper h){
        ServerPlayer p=player(h),far=player(h);far.setPos(p.getX()+20,p.getY(),p.getZ());p.removeEffect(MobEffects.MOVEMENT_SPEED);far.removeEffect(MobEffects.MOVEMENT_SPEED);
        IncenseItem.aura(h.getLevel(),p.position(),6,MobEffects.MOVEMENT_SPEED);
        h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SPEED)&&p.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier()==0&&!far.hasEffect(MobEffects.MOVEMENT_SPEED),"Near player receives I, outside receives nothing");
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,600,1));IncenseItem.aura(h.getLevel(),p.position(),6,MobEffects.MOVEMENT_SPEED);
        h.assertTrue(p.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier()==1,"Stronger existing potion is not weakened");h.succeed();
    }
    @GameTest(template="test_empty") public static void incenseHasThreeIgnitionsAndNonrepairableFuel(GameTestHelper h){
        ItemStack s=incense(Potions.NIGHT_VISION);
        for(int i=0;i<3;i++){h.assertTrue(IncenseItem.ignite(s),"Ignition "+i);IncenseItem.burn(s);IncenseItem.snuff(s);}
        h.assertTrue(!IncenseItem.ignite(s)&&IncenseItem.lights(s)==3&&s.getDamageValue()==3,"Fourth ignition rejected with fuel retained");
        h.assertTrue(!s.isRepairable()&&!s.isEnchantable(),"Fuel cannot be repaired or enchanted");
        s.setDamageValue(0);h.assertTrue(IncenseItem.spent(s)==3,"Persistent fuel ledger survives a cosmetic durability reset");h.succeed();
    }
    @GameTest(template="test_empty") public static void incenseHeldBurnsButBackpackExtinguishes(GameTestHelper h){
        ServerPlayer p=player(h);ItemStack s=incense(Potions.FIRE_RESISTANCE);p.getInventory().setItem(0,s);p.getInventory().selected=0;IncenseItem.ignite(s);
        ArcanaTarot.INCENSE.get().inventoryTick(s,h.getLevel(),p,0,true);h.assertTrue(IncenseItem.spent(s)==1&&IncenseItem.lit(s),"Held incense burns exactly one tick");
        p.getInventory().setItem(0,ItemStack.EMPTY);p.getInventory().setItem(9,s);ArcanaTarot.INCENSE.get().inventoryTick(s,h.getLevel(),p,9,false);
        h.assertTrue(!IncenseItem.lit(s)&&IncenseItem.spent(s)==1,"Putting it in the backpack extinguishes without resetting resources");h.succeed();
    }
    @GameTest(template="test_empty") public static void movingIncenseIntoHolderPreservesFuelAndSave(GameTestHelper h){
        ServerPlayer p=player(h);BlockPos pos=h.absolutePos(new BlockPos(4,2,4));h.getLevel().setBlock(pos,ArcanaTarot.INCENSE_HOLDER.get().defaultBlockState(),3);
        IncenseHolderEntity holder=(IncenseHolderEntity)h.getLevel().getBlockEntity(pos);ItemStack s=incense(Potions.FIRE_RESISTANCE);IncenseItem.ignite(s);for(int i=0;i<37;i++)IncenseItem.burn(s);
        h.assertTrue(holder.insert(s,p)&&s.isEmpty()&&IncenseItem.spent(holder.contents())==37&&IncenseItem.lights(holder.contents())==1,"Transfer does not duplicate or refill");
        CompoundTag data=holder.saveWithFullMetadata(h.getLevel().registryAccess());IncenseHolderEntity loaded=(IncenseHolderEntity)BlockEntity.loadStatic(pos,holder.getBlockState(),data,h.getLevel().registryAccess());
        h.assertTrue(loaded!=null&&IncenseItem.spent(loaded.contents())==37&&IncenseItem.lit(loaded.contents())&&IncenseItem.lights(loaded.contents())==1,"Holder NBT roundtrip preserves exact fuel, ignitions and flame");h.succeed();
    }
    @GameTest(template="test_empty",timeoutTicks=70) public static void holderReallyTicksAndBuffsNearbyPlayer(GameTestHelper h){
        ServerPlayer p=player(h);p.removeEffect(MobEffects.FIRE_RESISTANCE);BlockPos pos=p.blockPosition().offset(2,0,0);h.getLevel().setBlock(pos,ArcanaTarot.INCENSE_HOLDER.get().defaultBlockState(),3);
        var holder=(IncenseHolderEntity)h.getLevel().getBlockEntity(pos);ItemStack s=incense(Potions.FIRE_RESISTANCE);holder.insert(s,p);holder.ignite();
        h.runAtTickTime(42,()->{h.assertTrue(IncenseItem.spent(holder.contents())>=35&&p.hasEffect(MobEffects.FIRE_RESISTANCE),"Server ticks spend fuel and emit real aura effects");holder.snuff();h.succeed();});
    }
    @GameTest(template="test_empty") public static void oneDollEquipsAndExcessReturnsToWorld(GameTestHelper h){
        ServerPlayer p=player(h);p.getInventory().setItem(0,new ItemStack(ArcanaTarot.DOLLS.get("zombie").get()));p.getInventory().setItem(1,new ItemStack(ArcanaTarot.DOLLS.get("ocelot").get()));VoodooPowers.normalize(p);
        h.assertTrue(VoodooPowers.equipped(p).is(ArcanaTarot.DOLLS.get("zombie").get())&&p.getInventory().getItem(0).isEmpty()&&p.getInventory().getItem(1).isEmpty(),"Only one belt doll remains");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3),e->e.getItem().is(ArcanaTarot.DOLLS.get("ocelot").get())).isEmpty(),"Excess doll drops instead of being deleted");
        var event=new ItemEntityPickupEvent.Pre(p,new ItemEntity(h.getLevel(),p.getX(),p.getY(),p.getZ(),new ItemStack(ArcanaTarot.DOLLS.get("cat").get())));VoodooPowers.pickup(event);
        h.assertTrue(event.canPickup()==TriState.FALSE,"Second doll pickup rejected");h.succeed();
    }
    @GameTest(template="test_empty") public static void dollSlotAndCooldownSurvivePlayerSave(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"horse",false);p.getPersistentData().putLong(VoodooPowers.NEXT,999999);
        CompoundTag tag=p.saveWithoutId(new CompoundTag());ServerPlayer loaded=player(h);loaded.load(tag);
        h.assertTrue(VoodooPowers.equipped(loaded).is(ArcanaTarot.DOLLS.get("horse").get())&&loaded.getPersistentData().getLong(VoodooPowers.NEXT)==999999,"Actual Player NBT saves belt attachment and cooldown");h.succeed();
    }
    @GameTest(template="test_empty") public static void passiveBonusIsSmallAndRemovedOnUnequip(GameTestHelper h){
        ServerPlayer p=player(h);double speed=p.getAttributeValue(Attributes.MOVEMENT_SPEED);equip(p,"horse",false);VoodooPowers.refresh(p);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-speed*1.05)<.00001,"One small +5% movement bonus");
        p.setData(ArcanaTarot.VOODOO_SLOT,ItemStack.EMPTY);VoodooPowers.refresh(p);h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-speed)<.00001,"Unequipping removes bonus");h.succeed();
    }
    @GameTest(template="test_empty") public static void zombieDisguiseMatchesSpeciesAndAllowsRetaliation(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"zombie",false);Zombie z=mob(h,EntityType.ZOMBIE,p);Husk husk=mob(h,EntityType.HUSK,p);
        z.setTarget(p);husk.setTarget(p);h.assertTrue(z.getTarget()==null&&husk.getTarget()==p,"Zombie disguise affects exact species only");
        z.hurt(p.damageSources().playerAttack(p),1);z.setTarget(p);h.assertTrue(z.getTarget()==p,"Attacking a disguised mob reveals the player");h.succeed();
    }
    @GameTest(template="test_empty") public static void ocelotDisarmsNaturalCreeperButNotIgnitedOne(GameTestHelper h){
        ServerPlayer p=player(h);Creeper c=mob(h,EntityType.CREEPER,p);c.setTarget(p);c.setSwellDir(1);equip(p,"ocelot",false);VoodooPowers.refresh(p);
        h.assertTrue(c.getTarget()==null&&c.getSwellDir()<0,"Ocelot doll stops natural attack and fuse");
        c.ignite();VoodooPowers.refresh(p);h.assertTrue(c.isIgnited(),"Manually ignited creeper is not magically defused");h.succeed();
    }
    @GameTest(template="test_empty") public static void curseKillsOneExactZombiePaysAndSharesCooldown(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"zombie",true);p.getInventory().setItem(0,new ItemStack(Items.AMETHYST_SHARD,6));Zombie z=mob(h,EntityType.ZOMBIE,p);
        h.assertTrue(VoodooPowers.strike(p,z)&&z.isDeadOrDying()&&p.getInventory().getItem(0).getCount()==4,"One matching ordinary zombie dies, exactly two shards paid");
        equip(p,"husk",true);Husk husk=mob(h,EntityType.HUSK,p);h.assertTrue(!VoodooPowers.strike(p,husk)&&husk.isAlive()&&p.getInventory().getItem(0).getCount()==4,"Swapping dolls cannot bypass shared cooldown");h.succeed();
    }
    @GameTest(template="test_empty") public static void wrongSpeciesMissingFuelAndInvulnerabilityAreFree(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"zombie",true);Husk husk=mob(h,EntityType.HUSK,p);Zombie z=mob(h,EntityType.ZOMBIE,p);
        h.assertTrue(!VoodooPowers.strike(p,husk)&&!VoodooPowers.strike(p,z)&&p.getPersistentData().getLong(VoodooPowers.NEXT)==0,"Wrong type and missing fuel fail without cooldown");
        p.getInventory().setItem(0,new ItemStack(Items.AMETHYST_SHARD,2));z.setInvulnerable(true);
        h.assertTrue(!VoodooPowers.strike(p,z)&&p.getInventory().getItem(0).getCount()==2&&p.getPersistentData().getLong(VoodooPowers.NEXT)==0,"Rejected damage costs nothing");h.succeed();
    }
    @GameTest(template="test_empty") public static void curseCannotHitThroughSolidWall(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"zombie",true);p.setYRot(0);p.setXRot(0);p.getInventory().setItem(0,new ItemStack(Items.AMETHYST_SHARD,2));Zombie z=mob(h,EntityType.ZOMBIE,p);
        for(int y=0;y<3;y++)h.getLevel().setBlock(p.blockPosition().offset(0,y,1),Blocks.STONE.defaultBlockState(),3);
        h.assertTrue(!VoodooPowers.cast(p)&&z.isAlive()&&p.getInventory().getItem(0).getCount()==2,"Server aim ray stops at a wall");h.succeed();
    }
    @GameTest(template="test_empty") public static void powerfulMobTakesTenDamageAndPetIsProtected(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"iron_golem",true);p.getInventory().setItem(0,new ItemStack(Items.AMETHYST_SHARD,4));var golem=mob(h,EntityType.IRON_GOLEM,p);float before=golem.getHealth();
        h.assertTrue(VoodooPowers.strike(p,golem)&&golem.isAlive()&&Math.abs(golem.getHealth()-(before-10))<.001,"A 100 HP golem takes exactly 10 damage instead of instant death");
        p.getPersistentData().remove(VoodooPowers.NEXT);equip(p,"wolf",true);Wolf wolf=mob(h,EntityType.WOLF,p);wolf.setTame(true,true);wolf.setOwnerUUID(p.getUUID());
        h.assertTrue(!VoodooPowers.strike(p,wolf)&&wolf.isAlive()&&p.getInventory().getItem(0).getCount()==2,"Tamed animals protected without payment");h.succeed();
    }
    @GameTest(template="test_empty") public static void beltDropsOnceOnDeathAndHonorsKeepInventory(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"cow",false);var rules=h.getLevel().getGameRules();boolean old=rules.getBoolean(GameRules.RULE_KEEPINVENTORY);
        try{
            rules.getRule(GameRules.RULE_KEEPINVENTORY).set(false,h.getLevel().getServer());var drops=new ArrayList<ItemEntity>();VoodooPowers.death(new LivingDropsEvent(p,p.damageSources().generic(),drops,true));
            h.assertTrue(drops.size()==1&&VoodooPowers.equipped(p).isEmpty(),"Exactly one belt doll is dropped and removed");
            equip(p,"cow",false);rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true,h.getLevel().getServer());drops.clear();VoodooPowers.death(new LivingDropsEvent(p,p.damageSources().generic(),drops,true));
            h.assertTrue(drops.isEmpty()&&!VoodooPowers.equipped(p).isEmpty(),"keepInventory retains belt without duplicate drops");
        }finally{rules.getRule(GameRules.RULE_KEEPINVENTORY).set(old,h.getLevel().getServer());}h.succeed();
    }
    @GameTest(template="test_empty") public static void regenerationAuraKeepsOriginalHealingPhase(GameTestHelper h){
        ServerPlayer p=player(h);p.removeEffect(MobEffects.REGENERATION);p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,20,0));
        IncenseItem.aura(h.getLevel(),p.position(),6,MobEffects.REGENERATION);
        h.assertTrue(p.getEffect(MobEffects.REGENERATION).getDuration()==120,"Extending regeneration by 100 preserves the existing duration modulo 50; no extra healing on refresh");h.succeed();
    }
    @GameTest(template="test_empty") public static void dragonCurseUsesHeadDamageInsteadOfBodyReduction(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"ender_dragon",true);p.getInventory().setItem(0,new ItemStack(Items.AMETHYST_SHARD,4));
        var dragon=EntityType.ENDER_DRAGON.create(h.getLevel());dragon.setPos(p.getX(),p.getY(),p.getZ()+3);dragon.setNoAi(true);float before=dragon.getHealth();
        h.assertTrue(VoodooPowers.strike(p,dragon)&&dragon.isAlive()&&Math.abs(dragon.getHealth()-(before-10))<.001,"Dragon receives ten base damage through the proper multipart hook, never an instant kill");
        dragon.discard();h.succeed();
    }

    @GameTest(template="test_empty") public static void explicitStowAllowsCraftingAndDoesNotReequipAutomatically(GameTestHelper h){
        ServerPlayer p=player(h);equip(p,"horse",false);VoodooPowers.refresh(p);double boosted=p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(VoodooPowers.stow(p),"Doll can be taken into the backpack for crafting");VoodooPowers.normalize(p);
        h.assertTrue(VoodooPowers.equipped(p).isEmpty()&&p.getInventory().contains(new ItemStack(ArcanaTarot.DOLLS.get("horse").get()))&&p.getAttributeValue(Attributes.MOVEMENT_SPEED)<boosted,"Stowed doll stays a normal ingredient and passive is removed");
        h.assertTrue(VoodooPowers.wear(p)&&VoodooPowers.equipped(p).is(ArcanaTarot.DOLLS.get("horse").get())&&!p.getInventory().contains(new ItemStack(ArcanaTarot.DOLLS.get("horse").get())),"Re-equip moves the same item back without a duplicate");h.succeed();
    }

    @GameTest(template="test_empty") public static void droppedIncenseExtinguishesWithASynchronizedItemReplacement(GameTestHelper h){
        ItemStack s=incense(Potions.FIRE_RESISTANCE);IncenseItem.ignite(s);IncenseItem.burn(s);
        var pos=h.absolutePos(new BlockPos(2,2,2));ItemEntity entity=new ItemEntity(h.getLevel(),pos.getX(),pos.getY(),pos.getZ(),s);
        ItemStack before=entity.getItem();ArcanaTarot.INCENSE.get().onEntityItemUpdate(before,entity);
        h.assertTrue(!IncenseItem.lit(entity.getItem())&&IncenseItem.spent(entity.getItem())==1&&IncenseItem.lights(entity.getItem())==1&&before!=entity.getItem(),"Dropped item replaces synced stack, extinguishes and retains exact resource");h.succeed();
    }

}
