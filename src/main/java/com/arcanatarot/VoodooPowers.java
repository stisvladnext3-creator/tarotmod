package com.arcanatarot;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.*;

public final class VoodooPowers {
    public static final String STOWED="arcanatarot_voodoo_stowed";
    public static final String NEXT="arcanatarot_next_voodoo", PROVOKED="arcanatarot_voodoo_provoked";
    public static final int COOLDOWN=1200;
    private static boolean doll(ItemStack s){return s.getItem() instanceof VoodooDollItem;}
    public static ItemStack equipped(Player p){ItemStack s=p.getData(ArcanaTarot.VOODOO_SLOT);return doll(s)?s:ItemStack.EMPTY;}
    public static boolean ownsDoll(Player p){
        if(!equipped(p).isEmpty()||doll(p.containerMenu.getCarried()))return true;
        for(int i=0;i<p.getInventory().getContainerSize();i++)if(doll(p.getInventory().getItem(i)))return true;
        return false;
    }
    /** Never delete an excess doll: return it to the world and refuse another pickup. */
    public static void normalize(ServerPlayer p){
        ItemStack belt=equipped(p);boolean occupied=!belt.isEmpty();boolean changed=false;
        ItemStack carried=p.containerMenu.getCarried();
        if(doll(carried)){
            if(occupied){drop(p,carried.copy());p.containerMenu.setCarried(ItemStack.EMPTY);changed=true;}
            else occupied=true;
        }
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            ItemStack s=p.getInventory().getItem(i);if(!doll(s))continue;
            if(!occupied){
                occupied=true;
                if(p.getPersistentData().getBoolean(STOWED)){
                    if(s.getCount()>1){drop(p,s.copyWithCount(s.getCount()-1));s.setCount(1);changed=true;}
                    continue;
                }
                p.setData(ArcanaTarot.VOODOO_SLOT,s.copyWithCount(1));if(s.getCount()>1)drop(p,s.copyWithCount(s.getCount()-1));
            }else drop(p,s.copy());
            p.getInventory().setItem(i,ItemStack.EMPTY);changed=true;
        }
        if(!ownsDoll(p))p.getPersistentData().remove(STOWED);
        if(changed){p.inventoryMenu.broadcastChanges();p.containerMenu.broadcastChanges();}
    }
    /** Explicit storage intent is needed to keep the doll available to crafting and chest menus. */
    public static boolean stow(ServerPlayer p){
        ItemStack doll=equipped(p);if(doll.isEmpty()||p.getInventory().getFreeSlot()<0)return false;
        p.setData(ArcanaTarot.VOODOO_SLOT,ItemStack.EMPTY);p.getPersistentData().putBoolean(STOWED,true);
        p.getInventory().add(doll);refresh(p);p.inventoryMenu.broadcastChanges();p.containerMenu.broadcastChanges();return true;
    }
    public static boolean wear(ServerPlayer p){
        if(!equipped(p).isEmpty())return false;
        p.getPersistentData().remove(STOWED);normalize(p);refresh(p);return !equipped(p).isEmpty();
    }
    private static void drop(ServerPlayer p,ItemStack s){ItemEntity e=p.drop(s,false);if(e!=null)e.setPickUpDelay(40);}
    @SubscribeEvent public static void pickup(ItemEntityPickupEvent.Pre event){if(doll(event.getItemEntity().getItem())&&ownsDoll(event.getPlayer()))event.setCanPickup(TriState.FALSE);}
    @SubscribeEvent public static void death(LivingDropsEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&!p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)){
            ItemStack s=equipped(p);if(!s.isEmpty()){e.getDrops().add(new ItemEntity(p.level(),p.getX(),p.getY(),p.getZ(),s.copy()));p.setData(ArcanaTarot.VOODOO_SLOT,ItemStack.EMPTY);}
        }
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone e){e.getEntity().getPersistentData().putBoolean(STOWED,e.getOriginal().getPersistentData().getBoolean(STOWED));e.getEntity().getPersistentData().putLong(NEXT,e.getOriginal().getPersistentData().getLong(NEXT));e.getEntity().getPersistentData().putLong("arcanatarot_next_voodoo_levitation",e.getOriginal().getPersistentData().getLong("arcanatarot_next_voodoo_levitation"));}
    public static VoodooCatalog.Doll passive(Player p){ItemStack s=equipped(p);return s.getItem() instanceof VoodooDollItem d&&!d.attacking&&p.isAlive()&&!p.isSpectator()?d.doll:null;}
    private static boolean gift(Player p,VoodooCatalog.Gift gift){var d=passive(p);return d!=null&&d.gift()==gift;}
    private static boolean species(Mob mob,VoodooCatalog.Doll d){return mob.getType()==d.type();}
    private static boolean provoked(Mob m,Player p){return m.getPersistentData().hasUUID(PROVOKED)&&m.getPersistentData().getUUID(PROVOKED).equals(p.getUUID())&&m.getPersistentData().getLong(PROVOKED+"_until")>m.level().getGameTime();}
    @SubscribeEvent public static void target(LivingChangeTargetEvent event){
        if(!(event.getEntity() instanceof Mob mob)||!(event.getNewAboutToBeSetTarget() instanceof ServerPlayer p))return;
        var d=passive(p);if(d==null)return;
        if(d.gift()==VoodooCatalog.Gift.VEIL&&species(mob,d)&&!provoked(mob,p)||d.gift()==VoodooCatalog.Gift.REPEL&&mob instanceof Creeper c&&!c.isIgnited())event.setNewAboutToBeSetTarget(null);
    }
    @SubscribeEvent public static void damage(LivingIncomingDamageEvent event){
        if(event.getEntity() instanceof Mob mob&&event.getSource().getEntity() instanceof Player p){
            mob.getPersistentData().putUUID(PROVOKED,p.getUUID());mob.getPersistentData().putLong(PROVOKED+"_until",mob.level().getGameTime()+200);
        }
        if(event.getEntity() instanceof Player p&&!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)){
            var d=passive(p);if(d==null)return;
            boolean reduce=switch(d.gift()){
                case FIRE->event.getSource().is(DamageTypeTags.IS_FIRE);
                case BLAST->event.getSource().is(DamageTypeTags.IS_EXPLOSION);
                case SONIC->event.getSource().is(net.minecraft.world.damagesource.DamageTypes.SONIC_BOOM);
                case WITHER->event.getSource().is(net.minecraft.world.damagesource.DamageTypes.WITHER);
                case MAGIC->event.getSource().is(net.minecraft.world.damagesource.DamageTypes.MAGIC)||event.getSource().is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC);
                default->false;
            };if(reduce)event.setAmount(event.getAmount()*.85f);
        }
    }
    private static void modifier(Player p,Holder<Attribute> a,String name,double value,boolean percent){
        var instance=p.getAttribute(a);if(instance==null)return;ResourceLocation id=ArcanaTarot.id("voodoo/"+name);var old=instance.getModifier(id);
        if(old!=null&&old.amount()==value)return;if(old!=null)instance.removeModifier(id);
        if(value!=0)instance.addTransientModifier(new AttributeModifier(id,value,percent?AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL:AttributeModifier.Operation.ADD_VALUE));
    }
    public static void refresh(ServerPlayer p){
        var d=passive(p);VoodooCatalog.Gift g=d==null?null:d.gift();
        modifier(p,Attributes.MOVEMENT_SPEED,"speed",g==VoodooCatalog.Gift.SPEED?.05:0,true);
        modifier(p,Attributes.ARMOR,"armor",g==VoodooCatalog.Gift.ARMOR?1:0,false);
        modifier(p,Attributes.LUCK,"luck",g==VoodooCatalog.Gift.LUCK?.5:0,false);
        modifier(p,Attributes.BLOCK_BREAK_SPEED,"mining",g==VoodooCatalog.Gift.MINING?.05:0,true);
        modifier(p,Attributes.KNOCKBACK_RESISTANCE,"knockback",g==VoodooCatalog.Gift.KNOCKBACK?.1:0,false);
        modifier(p,Attributes.ATTACK_DAMAGE,"damage",g==VoodooCatalog.Gift.DAMAGE?.03:0,true);
        modifier(p,Attributes.FALL_DAMAGE_MULTIPLIER,"fall",g==VoodooCatalog.Gift.FALL?-.25:0,true);
        modifier(p,Attributes.OXYGEN_BONUS,"oxygen",g==VoodooCatalog.Gift.WATER?1:0,false);
        modifier(p,Attributes.WATER_MOVEMENT_EFFICIENCY,"swim",g==VoodooCatalog.Gift.WATER?.1:0,false);
        if(g==VoodooCatalog.Gift.LEVITATION&&p.hasEffect(MobEffects.LEVITATION)&&p.getPersistentData().getLong("arcanatarot_next_voodoo_levitation")<=p.level().getGameTime()){
            p.removeEffect(MobEffects.LEVITATION);p.getPersistentData().putLong("arcanatarot_next_voodoo_levitation",p.level().getGameTime()+1200);
        }
        if(g==VoodooCatalog.Gift.VEIL){
            for(Mob mob:p.level().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(24),m->m.getTarget()==p&&species(m,d)&&!provoked(m,p))){mob.setTarget(null);mob.getNavigation().stop();}
        }else if(g==VoodooCatalog.Gift.REPEL){
            for(Creeper c:p.level().getEntitiesOfClass(Creeper.class,p.getBoundingBox().inflate(8),c->!c.isIgnited()&&c.distanceToSqr(p)<64)){
                c.setTarget(null);c.setSwellDir(-1);Vec3 away=DefaultRandomPos.getPosAway(c,12,5,p.position());if(away!=null)c.getNavigation().moveTo(away.x,away.y,away.z,1.2);
            }
        }
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e){if(e.getEntity() instanceof ServerPlayer p){normalize(p);if(p.tickCount%10==0)refresh(p);}}
    private static void tell(ServerPlayer p,String key,Object...args){p.displayClientMessage(Component.translatable("message.arcanatarot."+key,args),true);}
    public static boolean cast(ServerPlayer p){
        if(!p.isAlive()||p.isSpectator())return false;
        normalize(p);ItemStack stack=equipped(p);
        if(!(stack.getItem() instanceof VoodooDollItem item)||!item.attacking){tell(p,"voodoo_no_attack");return false;}
        long now=p.serverLevel().getGameTime(),next=p.getPersistentData().getLong(NEXT);
        if(next>now){tell(p,"voodoo_wait",(next-now+19)/20);return false;}
        Vec3 eye=p.getEyePosition(),end=eye.add(p.getViewVector(1).scale(12));
        var block=p.level().clip(new ClipContext(eye,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(block.getType()!=HitResult.Type.MISS)end=block.getLocation();
        var hit=ProjectileUtil.getEntityHitResult(p,eye,end,p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),e->(e instanceof LivingEntity||e instanceof net.minecraft.world.entity.boss.EnderDragonPart)&&e.isPickable()&&!e.isSpectator(),eye.distanceToSqr(end));
        Mob target=hit==null?null:hit.getEntity() instanceof net.minecraft.world.entity.boss.EnderDragonPart part?part.parentMob:hit.getEntity() instanceof Mob m?m:null;
        if(target==null||target.getType()!=item.doll.type()||!p.hasLineOfSight(target)){tell(p,"voodoo_aim",item.doll.mobName());return false;}
        return strike(p,target);
    }
    /** Shared by aiming, item use and the server tests; no client-provided target or damage is trusted. */
    public static boolean strike(ServerPlayer p,Mob target){
        ItemStack stack=equipped(p);if(!(stack.getItem() instanceof VoodooDollItem item)||!item.attacking||target.getType()!=item.doll.type()||!target.isAlive()||p.distanceToSqr(target)>144||!p.hasLineOfSight(target))return false;
        long now=p.serverLevel().getGameTime();if(p.getPersistentData().getLong(NEXT)>now)return false;
        if(target instanceof TamableAnimal pet&&pet.isTame()){tell(p,"voodoo_pet");return false;}
        if(target instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse&&horse.isTamed()){tell(p,"voodoo_pet");return false;}
        int fuel=0;for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack s=p.getInventory().getItem(i);if(s.is(Items.AMETHYST_SHARD))fuel+=s.getCount();}
        if(!p.getAbilities().instabuild&&fuel<2){tell(p,"voodoo_fuel");return false;}
        String mob=item.doll.mob();boolean boss=Set.of("ender_dragon","wither","warden","elder_guardian").contains(mob)||target.getMaxHealth()>80;
        float damage=boss?10:target.getHealth()+target.getAbsorptionAmount()+8;
        float before=target.getHealth()+target.getAbsorptionAmount();
        boolean applied=target instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon?dragon.hurt(dragon.head,p.damageSources().indirectMagic(p,p),damage):target.hurt(p.damageSources().indirectMagic(p,p),damage);
        if(!applied||target.isAlive()&&target.getHealth()+target.getAbsorptionAmount()>=before)return false;
        if(!p.getAbilities().instabuild){int left=2;for(int i=0;i<p.getInventory().getContainerSize()&&left>0;i++){ItemStack s=p.getInventory().getItem(i);if(s.is(Items.AMETHYST_SHARD)){int n=Math.min(left,s.getCount());s.shrink(n);left-=n;}}}
        p.getPersistentData().putLong(NEXT,now+COOLDOWN);
        p.serverLevel().sendParticles(ParticleTypes.SOUL,target.getX(),target.getY()+target.getBbHeight()*.5,target.getZ(),18,.35,.5,.35,.02);
        p.level().playSound(null,target.blockPosition(),SoundEvents.EVOKER_CAST_SPELL,SoundSource.PLAYERS,.8f,.8f);
        p.inventoryMenu.broadcastChanges();tell(p,boss?"voodoo_boss":"voodoo_hit",item.doll.mobName());return true;
    }
    private VoodooPowers(){}
}
