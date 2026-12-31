package de.mini4k.bruecke;

/** Virtueller Stick 03/8e, 17 Byte: flag 0x4a + 4 x float32 LE = vor, rechts, hoch, gier (auf die Nase bezogen).
 *  Belegt im Flug 2026-12-28 14:54 bei Kurs -130 Grad: Feld 1 + = vor, Feld 2 + = rechts (gemessen ueber vN/vO).
 *  DJIs Klasse nennt die Felder roll/pitch/yaw/throttle; die Mini 2 liest sie wie CtrlData im Onboard-SDK (auf der Mini 4K so gemessen, auf der Mini 2 ungetestet). */
final class Steuerung {
    static final int FLAG = 0x4a;
    /** m/s waagerecht, m/s steigen, m/s sinken, Grad/s drehen. Air-3-Datenblatt: Sport 21, Normal 12. Auf diesem Zweig sendet die App keine Knueppel. */
    enum Modus {
        CINE("Cine",3f,1f,1f,25f), NORMAL("Default",8f,2.5f,2f,60f), SPORT("Sport",Modell.SPORT_MS,4f,3f,100f);
        final String name; final float weit, hoch, runter, gier;
        Modus(String n,float w,float h,float r,float g){ name=n; weit=w; hoch=h; runter=r; gier=g; }
    }
    /** Weiche Kennlinie: kleine Ausschlaege fein, Anschlag = volles Tempo. */
    static float kurve(float n){ n=Math.max(-1f,Math.min(1f,n)); return n*(0.35f+0.65f*n*n); }

    /** Knueppel -1..1 (oben/rechts positiv) -> {vor, rechts, hoch, gier}. */
    static float[] werte(Modus m,float rollX,float nickY,float gasY,float gierX){
        float g=kurve(gasY);
        return new float[]{ kurve(nickY)*m.weit, kurve(rollX)*m.weit, g*(g>0?m.hoch:m.runter), kurve(gierX)*m.gier };
    }
    static byte[] paket(float[] w){
        byte[] b=new byte[17]; b[0]=(byte)FLAG;
        for(int k=0;k<4;k++){ int v=Float.floatToIntBits(w[k]); for(int i=0;i<4;i++) b[1+4*k+i]=(byte)(v>>(8*i)); }
        return b;
    }
}
