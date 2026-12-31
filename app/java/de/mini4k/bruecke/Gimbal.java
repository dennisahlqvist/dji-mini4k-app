package de.mini4k.bruecke;

/** Kamera auf eine Neigung fahren. Befehl 04/0c, belegt am 29.12.2026 aus einem Mitschnitt von DJI Fly (Finger halten und ziehen):
 *  drei i16 (Gieren, Rollen, Neigen), dann 80 00, alle 40 ms, ohne Quittung. 200 = 20 Grad/s, negativ = nach unten. Groesser als 200 kam nie vor.
 *  Rueckmeldung ist 04/05. Ohne frische Rueckmeldung, beim Drehen am Raedchen oder nach 12 s endet die Fahrt mit Tempo 0. */
final class Gimbal {
    static final int MAX=200, TAKT=40; static final double UNTEN=Modell.GIMBAL_UNTEN, OBEN=Modell.GIMBAL_OBEN, TEMPO=20;
    interface Draht { void tempo(int v); double ist(); /** Alter der Rueckmeldung in ms */ long alter(); boolean verbunden(); boolean raedchen(); void melde(String t); }
    static byte[] paket(int v){ v=Math.max(-MAX,Math.min(MAX,v)); return new byte[]{0,0,0,0,(byte)v,(byte)(v>>8),(byte)0x80,0}; }
    static double grenz(double z){ return Math.max(UNTEN,Math.min(OBEN,z)); }

    /** Der Regler ohne Uhr und Draht, ein Schritt je TAKT: So rechnet der Simulator mit genau demselben. */
    static final class Regler {
        /** Am Geraet gemessen: 0,16 bis 0,22 s vom Befehl bis zur Bewegung. */ private static final int TOT=220; private static final double K=18, GENAU=0.3;
        final double ziel; private double start=Double.NaN, v=0; private int n=0, da=0; private final int[] gesendet=new int[32]; /** Gesetzt, sobald die Fahrt zu Ende ist. */ String ende=null; boolean gut=false;
        Regler(double z){ ziel=grenz(z); }
        /** ist = letzte Meldung in Grad, alter = ihr Alter in ms. Liefert das Tempo fuer den Befehl. */
        int schritt(double ist,long alter){ if(n==0) start=ist; double f=ziel-ist; da=Math.abs(f)<=GENAU?da+1:0;
            if(da>=10){ gut=true; ende="Kamera steht auf "+Math.round(ist)+"°"; return 0; }
            if(n*TAKT>12000){ ende="Kamera: Ziel nicht erreicht, steht auf "+Math.round(ist)+"°"; return 0; }
            if(n*TAKT>2500&&Math.abs(ist-start)<1&&Math.abs(f)>2){ ende="Kamera bewegt sich nicht"; return 0; }
            double p=f; for(int k=1;k<=Math.min(n,Math.min(31,Math.round((alter+TOT)/(float)TAKT)));k++) p-=gesendet[(n-k)&31]/10.0*TAKT/1000;      // was seit der Meldung und in der Totzeit schon befohlen ist, kommt noch
            double w=Math.abs(p)<=GENAU/2?0:Math.max(-MAX,Math.min(MAX,K*p)); if(w!=0&&Math.abs(w)<8) w=Math.signum(w)*8;
            v=Math.abs(w)>Math.abs(v)&&v*w>=0?v+Math.max(-25,Math.min(25,w-v)):w; int s=(int)Math.round(v); gesendet[n++&31]=s; return s; } }

    /** Dauernd nachfuehren (Verfolgung): Das Ziel wandert, die Kamera bleibt darauf. Ein Schritt je TAKT, auch der Simulator rechnet mit genau dieser Klasse. */
    static final class Folger {
        /** Im Flug gemessen (29.12.2026): 40 bis 60 ms vom Befehl bis zur Meldung, am Boden aus DJI Fly bis 220. */ private static final int TOT=100, RAMPE=16, HART=50; private static final double K=2.2, RUHE=0.35, FEIN=4, STEIG=6;
        private final int[] gesendet=new int[32]; private int n=0, fenster=0; private double v=0, befohlen=0, lo=0, hi=0; /** Trotz deutlicher Befehle bewegt sich nichts. */ volatile boolean klemmt=false;
        /** ist, alter = letzte Meldung (Grad, ms). ziel = dorthin soll die Kamera jetzt schauen (negativ = nach unten, NaN = stehen), rate = so schnell wandert das Ziel (Grad/s). Liefert das Tempo fuer den Befehl. */
        int schritt(double ist,long alter,double ziel,double rate){
            if(Double.isNaN(ziel)||klemmt||alter>500){ v=0; fenster=0; gesendet[n++&31]=0; return 0; }
            double p=ist; for(int k=1;k<=Math.min(n,Math.min(31,Math.round((alter+TOT)/(float)TAKT)));k++) p+=gesendet[(n-k)&31]/10.0*TAKT/1000;      // was noch unterwegs ist
            double f=grenz(ziel)-p, w=10*(K*Math.signum(f)*Math.max(0,Math.abs(f)-RUHE)+rate); if(p<=UNTEN+0.5&&w<0||p>=OBEN-0.5&&w>0) w=0;
            w=Math.max(-MAX,Math.min(MAX,w)); if(Math.abs(w)<5) w=0; double ra=Math.min(HART,RAMPE+STEIG*Math.max(0,Math.abs(f)-FEIN)); v+=Math.max(-ra,Math.min(ra,w-v));       // nahe am Ziel weich, weit daneben zuegig: Kehrt das Ziel um, waere die Kamera sonst eine Sekunde lang auf dem falschen Weg
            int s=(int)Math.round(v); if(Math.abs(s)<3) s=0; gesendet[n++&31]=s;
            if(fenster==0){ lo=hi=ist; befohlen=0; } lo=Math.min(lo,ist); hi=Math.max(hi,ist); befohlen+=s/10.0*TAKT/1000; if(++fenster*TAKT>=1200){ if(Math.abs(befohlen)>8&&hi-lo<1) klemmt=true; fenster=0; }       // nach einem Richtungswechsel kann sie am Ende zufaellig wieder dort stehen, darum zaehlt jede Bewegung
            return s; } }

    private final Draht d; private volatile int lauf=0; volatile boolean faehrt=false; private volatile double ziel=Double.NaN;
    Gimbal(Draht d){ this.d=d; }
    void halt(){ lauf++; ziel=Double.NaN; }
    /** Startet eine Fahrt; eine laufende wird abgeloest. leise = ohne Meldung. */
    void fahre(double z){ fahre(z,false); }
    void fahre(double z,boolean leise){ final int nr=++lauf; ziel=grenz(z); Thread t=new Thread(()->fahrt(z,nr,leise),"gimbal"); t.setDaemon(true); t.start(); }
    /** Fuer den Flieger, darf jeden Takt gerufen werden: faehrt nur los, wenn nicht schon eine Fahrt dorthin laeuft und niemand am Raedchen dreht. */
    void halte(double z){ if(ziel==grenz(z)||d.raedchen()) return; fahre(z,true); }

    private volatile double fZiel=Double.NaN, fRate=0; private volatile long fMs=0; private volatile boolean folgt=false; /** Die Kamera reagiert nicht: Bis zur naechsten Verfolgung rechnet der Verfolger wieder mit fester Neigung. */ volatile boolean klemmt=false;
    /** So lange (ms) laesst die Automatik die Kamera nach dem Drehen am Raedchen in Ruhe. */ static final int RADPAUSE=2000;
    private static long uhr(){ return System.nanoTime()/1000000; }
    /** Verfolgung, alle 50 ms: Dorthin soll die Kamera jetzt schauen, so schnell wandert das. Bleibt der Aufruf 300 ms aus oder ist z = NaN, steht sie. */
    void folge(double z,double rate){ fZiel=z; fRate=rate; fMs=uhr(); if(folgt||klemmt||Double.isNaN(z)) return; folgt=true; final int nr=++lauf; ziel=Double.NaN; Thread t=new Thread(()->nachfuehren(nr),"gimbal-folgt"); t.setDaemon(true); t.start(); }
    private synchronized void nachfuehren(int nr){
        Folger r=new Folger(); faehrt=true; long rad=-1000000; int nullen=3;
        try{ while(nr==lauf&&d.verbunden()&&uhr()-fMs<2000){ long t=uhr(); if(d.raedchen()) rad=t; boolean darf=t-fMs<=300&&t-rad>RADPAUSE; int v=r.schritt(d.ist(),d.alter(),darf?fZiel:Double.NaN,fRate);
            if(v!=0) nullen=0; else nullen++; if(nullen<=3&&!d.raedchen()) d.tempo(v);       // steht sie, wird nichts gesendet: Das Raedchen bleibt frei
            if(r.klemmt){ klemmt=true; d.melde("Kamera folgt nicht: Sie bewegt sich nicht"); break; } Thread.sleep(TAKT); }
        }catch(InterruptedException e){}
        finally{ if(d.verbunden()&&!d.raedchen()) for(int i=0;i<3;i++) d.tempo(0); faehrt=false; folgt=false; } }

    void fahrt(double z,int nr){ fahrt(z,nr,false); }
    private synchronized void fahrt(double z,int nr,boolean leise){
        if(nr!=lauf) return; faehrt=true; String ende=null; final Regler r=new Regler(z);
        try{ while(ende==null){
            if(nr!=lauf) ende=""; else if(!d.verbunden()) ende="Kamera: Verbindung weg"; else if(d.alter()>500) ende="Kamera: keine Rückmeldung, angehalten"; else if(d.raedchen()) ende="Kamera: Rädchen übernimmt";
            else { int v=r.schritt(d.ist(),d.alter()); ende=r.ende; if(ende==null){ d.tempo(v); Thread.sleep(TAKT); } } }
        }catch(InterruptedException e){ ende=""; }
        finally{ if(d.verbunden()) for(int i=0;i<3;i++) d.tempo(0); faehrt=false; if(nr==lauf) ziel=Double.NaN; }
        if(!leise&&!ende.isEmpty()) d.melde(ende); }
}
