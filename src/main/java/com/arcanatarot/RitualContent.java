package com.arcanatarot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.*;
import java.util.List;
/** Common registrations. No client classes are loaded on a dedicated server. */
public final class RitualContent {
    public static final DeferredBlock<Block> SALT_ORE=ArcanaTarot.BLOCKS.register("rock_salt_ore",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE)));
    public static final DeferredItem<BlockItem> SALT_ORE_ITEM=ArcanaTarot.ITEMS.registerSimpleBlockItem("rock_salt_ore",SALT_ORE);
    public static final DeferredItem<Item> ROCK_SALT=item("rock_salt"),EARTH=item("enchanted_earth"),MIXTURE=item("salt_mixture"),CALCINED=item("calcined_salt"),SALT=item("thursday_salt");
    public static final DeferredItem<Item> EARTH_SCROLL=ArcanaTarot.ITEMS.register("earth_chant_scroll",()->new ChantScrollItem(0,new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> SALT_SCROLL=ArcanaTarot.ITEMS.register("salt_chant_scroll",()->new ChantScrollItem(1,new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> SYRINGE=ArcanaTarot.ITEMS.register("blood_syringe",()->new BloodSyringeItem(new Item.Properties().durability(BloodSyringeItem.USES).setNoRepair()));
    public static final DeferredItem<Item> BLOOD=ArcanaTarot.ITEMS.register("filled_blood_syringe",()->new RitualIngredientItem("blood",new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CARCASS=ArcanaTarot.ITEMS.register("pig_carcass",()->new RitualIngredientItem("carcass",new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> COW_CARCASS=ArcanaTarot.ITEMS.register("cow_carcass",()->new RitualIngredientItem("cow_carcass",new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SHEEP_CARCASS=ArcanaTarot.ITEMS.register("sheep_carcass",()->new RitualIngredientItem("sheep_carcass",new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> BLACK_FLAME_SIGIL=ArcanaTarot.ITEMS.register("black_flame_sigil",()->new RitualIngredientItem("black_flame_sigil",new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> VOID_HEART=ArcanaTarot.ITEMS.register("void_heart",()->new RitualIngredientItem("void_heart",new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> BONE_ORACLE=ArcanaTarot.ITEMS.register("bone_oracle",()->new RitualIngredientItem("bone_oracle",new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SwordItem> KNIFE=ArcanaTarot.ITEMS.register("ritual_knife",()->new RitualKnifeItem(new Item.Properties().attributes(SwordItem.createAttributes(Tiers.IRON,1,-2.4f))));
    public static final DeferredBlock<ChantTableBlock> CHANT_TABLE=ArcanaTarot.BLOCKS.register("chant_table",()->new ChantTableBlock(BlockBehaviour.Properties.of().strength(3).noOcclusion().lightLevel(s->7)));
    public static final DeferredItem<BlockItem> CHANT_TABLE_ITEM=ArcanaTarot.ITEMS.registerSimpleBlockItem("chant_table",CHANT_TABLE);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<ChantTableEntity>> CHANT_ENTITY=ArcanaTarot.ENTITIES.register("chant_table",()->BlockEntityType.Builder.of(ChantTableEntity::new,CHANT_TABLE.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<ChantTableMenu>> CHANT_MENU=ArcanaTarot.MENUS.register("chant_table",()->new MenuType<>(ChantTableMenu::new,FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredBlock<RitualSiteBlock> SITE=ArcanaTarot.BLOCKS.register("ritual_site",()->new RitualSiteBlock(BlockBehaviour.Properties.of().strength(4).noOcclusion().lightLevel(s->5)));
    public static final DeferredBlock<RitualPartBlock> PART=ArcanaTarot.BLOCKS.register("ritual_part",()->new RitualPartBlock(BlockBehaviour.Properties.of().strength(4).noOcclusion().lightLevel(s->RitualSiteBlock.isCandle(s.getValue(RitualPartBlock.PART))?9:0)));
    public static final DeferredItem<BlockItem> SITE_ITEM=ArcanaTarot.ITEMS.register("ritual_site",()->new RitualSiteItem(SITE.get(),new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<RitualSiteEntity>> SITE_ENTITY=ArcanaTarot.ENTITIES.register("ritual_site",()->BlockEntityType.Builder.of(RitualSiteEntity::new,SITE.get()).build(null));
    private static DeferredItem<Item> item(String id){return ArcanaTarot.ITEMS.register(id,()->new RitualIngredientItem(id,new Item.Properties()));}
    public static List<ItemLike> creativeItems(){return List.of(SITE_ITEM.get(),CHANT_TABLE_ITEM.get(),SALT_ORE_ITEM.get(),ROCK_SALT.get(),EARTH_SCROLL.get(),SALT_SCROLL.get(),SYRINGE.get(),BLOOD.get(),EARTH.get(),MIXTURE.get(),CALCINED.get(),SALT.get(),KNIFE.get(),CARCASS.get(),COW_CARCASS.get(),SHEEP_CARCASS.get(),BLACK_FLAME_SIGIL.get(),VOID_HEART.get(),BONE_ORACLE.get());}
    public static void register(){}
    private RitualContent(){}
}
