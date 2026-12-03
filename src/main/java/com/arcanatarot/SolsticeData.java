package com.arcanatarot;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
/** Tick durations, not wall-clock time: 70 Minecraft hours = 70,000 ticks. */
public final class SolsticeData extends SavedData {
    public static final String KEY="arcanatarot_solstice";
    public static final int NONE=0,BLOOD=1,DAY=2,BLOOD_TICKS=6000,DAY_TICKS=70000;
    private int phase,remaining;private long noon;
    public static SolsticeData get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(new Factory<>(SolsticeData::new,SolsticeData::load),KEY);}
    public int phase(){return phase;}public int remaining(){return remaining;}public boolean active(){return phase!=NONE;}
    public static SolsticeData load(CompoundTag t,HolderLookup.Provider p){SolsticeData d=new SolsticeData();d.phase=Math.clamp(t.getInt("Phase"),0,2);d.remaining=Math.clamp(t.getInt("Remaining"),0,d.phase==BLOOD?BLOOD_TICKS:DAY_TICKS);d.noon=Math.max(0,t.getLong("Noon"));if(d.remaining==0)d.phase=NONE;return d;}
    @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider p){t.putInt("Version",1);t.putInt("Phase",phase);t.putInt("Remaining",remaining);t.putLong("Noon",noon);return t;}
    public boolean start(ServerLevel l){if(active()||!l.dimension().equals(Level.OVERWORLD))return false;phase=BLOOD;remaining=BLOOD_TICKS;setDirty();return true;}
    public void stop(){phase=NONE;remaining=0;setDirty();}
    /** Return true only on a phase boundary, so broadcasts stay separate from simulation. */
    public boolean advance(ServerLevel l){
        if(!active())return false;
        if(phase==DAY){
            // Ten seconds of sunset at the end keep the sky continuous when the normal cycle resumes.
            long dusk=remaining<=200?(long)((200-remaining)*6000.0/200):0;
            l.setDayTime(noon+dusk);
            if(l.isRaining()||l.isThundering())l.setWeatherParameters(remaining+1,0,false,false);
        }
        remaining--;setDirty();
        if(remaining>0)return false;
        if(phase==BLOOD){
            phase=DAY;remaining=DAY_TICKS;long current=l.getDayTime();noon=Math.floorDiv(current,24000)*24000+6000;if(noon<current)noon+=24000;
            l.setDayTime(noon);l.setWeatherParameters(DAY_TICKS+1,0,false,false);
        }else{l.setDayTime(noon+6000);phase=NONE;remaining=0;}
        return true;
    }
}
