package com.arcanatarot;
/** No client-only Minecraft classes here: safe for payload registration on a dedicated server. */
public final class SolsticeClientState {
    public static int phase,remaining;
    public static void accept(int p,int ticks){phase=Math.clamp(p,0,2);remaining=Math.clamp(ticks,0,phase==1?SolsticeData.BLOOD_TICKS:SolsticeData.DAY_TICKS);}
    public static void clear(){phase=remaining=0;}
}
