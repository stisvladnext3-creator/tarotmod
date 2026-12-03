package com.arcanatarot;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Server-side state for the 3x3 ritual site. Offerings remain stored in the site between saves. */
public final class RitualSiteEntity extends BlockEntity {
    public static final int SALT_COST=4, DURATION=120;
    private ItemStack offering=ItemStack.EMPTY;
    private UUID caster;
    private int progress;

    public enum Rite {
        PIG_SOLSTICE("solstice",4,120),
        COW_HARVEST("cow_harvest",6,160),
        SHEEP_MOON("sheep_moon",3,120),
        BLACK_FLAME("black_flame",2,100),
        VOID_HEART("void_heart",3,140),
        BONE_ORACLE("bone_oracle",3,140);
        private final String id; private final int saltCost; private final int duration;
        Rite(String id,int saltCost,int duration){this.id=id;this.saltCost=saltCost;this.duration=duration;}
        public String id(){return id;} public int saltCost(){return saltCost;} public int duration(){return duration;}
    }

    public RitualSiteEntity(BlockPos p,BlockState s){super(RitualContent.SITE_ENTITY.get(),p,s);}
    /** Kept as a compatibility alias for older renderers and saved-game tools. */
    public ItemStack carcass(){return offering;}
    public ItemStack offering(){return offering;}
    public boolean busy(){return caster!=null;}
    public Rite rite(){return riteFor(offering);}
    private void changed(){setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}

    private static Rite riteFor(ItemStack stack){
        if(stack.is(RitualContent.CARCASS.get()))return Rite.PIG_SOLSTICE;
        if(stack.is(RitualContent.COW_CARCASS.get()))return Rite.COW_HARVEST;
        if(stack.is(RitualContent.SHEEP_CARCASS.get()))return Rite.SHEEP_MOON;
        if(stack.is(RitualContent.BLACK_FLAME_SIGIL.get()))return Rite.BLACK_FLAME;
        if(stack.is(RitualContent.VOID_HEART.get()))return Rite.VOID_HEART;
        if(stack.is(RitualContent.BONE_ORACLE.get()))return Rite.BONE_ORACLE;
        return null;
    }
    private static boolean isOffering(ItemStack stack){return riteFor(stack)!=null;}
    public boolean hang(ItemStack from){
        if(busy()||!offering.isEmpty()||!isOffering(from))return false;
        offering=from.split(1);changed();return true;
    }
    private static int salts(Player p){int total=0;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(RitualContent.SALT.get()))total+=p.getInventory().getItem(i).getCount();return total;}
    private static void pay(Player p,int amount){int left=amount;for(int i=0;i<p.getInventory().getContainerSize()&&left>0;i++){ItemStack s=p.getInventory().getItem(i);if(s.is(RitualContent.SALT.get())){int n=Math.min(left,s.getCount());s.shrink(n);left-=n;}}p.getInventory().setChanged();}

    public boolean start(ServerPlayer p){
        if(!(level instanceof ServerLevel world)||busy()||!p.isAlive()||p.isSpectator()||p.level()!=level||p.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)>36)return false;
        Rite rite=rite();
        if(rite==null){p.displayClientMessage(Component.translatable("message.arcanatarot.site_needs",SALT_COST),true);return false;}
        if(rite==Rite.PIG_SOLSTICE&&!world.dimension().equals(Level.OVERWORLD)){p.displayClientMessage(Component.translatable("message.arcanatarot.overworld_only"),true);return false;}
        if(!RitualSiteBlock.complete(world,worldPosition)||!p.getAbilities().instabuild&&salts(p)<rite.saltCost()){
            p.displayClientMessage(Component.translatable("message.arcanatarot.rite_needs",Component.translatable("rite.arcanatarot."+rite.id()),rite.saltCost()),true);return false;
        }
        if(rite==Rite.PIG_SOLSTICE&&SolsticeData.get(world).active()){p.displayClientMessage(Component.translatable("message.arcanatarot.solstice_active"),true);return false;}
        caster=p.getUUID();progress=0;changed();p.displayClientMessage(Component.translatable("message.arcanatarot.rite_chant",Component.translatable("rite.arcanatarot."+rite.id())),true);return true;
    }

    public void interact(Player p,net.minecraft.world.InteractionHand hand){
        if(p.isSpectator()||!p.mayBuild()||p.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)>64)return;
        ItemStack s=p.getItemInHand(hand);
        if(hang(s))return;
        if(s.is(RitualContent.SALT.get())&&p instanceof ServerPlayer sp){start(sp);return;}
        if(p.isShiftKeyDown()&&s.isEmpty()&&!busy()&&!offering.isEmpty()){ItemStack out=offering;offering=ItemStack.EMPTY;if(!p.getInventory().add(out))p.drop(out,false);changed();return;}
        Rite rite=rite();
        p.displayClientMessage(Component.translatable(rite==null?"message.arcanatarot.site_needs":"message.arcanatarot.rite_ready",Component.translatable(rite==null?"rite.arcanatarot.solstice":"rite.arcanatarot."+rite.id())),true);
    }

    public static void tick(Level l,BlockPos pos,BlockState state,RitualSiteEntity t){
        if(!(l instanceof ServerLevel world)||!t.busy())return;
        Rite rite=t.rite();
        ServerPlayer p=world.getServer().getPlayerList().getPlayer(t.caster);
        int cost=rite==null?SALT_COST:rite.saltCost();
        int duration=rite==null?DURATION:rite.duration();
        if(rite==null||p==null||!p.isAlive()||p.isSpectator()||p.level()!=l||p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>36||!RitualSiteBlock.complete(l,pos)||t.offering.isEmpty()||!p.getAbilities().instabuild&&salts(p)<cost){t.caster=null;t.progress=0;t.changed();return;}
        if(++t.progress%20==0){world.sendParticles(rite==Rite.BLACK_FLAME?ParticleTypes.SOUL_FIRE_FLAME:ParticleTypes.ENCHANT,pos.getX()+.5,pos.getY()+1.5,pos.getZ()+.5,35,1,.7,1,.05);world.playSound(null,pos,net.minecraft.sounds.SoundEvents.BEACON_AMBIENT,net.minecraft.sounds.SoundSource.BLOCKS,.6f,.5f+t.progress/180f);}
        if(t.progress<duration)return;
        boolean success=t.complete(world,p,rite);
        if(success){if(!p.getAbilities().instabuild)pay(p,cost);t.offering=ItemStack.EMPTY;}
        t.caster=null;t.progress=0;t.changed();
    }

    private boolean complete(ServerLevel world,ServerPlayer caster,Rite rite){
        if(rite==Rite.PIG_SOLSTICE){
            if(!SolsticeData.get(world).start(world))return false;
            RitualNetwork.sync(world.getServer());world.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.arcanatarot.blood_sky"),false);return true;
        }
        AABB area=new AABB(worldPosition).inflate(16,8,16);
        for(ServerPlayer target:world.players()){
            if(target.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)>256)continue;
            switch(rite){
                case COW_HARVEST -> {effect(target,MobEffects.HERO_OF_THE_VILLAGE,6000,0);effect(target,MobEffects.SATURATION,12,1);effect(target,MobEffects.REGENERATION,400,0);}
                case SHEEP_MOON -> {effect(target,MobEffects.NIGHT_VISION,6000,0);effect(target,MobEffects.SLOW_FALLING,6000,0);effect(target,MobEffects.INVISIBILITY,3000,0);}
                case BLACK_FLAME -> {effect(target,MobEffects.FIRE_RESISTANCE,6000,0);effect(target,MobEffects.DAMAGE_BOOST,3000,1);effect(target,MobEffects.GLOWING,1200,0);}
                case VOID_HEART -> {effect(target,MobEffects.INVISIBILITY,3000,0);effect(target,MobEffects.MOVEMENT_SPEED,3000,1);effect(target,MobEffects.NIGHT_VISION,3000,0);}
                case BONE_ORACLE -> {effect(target,MobEffects.ABSORPTION,3000,1);effect(target,MobEffects.LUCK,3000,1);effect(target,MobEffects.GLOWING,1200,0);}
                default -> {}
            }
        }
        if(rite==Rite.VOID_HEART||rite==Rite.BONE_ORACLE){
            for(LivingEntity entity:world.getEntitiesOfClass(LivingEntity.class,area,e->e instanceof net.minecraft.world.entity.monster.Enemy))effect(entity,rite==Rite.VOID_HEART?MobEffects.DARKNESS:MobEffects.GLOWING,rite==Rite.VOID_HEART?160:1200,0);
        }
        world.sendParticles(rite==Rite.BLACK_FLAME?ParticleTypes.SOUL_FIRE_FLAME:rite==Rite.VOID_HEART?ParticleTypes.REVERSE_PORTAL:ParticleTypes.ENCHANT,posX(),posY(),posZ(),80,1.4,.8,1.4,.12);
        world.playSound(null,worldPosition,net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,net.minecraft.sounds.SoundSource.BLOCKS,1.0f,0.65f);
        world.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.arcanatarot.rite_complete",Component.translatable("rite.arcanatarot."+rite.id())),false);
        return true;
    }
    private double posX(){return worldPosition.getX()+.5;} private double posY(){return worldPosition.getY()+1.2;} private double posZ(){return worldPosition.getZ()+.5;}
    private static void effect(LivingEntity target,net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> type,int ticks,int amplifier){target.addEffect(new MobEffectInstance(type,ticks,amplifier));}

    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider p){super.saveAdditional(tag,p);tag.put("Offering",offering.isEmpty()?new CompoundTag():offering.save(p));}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider p){super.loadAdditional(tag,p);CompoundTag data=tag.contains("Offering")?tag.getCompound("Offering"):tag.getCompound("Carcass");ItemStack s=ItemStack.parseOptional(p,data);offering=isOffering(s)?s.copyWithCount(1):ItemStack.EMPTY;caster=null;progress=0;}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider p){return saveWithoutMetadata(p);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
