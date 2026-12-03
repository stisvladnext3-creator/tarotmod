package com.arcanatarot;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import java.util.*;

/** Per-player, per-dimension history: tables do not have to be moved to reveal new targets. */
public final class DivinationHistory {
    private static final String ROOT="arcanatarot_targets_v2";
    private static final int MAX_ORES=96,MAX_STRUCTURES=64;
    public static String key(Level level,int mode){return level.dimension().location()+"/"+(mode==4?"structures":"ore_"+mode);}
    public static List<Long> previous(ServerPlayer player,Level level,int mode){
        CompoundTag history=player.getPersistentData().getCompound(ROOT);
        long[] array=history.getLongArray(key(level,mode));
        List<Long> result=new ArrayList<>(array.length);
        for(long p:array)result.add(p);
        return result;
    }
    public static void record(ServerPlayer player,Level level,int mode,BlockPos pos){
        CompoundTag root=player.getPersistentData().getCompound(ROOT);
        String key=key(level,mode);
        List<Long> positions=new ArrayList<>(previous(player,level,mode));
        positions.remove(Long.valueOf(pos.asLong()));positions.add(pos.asLong());
        int max=mode==4?MAX_STRUCTURES:MAX_ORES;
        if(positions.size()>max)positions=positions.subList(positions.size()-max,positions.size());
        long[] result=new long[positions.size()];
        for(int i=0;i<positions.size();i++)result[i]=positions.get(i);
        root.putLongArray(key,result);player.getPersistentData().put(ROOT,root);
    }
    /** Prefer previously unseen locations, then the least recently offered. */
    public static <T> T choose(List<T> options,List<Long> history,java.util.function.Function<T,BlockPos> position,Random random){
        if(options.isEmpty())return null;
        Map<Long,Integer> index=new HashMap<>();for(int i=0;i<history.size();i++)index.put(history.get(i),i);
        List<T> fresh=new ArrayList<>();for(T option:options)if(!index.containsKey(position.apply(option).asLong()))fresh.add(option);
        if(!fresh.isEmpty())return fresh.get(random.nextInt(fresh.size()));
        T oldest=null;int oldestIndex=Integer.MAX_VALUE;
        for(T option:options){int rank=index.getOrDefault(position.apply(option).asLong(),-1);if(rank<oldestIndex){oldestIndex=rank;oldest=option;}}
        return oldest;
    }
    private DivinationHistory(){}
}
