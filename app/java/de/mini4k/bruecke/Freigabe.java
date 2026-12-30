package de.mini4k.bruecke;

/** Was die Drohne selbst gerade zulaesst. Sie meldet es in 03/44 (Hoehengrenze und Grund) und 03/53 (Rand erreicht); die App liest es nur und richtet sich danach.
 *  Ohne Freigabe durch DJI Fly gelten 30 m Hoehe und 50 m Umkreis (Mini-2-Handbuch: ohne App-Login). Die 20-m-Grenze fuer App-Knueppel wurde an der Mini 4K gemessen (29.12.2026) und ist auf der Mini 2 ungetestet.
 *  Die Freigabe gilt bis zum Ausschalten der Drohne, nach jedem Akkuwechsel fehlt sie wieder. Geben kann sie nur DJI Fly. */
final class Freigabe {
    static final int FEHLT=10, RAND=0x200, LOGGEN=0x6ac0; /** So weit vom Startpunkt plant die App ohne Freigabe (m), mit Abstand zu den gemessenen 19,4 m. */ static final double KREIS=19;
    static final String WAS="Drohne nicht freigegeben: ", TUN=" Am Boden DJI Fly öffnen und freigeben.";
    private volatile int grund=-1, bits=0; private volatile double hoch=0; private volatile long homeMs=0, bitsMs=0;

    /** 03/44, einmal je Sekunde. Liefert eine Zeile fuers Flugprotokoll, wenn sich etwas geaendert hat, sonst null. */
    String home(byte[] d,long t){ if(d.length<41) return null; int g=d[36]&31; float h=Float.intBitsToFloat((d[37]&0xff)|(d[38]&0xff)<<8|(d[39]&0xff)<<16|(d[40]&0xff)<<24); if(!(h>0&&h<10000)) h=0;
        boolean neu=g!=grund||h!=hoch; grund=g; hoch=h; homeMs=t; return neu?String.format(java.util.Locale.ROOT,"GRENZE grund=%d hoch=%.1f%s",g,h,g==FEHLT?" (nicht freigegeben)":""):null; }
    /** 03/53, zehnmal je Sekunde. */
    String rand(byte[] d,long t){ if(d.length<2) return null; int b=(d[0]&0xff)|(d[1]&0xff)<<8, alt=bits; bits=b; bitsMs=t; return ((b^alt)&LOGGEN)==0?null:String.format("RAND 0x%04x%s",b,(b&RAND)!=0?" (Rand erreicht)":""); }

    /** Meldet die Drohne gerade, dass die Freigabe fehlt? */
    boolean fehlt(long t){ return grund==FEHLT&&homeMs>0&&t-homeMs<5000; }
    boolean amRand(long t){ return (bits&RAND)!=0&&bitsMs>0&&t-bitsMs<1000; }
    /** Hoehengrenze der Drohne ueber dem Startpunkt (m), unbekannt = sehr gross. */
    double hoechst(long t){ return hoch>0&&homeMs>0&&t-homeMs<5000?hoch:1e9; }
    /** Umkreis um den Startpunkt (m), in dem die Drohne die App annimmt. */
    double weit(long t){ return fehlt(t)?KREIS:1e9; }

    /** Warum die Drohne die App hier nicht annehmen wird, oder null. weit = Entfernung zum Startpunkt, negativ = unbekannt. */
    String warum(long t,double weit){ boolean r=amRand(t); if(fehlt(t)&&(r||weit>KREIS)) return WAS+"Ab 20 m vom Startpunkt nimmt sie die App nicht an."+TUN; return r?"Grenze der Drohne erreicht (Flugzone oder eingestellte Entfernung): Hier nimmt sie die App nicht an.":null; }
    /** Dasselbe, nachdem sie die App schon abgewiesen hat. Die Meldung vom Rand kommt manchmal erst einen Augenblick nach dem Moduswechsel, darum zaehlt hier auch die Entfernung. */
    String abweisung(long t,double weit){ return fehlt(t)&&(amRand(t)||weit>KREIS-2)?"Controller steuert: Ab 20 m vom Startpunkt nimmt die Drohne die App nicht an, sie ist nicht freigegeben.":amRand(t)?"Controller steuert: Grenze der Drohne erreicht (Flugzone oder eingestellte Entfernung).":null; }

    /** Liegt alles, was ab Punkt ab noch zu fliegen ist, in dem, was die Drohne zulaesst? null = ja, sonst der Satz fuer den Piloten. */
    String passt(long t,Flieger.Auftrag a,int ab){ boolean f=fehlt(t); double fern=0, oben=0, grenze=hoechst(t);
        if(f&&a.heim==null) return WAS+"Der Startpunkt ist noch nicht gesetzt.";
        if(a.kreis!=null){ oben=a.kreis[2]; if(a.heim!=null) fern=meter(a.heim,a.kreis)+a.kreis[3]; }
        for(int i=Math.max(0,ab);i<a.wp.length;i++){ oben=Math.max(oben,a.wp[i][2]); if(a.heim!=null) fern=Math.max(fern,meter(a.heim,a.wp[i])); }
        if(fern>weit(t)) return WAS+"Die Mission reicht "+Math.round(fern)+" m weit, die App darf jetzt nur 20 m um den Startpunkt."+TUN;
        if(Math.min(oben,Flieger.HOCH_MAX)>grenze-1) return (f?WAS:"")+"Die Mission geht "+Math.round(oben)+" m hoch, die Drohne steigt nur bis "+Math.round(grenze)+" m."+(f?TUN:" Tiefer planen oder die Grenze in DJI Fly ändern.");
        return null; }
    private static double meter(double[] a,double[] b){ double[] m=Flieger.meter(a[0],a[1],b[0],b[1]); return Math.hypot(m[0],m[1]); }
}
