package com.arcanatarot;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/** One species per vanilla Mob entity type, including command-only Giant and Illusioner. */
public final class VoodooCatalog {
    public enum Gift {VEIL,REPEL,SPEED,ARMOR,WATER,FALL,FIRE,LUCK,MINING,KNOCKBACK,MAGIC,BLAST,SONIC,WITHER,LEVITATION,DAMAGE}
    public record Doll(String mob,Gift gift){
        public Component mobName(){return Component.translatable("entity.minecraft."+mob);}
        public Component description(){return Component.translatable("voodoo.arcanatarot."+gift.name().toLowerCase(Locale.ROOT));}
        public EntityType<?> type(){return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace(mob));}
    }
    public static final List<Doll> ALL=new ArrayList<>();
    public static final Map<String,Doll> BY_MOB=new LinkedHashMap<>();
    private static void add(Gift gift,String mobs){for(String mob:mobs.split(" ")){Doll d=new Doll(mob,gift);if(BY_MOB.put(mob,d)!=null)throw new IllegalStateException("Duplicate mob "+mob);ALL.add(d);}}
    static {
        add(Gift.VEIL,"zombie husk drowned zombie_villager skeleton stray bogged pillager vindicator witch spider cave_spider enderman guardian creeper piglin zombified_piglin hoglin zoglin");
        add(Gift.REPEL,"cat ocelot");
        add(Gift.SPEED,"horse donkey mule camel llama trader_llama wolf fox goat skeleton_horse zombie_horse");
        add(Gift.ARMOR,"cow mooshroom pig sheep armadillo panda polar_bear");
        add(Gift.WATER,"axolotl cod salmon tropical_fish pufferfish squid glow_squid dolphin turtle tadpole frog");
        add(Gift.FALL,"chicken parrot phantom bat bee allay rabbit slime");
        add(Gift.FIRE,"blaze ghast magma_cube strider");
        add(Gift.LUCK,"villager wandering_trader");
        add(Gift.MINING,"silverfish endermite sniffer");
        add(Gift.KNOCKBACK,"iron_golem snow_golem ravager breeze");
        add(Gift.MAGIC,"evoker illusioner vex elder_guardian");
        add(Gift.BLAST,"ender_dragon");
        add(Gift.SONIC,"warden");
        add(Gift.WITHER,"wither wither_skeleton");
        add(Gift.LEVITATION,"shulker");
        add(Gift.DAMAGE,"giant piglin_brute");
    }
    private VoodooCatalog(){}
}
