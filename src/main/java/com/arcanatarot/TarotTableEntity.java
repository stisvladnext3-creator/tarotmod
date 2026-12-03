package com.arcanatarot;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

public final class TarotTableEntity extends BaseContainerBlockEntity {
    public static final int INPUTS=4,SIZE=13;
    // Five divinations and four rituals. Rituals require a specific collected major arcana.
    public static final String[] RITUAL_ARCANA={"star","sun","moon","wheel_of_fortune"};
    public static final int[] SHARDS={3,4,5,7,8,8,10,10,12,3,4},LEVELS={1,1,2,3,3,3,4,4,5,1,2},REQUIRED={3,5,5,5,7,10,14,18,22,5,8};
    public static String requiredArcana(int mode){return mode>=9?(mode==9?"magician":"high_priestess"):mode>=5?RITUAL_ARCANA[mode-5]:null;}
    private static String cooldownKey(int mode){return mode>=9?"arcanatarot_next_scroll":mode>=5?"arcanatarot_next_ritual":"arcanatarot_next_divination";}
    public static Item scroll(int mode){return mode==9?RitualContent.EARTH_SCROLL.get():RitualContent.SALT_SCROLL.get();}
    public static final long[] COOLDOWN={1200,2400,2400,3600,6000,4800,6000,6000,7200,1200,1200};
    private NonNullList<ItemStack> items=NonNullList.withSize(SIZE,ItemStack.EMPTY);
    private final int[] fields=new int[12];
    public final ContainerData data=new ContainerData(){
        public int get(int i){return fields[i];}
        public void set(int i,int value){fields[i]=value;}
        public int getCount(){return fields.length;}
    };
    private UUID reader;
    private ItemStack expectedDeck=ItemStack.EMPTY;
    private DivinationSearch.OreTask search;
    private DivinationSearch.StructureTask structureSearch;
    private List<String> drawn=List.of();
    public TarotTableEntity(BlockPos pos,BlockState state){super(ArcanaTarot.TABLE_ENTITY.get(),pos,state);fields[2]=80;}
    @Override protected NonNullList<ItemStack> getItems(){return items;}
    @Override protected void setItems(NonNullList<ItemStack> list){items=list;}
    @Override public int getContainerSize(){return SIZE;}
    @Override protected Component getDefaultName(){return Component.translatable("block.arcanatarot.tarot_table");}
    @Override protected AbstractContainerMenu createMenu(int id,Inventory inventory){return new TarotTableMenu(id,inventory,this,data);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup){
        super.loadAdditional(tag,lookup);items=NonNullList.withSize(SIZE,ItemStack.EMPTY);ContainerHelper.loadAllItems(tag,items,lookup);
        fields[0]=Math.clamp(tag.getInt("spread"),0,10);fields[3]=0;
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.saveAdditional(tag,lookup);ContainerHelper.saveAllItems(tag,items,lookup);tag.putInt("spread",fields[0]);}
    public boolean busy(){return fields[3]==1;}
    public void mode(int mode){if(!busy()){fields[0]=Math.clamp(mode,0,10);fields[3]=0;setChanged();}}
    @Override public boolean canPlaceItem(int slot,ItemStack stack){
        if(busy()||slot>=INPUTS)return false;
        return switch(slot){case 0->stack.is(ArcanaTarot.DECK.get());case 1->stack.is(Items.AMETHYST_SHARD);case 2->stack.is(Items.PAPER);case 3->stack.is(Items.ENDER_EYE)||stack.is(Items.INK_SAC);default->false;};
    }
    @Override public ItemStack removeItem(int slot,int amount){return busy()&&slot<INPUTS?ItemStack.EMPTY:super.removeItem(slot,amount);}
    @Override public ItemStack removeItemNoUpdate(int slot){return busy()&&slot<INPUTS?ItemStack.EMPTY:super.removeItemNoUpdate(slot);}
    private int emptyOutput(){for(int i=INPUTS;i<SIZE;i++)if(items.get(i).isEmpty())return i;return -1;}
    private boolean resources(ServerPlayer p,int mode){
        return p.getAbilities().instabuild||(items.get(1).is(Items.AMETHYST_SHARD)&&items.get(1).getCount()>=SHARDS[mode]
            &&(mode==0||items.get(2).is(Items.PAPER))&&(mode!=4&&mode!=8||items.get(3).is(Items.ENDER_EYE))&&(mode<9||items.get(3).is(Items.INK_SAC))&&p.experienceLevel>=LEVELS[mode]);
    }
    private void message(Player p,String key,Object...args){p.displayClientMessage(Component.translatable("message.arcanatarot."+key,args),true);}
    public boolean start(ServerPlayer p){
        if(busy()||level==null||!stillValid(p))return false;
        int mode=fields[0];ItemStack deck=items.get(0);
        if(!deck.is(ArcanaTarot.DECK.get())||DeckState.count(deck)<REQUIRED[mode]){message(p,"need_cards",REQUIRED[mode]);return false;}
        if(mode>=5&&!DeckState.contains(deck,requiredArcana(mode))){
            message(p,"ritual_card",Component.translatable("item.arcanatarot."+requiredArcana(mode)));return false;
        }
        if((mode<5||mode>=9)&&emptyOutput()<0){message(p,"output_full");return false;}
        if(!resources(p,mode)){message(p,"need_resources",SHARDS[mode],LEVELS[mode]);return false;}
        String cooldownKey=cooldownKey(mode);
        long remaining=p.getPersistentData().getLong(cooldownKey)-p.server.overworld().getGameTime();
        if(remaining>0&&!p.getAbilities().instabuild){message(p,"cooldown",(remaining+19)/20);return false;}
        List<String> pool=new ArrayList<>(CardCatalog.ALL.stream().map(CardCatalog.Card::id).filter(id->DeckState.contains(deck,id)).toList());
        Collections.shuffle(pool,new Random(level.random.nextLong()));drawn=List.copyOf(pool.subList(0,REQUIRED[mode]));
        Arrays.fill(fields,5,12,0);fields[4]=drawn.size();
        for(int i=0;i<Math.min(drawn.size(),7);i++)fields[5+i]=ArcanaTarot.CARD_IDS.indexOf(drawn.get(i))+1;
        reader=p.getUUID();expectedDeck=deck.copy();fields[1]=0;fields[2]=Math.max(40,80-(int)drawn.stream().filter(c->CardCatalog.BY_ID.get(c).suit().equals("wands")).count()*8);fields[3]=1;
        search=mode>=1&&mode<=3?new DivinationSearch.OreTask((ServerLevel)level,worldPosition,mode,64,DivinationHistory.previous(p,level,mode)):null;
        structureSearch=mode==4?new DivinationSearch.StructureTask((ServerLevel)level,worldPosition,DivinationHistory.previous(p,level,mode)):null;
        setChanged();return true;
    }
    public static void serverTick(Level world,BlockPos pos,BlockState state,TarotTableEntity table){
        if(!(world instanceof ServerLevel level)||!table.busy())return;
        table.fields[1]++;
        boolean finished=(table.search==null||table.search.step())&&(table.structureSearch==null||table.structureSearch.step());
        if(table.fields[1]<table.fields[2]||!finished){
            if(table.fields[1]>800)table.fail(level.getServer().getPlayerList().getPlayer(table.reader),"search_failed");
            return;
        }
        ServerPlayer player=level.getServer().getPlayerList().getPlayer(table.reader);
        if(player==null||!player.isAlive()||player.level()!=level){table.fail(player,"search_failed");return;}
        int mode=table.fields[0];
        if(!ItemStack.isSameItemSameComponents(table.items.get(0),table.expectedDeck)||!table.resources(player,mode)||((mode<5||mode>=9)&&table.emptyOutput()<0)){table.fail(player,"inputs_changed");return;}
        long now=player.server.overworld().getGameTime();
        if(!player.getAbilities().instabuild&&player.getPersistentData().getLong(cooldownKey(mode))>now){table.fail(player,"inputs_changed");return;}
        ItemStack reward=ItemStack.EMPTY;
        DivinationSearch.Result found=null;
        if(mode>=9)reward=new ItemStack(scroll(mode));
        else if(mode==0)reward=table.gift(level);
        else if(mode<5){
            found=mode==4?table.structureSearch.result():table.search.result();
            if(found==null){table.fail(player,mode==4?"no_structure":"no_ore");return;}
            reward=DivinationNoteItem.create(level,found);
        }
        // Payment and output are one server-thread transaction, after successful validation/search.
        if(!player.getAbilities().instabuild){
            table.items.get(1).shrink(SHARDS[mode]);if(mode!=0)table.items.get(2).shrink(1);if(mode==4||mode==8||mode>=9)table.items.get(3).shrink(1);
            player.giveExperienceLevels(-LEVELS[mode]);player.getPersistentData().putLong(cooldownKey(mode),now+COOLDOWN[mode]);
        }
        if(mode>=5&&mode<9)TarotRituals.apply(player,mode);
        else table.items.set(table.emptyOutput(),reward);
        if(found!=null)DivinationHistory.record(player,level,mode,found.pos());
        table.fields[3]=2;table.search=null;table.structureSearch=null;table.setChanged();
        level.playSound(null,pos,net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,net.minecraft.sounds.SoundSource.BLOCKS,.6f,.8f);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,pos.getX()+.5,pos.getY()+1.1,pos.getZ()+.5,20,.3,.15,.3,.05);
        table.message(player,mode>=5&&mode<9?"ritual_completed":"completed");
    }
    private void fail(ServerPlayer p,String reason){fields[3]=3;search=null;structureSearch=null;setChanged();if(p!=null)message(p,reason);}
    private ItemStack gift(ServerLevel world){
        int pentacles=(int)drawn.stream().filter(c->CardCatalog.BY_ID.get(c).suit().equals("pentacles")).count();
        float roll=world.random.nextFloat()+Math.min(.10f,pentacles*.02f);
        if(roll<.50f)return new ItemStack(Items.IRON_INGOT,3+world.random.nextInt(4));
        if(roll<.75f)return new ItemStack(Items.GOLD_INGOT,2+world.random.nextInt(2));
        if(roll<.90f)return new ItemStack(Items.EMERALD,1+world.random.nextInt(2));
        if(roll<.98f)return new ItemStack(Items.DIAMOND,1);
        return new ItemStack(ArcanaTarot.PACK.get());
    }
}
