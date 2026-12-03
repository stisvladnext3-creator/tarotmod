package com.arcanatarot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
public final class RitualNetwork {
    public record Sync(int phase,int remaining) implements CustomPacketPayload {
        public static final Type<Sync> TYPE=new Type<>(ArcanaTarot.id("solstice_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.composite(ByteBufCodecs.VAR_INT,Sync::phase,ByteBufCodecs.VAR_INT,Sync::remaining,Sync::new);
        @Override public Type<Sync> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){event.registrar("1.3").playToClient(Sync.TYPE,Sync.CODEC,(d,c)->SolsticeClientState.accept(d.phase(),d.remaining()));}
    public static void send(ServerPlayer p){
        if(!NetworkRegistry.hasChannel(p.connection,Sync.TYPE.id()))return;
        SolsticeData d=SolsticeData.get(p.server.overworld());boolean over=p.level().dimension().equals(Level.OVERWORLD);
        PacketDistributor.sendToPlayer(p,new Sync(over?d.phase():0,over?d.remaining():0));
    }
    public static void sync(MinecraftServer server){for(ServerPlayer p:server.getPlayerList().getPlayers())send(p);}
}
