package com.arcanatarot;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class VoodooNetwork {
    public record Action(int action) implements CustomPacketPayload {
        public static final Type<Action> TYPE=new Type<>(ArcanaTarot.id("voodoo_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=StreamCodec.composite(ByteBufCodecs.VAR_INT,Action::action,Action::new);
        @Override public Type<Action> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1.2").playToServer(Action.TYPE,Action.CODEC,(data,ctx)->{
            if(ctx.player() instanceof ServerPlayer p&&p.isAlive()&&!p.isSpectator()){
                if(data.action()==0)open(p);else if(data.action()==1)VoodooPowers.cast(p);
            }
        });
    }
    public static void open(ServerPlayer p){
        if(p.isSpectator()||!p.isAlive())return;
        VoodooPowers.normalize(p);
        p.openMenu(new SimpleMenuProvider((id,inv,who)->new VoodooMenu(id,inv,new VoodooMenu.Belt(p)),Component.translatable("gui.arcanatarot.voodoo")));
    }
}
