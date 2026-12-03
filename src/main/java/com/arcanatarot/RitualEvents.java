package com.arcanatarot;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
public final class RitualEvents {
    @SubscribeEvent public static void drops(LivingDropsEvent e){
        if(!(e.getEntity() instanceof Pig||e.getEntity() instanceof Cow||e.getEntity() instanceof Sheep)||e.getEntity().isBaby()||!(e.getEntity().level() instanceof ServerLevel l)||!l.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)||!(e.getSource().getDirectEntity() instanceof ServerPlayer p)||!p.getMainHandItem().is(RitualContent.KNIFE.get()))return;
        Item drop;
        if(e.getEntity() instanceof Pig){e.getDrops().removeIf(d->d.getItem().is(Items.PORKCHOP)||d.getItem().is(Items.COOKED_PORKCHOP));drop=RitualContent.CARCASS.get();}
        else if(e.getEntity() instanceof Cow){e.getDrops().removeIf(d->d.getItem().is(Items.BEEF)||d.getItem().is(Items.COOKED_BEEF));drop=RitualContent.COW_CARCASS.get();}
        else {e.getDrops().removeIf(d->d.getItem().is(Items.MUTTON)||d.getItem().is(Items.COOKED_MUTTON));drop=RitualContent.SHEEP_CARCASS.get();}
        e.getDrops().add(new ItemEntity(l,e.getEntity().getX(),e.getEntity().getY(),e.getEntity().getZ(),new ItemStack(drop)));
    }
    @SubscribeEvent public static void tick(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel l)||!l.dimension().equals(Level.OVERWORLD))return;
        SolsticeData d=SolsticeData.get(l);boolean boundary=d.advance(l);
        if(boundary){l.getServer().getPlayerList().broadcastSystemMessage(Component.translatable(d.phase()==SolsticeData.DAY?"message.arcanatarot.long_day":"message.arcanatarot.solstice_end"),false);}
        if(boundary||l.getGameTime()%20==0)RitualNetwork.sync(l.getServer());
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)RitualNetwork.send(p);}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)RitualNetwork.send(p);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){if(e.getEntity() instanceof ServerPlayer p)RitualNetwork.send(p);}
    @SubscribeEvent public static void commands(RegisterCommandsEvent e){
        e.getDispatcher().register(Commands.literal("arcanatarot").requires(s->s.hasPermission(2)).then(Commands.literal("solstice")
            .then(Commands.literal("status").executes(c->{SolsticeData d=SolsticeData.get(c.getSource().getServer().overworld());c.getSource().sendSuccess(()->Component.translatable("command.arcanatarot.solstice_status",Component.translatable("solstice.arcanatarot.phase_"+d.phase()),d.remaining()),false);return 1;}))
            .then(Commands.literal("stop").executes(c->{var server=c.getSource().getServer();SolsticeData.get(server.overworld()).stop();RitualNetwork.sync(server);c.getSource().sendSuccess(()->Component.translatable("message.arcanatarot.solstice_end"),true);return 1;}))));
    }
}
