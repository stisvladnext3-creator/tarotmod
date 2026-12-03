package com.arcanatarot;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.*;
import java.util.*;

@Mod(ArcanaTarot.ID)
public final class ArcanaTarot {
    public static final String ID="arcanatarot";
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID,path); }
    public static final DeferredRegister<RecipeSerializer<?>> RECIPES=DeferredRegister.create(Registries.RECIPE_SERIALIZER,ID);
    public static final DeferredHolder<RecipeSerializer<?>,SimpleCraftingRecipeSerializer<IncenseRecipe>> INCENSE_RECIPE=RECIPES.register("incense",()->new SimpleCraftingRecipeSerializer<>(IncenseRecipe::new));
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS=DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES,ID);
    public static final DeferredHolder<AttachmentType<?>,AttachmentType<ItemStack>> VOODOO_SLOT=ATTACHMENTS.register("voodoo_belt",()->AttachmentType.builder(()->ItemStack.EMPTY).serialize(ItemStack.OPTIONAL_CODEC).copyOnDeath().sync(ItemStack.OPTIONAL_STREAM_CODEC).build());
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
    public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,ID);
    public static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>> LOOT=DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,ID);
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,com.mojang.serialization.MapCodec<CardLootModifier>> CARD_LOOT=LOOT.register("card_discovery",()->CardLootModifier.CODEC);
    public static final List<String> CARD_IDS=CardCatalog.ALL.stream().map(CardCatalog.Card::id).toList();
    public static final Map<String,DeferredItem<Item>> CARDS=new LinkedHashMap<>();
    public static final Map<String,DeferredItem<Item>> MOB_MARKS=new LinkedHashMap<>(), DOLLS=new LinkedHashMap<>(), ATTACK_DOLLS=new LinkedHashMap<>();
    public static final DeferredItem<Item> BLANK_MARK=ITEMS.register("blank_spirit_mark",()->new VoodooMarkItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> BLANK_DOLL=ITEMS.registerSimpleItem("blank_voodoo_doll",new Item.Properties().stacksTo(16));
    public static final DeferredHolder<MenuType<?>,MenuType<VoodooMenu>> VOODOO_MENU=MENUS.register("voodoo_belt",()->new MenuType<>(VoodooMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredItem<Item> INCENSE=ITEMS.register("incense",()->new IncenseItem(new Item.Properties().durability(IncenseItem.FUEL).setNoRepair()));
    public static final DeferredBlock<IncenseHolderBlock> INCENSE_HOLDER=BLOCKS.register("incense_holder",()->new IncenseHolderBlock(BlockBehaviour.Properties.of().strength(2.5f).noOcclusion().lightLevel(s->s.getValue(IncenseHolderBlock.LIT)?7:0)));
    public static final DeferredItem<BlockItem> INCENSE_HOLDER_ITEM=ITEMS.registerSimpleBlockItem("incense_holder",INCENSE_HOLDER);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<IncenseHolderEntity>> INCENSE_HOLDER_ENTITY=ENTITIES.register("incense_holder",()->BlockEntityType.Builder.of(IncenseHolderEntity::new,INCENSE_HOLDER.get()).build(null));
    public static final DeferredItem<Item> DECK=ITEMS.register("tarot_deck",()->new DeckItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> NOTE=ITEMS.register("divination_note",()->new DivinationNoteItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> PACK=ITEMS.register("sealed_arcana",()->new SealedArcanaItem(new Item.Properties().stacksTo(16)));
    public static final DeferredBlock<TarotTableBlock> TAROT_TABLE=BLOCKS.register("tarot_table",()->new TarotTableBlock(BlockBehaviour.Properties.of().strength(3.5f).lightLevel(s->9).noOcclusion()));
    public static final DeferredItem<BlockItem> TAROT_TABLE_ITEM=ITEMS.registerSimpleBlockItem("tarot_table",TAROT_TABLE);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<TarotTableEntity>> TABLE_ENTITY=ENTITIES.register("tarot_table",()->BlockEntityType.Builder.of(TarotTableEntity::new,TAROT_TABLE.get()).build(null));
    public static final DeferredHolder<EntityType<?>,EntityType<ThrownTarotCard>> THROWN_CARD=ENTITY_TYPES.register("thrown_tarot_card",
        ()->EntityType.Builder.<ThrownTarotCard>of(ThrownTarotCard::new,MobCategory.MISC).sized(.25f,.25f).clientTrackingRange(4).updateInterval(10).build("arcanatarot:thrown_tarot_card"));
    public static final DeferredHolder<MenuType<?>,MenuType<DeckMenu>> DECK_MENU=MENUS.register("tarot_deck",()->new MenuType<>(DeckMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>,MenuType<TarotTableMenu>> TABLE_MENU=MENUS.register("tarot_table",()->new MenuType<>(TarotTableMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> TAB=TABS.register("tarot",()->CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.arcanatarot")).icon(()->DECK.get().getDefaultInstance())
        .displayItems((params,out)->{out.accept(DECK.get());out.accept(TAROT_TABLE_ITEM.get());out.accept(PACK.get());CARDS.values().forEach(c->out.accept(c.get()));
            RitualContent.creativeItems().forEach(out::accept);out.accept(INCENSE_HOLDER_ITEM.get());out.accept(BLANK_MARK.get());out.accept(BLANK_DOLL.get());
            for(var potion:List.of(net.minecraft.world.item.alchemy.Potions.SWIFTNESS,net.minecraft.world.item.alchemy.Potions.STRENGTH,net.minecraft.world.item.alchemy.Potions.REGENERATION,net.minecraft.world.item.alchemy.Potions.FIRE_RESISTANCE,net.minecraft.world.item.alchemy.Potions.WATER_BREATHING,net.minecraft.world.item.alchemy.Potions.NIGHT_VISION,net.minecraft.world.item.alchemy.Potions.LEAPING,net.minecraft.world.item.alchemy.Potions.SLOW_FALLING,net.minecraft.world.item.alchemy.Potions.INVISIBILITY)){
                ItemStack smoke=new ItemStack(INCENSE.get());smoke.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS,new net.minecraft.world.item.alchemy.PotionContents(potion));out.accept(smoke);
            }
            DOLLS.values().forEach(d->out.accept(d.get()));ATTACK_DOLLS.values().forEach(d->out.accept(d.get()));}).build());
    static {
        for(VoodooCatalog.Doll doll:VoodooCatalog.ALL){
            String mob=doll.mob();
            MOB_MARKS.put(mob,ITEMS.register("spirit_mark_"+mob,()->new SpiritImprintItem(mob,new Item.Properties())));
            DOLLS.put(mob,ITEMS.register("voodoo_"+mob,()->new VoodooDollItem(doll,false,new Item.Properties().stacksTo(1))));
            ATTACK_DOLLS.put(mob,ITEMS.register("attacking_voodoo_"+mob,()->new VoodooDollItem(doll,true,new Item.Properties().stacksTo(1))));
        }
        for (String id:CARD_IDS) CARDS.put(id,ITEMS.register(id,()->new TarotCardItem(id,new Item.Properties().stacksTo(16)))); }
    public ArcanaTarot(IEventBus bus) {
        RitualContent.register();
        ITEMS.register(bus);BLOCKS.register(bus);RECIPES.register(bus);ATTACHMENTS.register(bus);TABS.register(bus);ENTITY_TYPES.register(bus);MENUS.register(bus);ENTITIES.register(bus);LOOT.register(bus);
        NeoForge.EVENT_BUS.register(TarotBonuses.class);
        NeoForge.EVENT_BUS.register(TarotEvents.class);
        NeoForge.EVENT_BUS.register(VoodooPowers.class);
        bus.addListener(VoodooNetwork::register);
        bus.addListener(RitualNetwork::register);
        NeoForge.EVENT_BUS.register(RitualEvents.class);
    }
}
