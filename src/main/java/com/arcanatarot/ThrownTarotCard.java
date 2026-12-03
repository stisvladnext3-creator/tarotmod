package com.arcanatarot;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

/** Real flying card rendered using its own tarot item texture. */
public final class ThrownTarotCard extends ThrowableItemProjectile {
    public ThrownTarotCard(EntityType<? extends ThrownTarotCard> type,Level world){super(type,world);setNoGravity(true);}
    public ThrownTarotCard(Level world,LivingEntity owner){super(ArcanaTarot.THROWN_CARD.get(),owner,world);setNoGravity(true);}
    @Override protected Item getDefaultItem(){return ArcanaTarot.CARDS.get("ace_of_swords").get();}
    @Override public void tick(){setNoGravity(true);super.tick();if(!level().isClientSide()&&tickCount>40)discard();}
    @Override protected void onHitEntity(EntityHitResult hit){
        super.onHitEntity(hit);
        if(!level().isClientSide()&&hit.getEntity() instanceof LivingEntity living &&
            getItem().getItem() instanceof TarotCardItem card){
            TarotCardPowers.applyNegative(living,card.cardId());
        }
    }
    @Override protected void onHit(HitResult hit){
        super.onHit(hit);
        if(!level().isClientSide()){
            ((net.minecraft.server.level.ServerLevel)level()).sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,
                getX(),getY(),getZ(),8,.2,.2,.2,.03);
            discard();
        }
    }
}
