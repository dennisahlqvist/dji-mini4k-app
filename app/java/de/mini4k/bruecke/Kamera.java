package de.mini4k.bruecke;

import java.util.*;

/** Kamera-Einstellungen ueber DUML-Satz 0x02. Aufbau: Befehlsnummern und Werte aus DJIs App-Klassen, Statusfelder (02/81, 94 Byte)
 *  aus dji-firmware-tools, an eigenen Mitschnitten geprueft. Jede Einstellung gilt erst als gesetzt, wenn der Status sie zeigt. Ohne Android, damit pruefbar. */
final class Kamera {
    interface Draht { /** Antwort der Kamera ab Quittungsbyte, null = keine. */ byte[] frage(int id,byte[] d,String was,int ms); long jetzt(); void warte(long ms); }
    static final int PROGRAMM=1, ZEIT=2, MANUELL=4, RAW=0, JPEG=1, RAW_JPEG=2;
    static final int[] ISO={100,200,400,800,1600,3200,6400}, ISO_CODE={3,4,5,6,7,8,9};   // Air-3-Datenblatt Video Normal 100-6400. DUML-Codes der Mini 4K, auf der Air 3 ungetestet. Setzen ist gesperrt.
    static final String[] ZEITEN={"1/16000","1/8000","1/6400","1/5000","1/4000","1/3200","1/2500","1/2000","1/1600","1/1250","1/1000","1/800","1/640","1/500","1/400","1/320","1/240","1/200","1/160","1/120","1/100","1/80","1/60","1/50","1/40","1/30","1/25","1/20","1/15","1/12.5","1/10","1/8","1/6.25","1/5","1/4","1/3","1/2.5","1/2","1/1.67","1/1.25","1","1.3","1.6","2","2.5","3","3.2","4"};
    static final String[] AUFL={"4K","1080p"}; private static final int[][] AUFL_CODE={{16},{10}};
    static final int[] RATE={24,25,30,48,50,60,100}; private static final int[][] RATE_CODE={{1,13},{2},{3,14},{4,15},{5},{6,16},{7}};   // 100 = Datenblatt 4K/100, DUML-Code unbestaetigt

    private final Draht d; private volatile byte[] s; volatile long statusMs=0;
    Kamera(Draht d){ this.d=d; }
    void status(byte[] b){ if(b.length>=57){ s=b.clone(); statusMs=d.jetzt(); } }
    boolean da(){ return s!=null&&d.jetzt()-statusMs<4000; }
    private int b(int i){ byte[] x=s; return x==null?-1:x[i]&0xff; } private int w(int i){ return b(i)|b(i+1)<<8; }

    // ---- Lesen ----
    int modus(){ return b(20); } int ev(){ return b(6)-16; } int format(){ return b(12); } int verhaeltnis(){ return b(10); } int flimmer(){ return b(32); } boolean aeSperre(){ return b(56)==1; }
    boolean wbAuto(){ return b(23)==0; } int kelvin(){ return b(24)*100; } int stil(int k){ return (byte)b(27+k); }
    /** Aus dem Kurzstatus 02/80 (63 B): Aufnahme laeuft, startet oder stoppt; ihre Dauer in s; Aufnahmemodus wie bei 02/e1 (5 Foto, 1 Video, 4 Reihe). */ volatile boolean filmt=false; volatile int filmSek=0, art=-1;
    void kurz(byte[] b){ filmt=(b[0]&0xc0)!=0; filmSek=b.length>30?(b[29]&0xff)|(b[30]&0xff)<<8:0; art=b.length>57?b[57]&0xff:-1; }   // 0x80 laeuft, 0x40 Uebergang
    int isoReal(){ return s==null?-1:b(43)|b(44)<<8|b(45)<<16; } String zeitReal(){ return zeit(w(40),b(42)); }
    int isoWahl(){ int c=b(5); for(int i=0;i<ISO.length;i++) if(ISO_CODE[i]==c) return i; return naheIso(isoReal()); }
    int zeitWahl(){ int v=w(2); return v==0||s==null?naheZeit(sekunden(zeitReal())):naheZeit(sekunden(zeit(v,b(4)))); }
    int aufl(){ return suche(AUFL_CODE,b(13)); } int rate(){ return suche(RATE_CODE,b(14)); }
    private static int suche(int[][] t,int c){ for(int i=0;i<t.length;i++) for(int x:t[i]) if(x==c) return i; return -1; }
    static String zeit(int v,int dez){ int g=v&0x7fff; if(v==0&&dez==0) return "–"; return ((v&0x8000)!=0?"1/":"")+g+(dez>0?"."+dez:""); }
    static double sekunden(String z){ if(z.equals("–")) return 1/100.0; return z.startsWith("1/")?1/Double.parseDouble(z.substring(2)):Double.parseDouble(z); }
    static int naheZeit(double t){ int r=0; for(int i=1;i<ZEITEN.length;i++) if(Math.abs(Math.log(sekunden(ZEITEN[i])/t))<Math.abs(Math.log(sekunden(ZEITEN[r])/t))) r=i; return r; }
    static int naheIso(int v){ int r=0; for(int i=1;i<ISO.length;i++) if(Math.abs(ISO[i]-v)<Math.abs(ISO[r]-v)) r=i; return r; }
    static String evText(int n){ if(n==0) return "0"; int a=Math.abs(n); return (n<0?"−":"+")+a/3+(a%3==0?"":a%3==1?",3":",7"); }
    static byte[] zeitPaket(String z){ boolean k=z.startsWith("1/"); String[] t=(k?z.substring(2):z).split("\\."); int g=Integer.parseInt(t[0])|(k?0x8000:0), e=t.length>1?Integer.parseInt(t[1]):0; return new byte[]{1,(byte)g,(byte)(g>>8),(byte)e}; }
    /** Kurzzeile fuer die Statusleiste. */
    String zeile(boolean video,boolean kurz){ if(!da()) return ""; String x="ISO "+isoReal()+"  "+zeitReal()+(modus()==MANUELL?"  M":"  EV "+evText(ev())); if(kurz) return x;
        return x+"  "+(video?(aufl()<0?"?":AUFL[aufl()])+(rate()<0?"":" "+RATE[rate()]):format()==RAW?"RAW":format()==RAW_JPEG?"RAW+JPEG":"JPEG"); }

    // ---- Setzen: null = uebernommen, sonst Grund ----
    private interface Pruef { boolean ok(); }
    private String setze(int id,String was,Pruef p,byte[]... versuche){
        if(!da()) return "kein Kamerastatus"; if(p.ok()) return null; String grund="keine Antwort";
        for(byte[] v:versuche){ byte[] a=d.frage(id,v,was,1000); if(a==null) a=d.frage(id,v,was,1000); if(a==null) continue;
            if(a.length>0&&a[0]!=0){ grund=String.format("Kamera lehnt ab, Code %02x",a[0]&0xff); continue; }
            long t=d.jetzt(); while(d.jetzt()-t<2500){ if(p.ok()) return null; d.warte(50); } grund="angenommen, aber nicht übernommen"; }
        return grund; }
    /** Aktuelle Felder lesen, damit Laenge und unbekannte Felder erhalten bleiben; null, wenn die Kamera anders antwortet als der Status. */
    private byte[] lies(int id,String was,int laenge,int f0){ byte[] a=d.frage(id,new byte[0],was,1000); if(a==null||a.length<1+laenge||a[0]!=0||(a[1]&0xff)!=f0) return null; return Arrays.copyOfRange(a,1,a.length); }

    String setzeModus(int m){ if(!da()) return "kein Kamerastatus"; int iso=naheIso(isoReal()), z=naheZeit(sekunden(zeitReal()));      // Bildhelligkeit beim Wechsel halten
        String f=setze(0x1e,"Belichtung",()->modus()==m,new byte[]{(byte)m,0}); if(f==null&&m==MANUELL) f=setzeIso(iso); if(f==null&&(m==MANUELL||m==ZEIT)) f=setzeZeit(z); return f; }
    String setzeIso(int i){ return setze(0x2a,"ISO",()->b(5)==ISO_CODE[i],new byte[]{(byte)ISO_CODE[i]}); }
    String setzeZeit(int i){ byte[] p=zeitPaket(ZEITEN[i]); String f=setze(0x28,"Zeit",()->b(2)==(p[1]&0xff)&&b(3)==(p[2]&0xff)&&b(4)==(p[3]&0xff),p);
        return f!=null&&f.startsWith("angenommen")&&art==1&&rate()>=0&&sekunden(ZEITEN[i])>1.02/RATE[rate()]?"im Videomodus höchstens 1/"+RATE[rate()]+" s":f; }
    String setzeEv(int n){ return setze(0x2e,"EV",()->ev()==n,new byte[]{(byte)(16+n)}); }
    String setzeSperre(boolean an){ return setze(0x68,"AE-Sperre",()->aeSperre()==an,new byte[]{(byte)(an?1:0)}); }
    String setzeFormat(int f){ return setze(0x16,"Fotoformat",()->format()==f,new byte[]{(byte)f}); }
    String setzeVerhaeltnis(int v){ return setze(0x12,"Seitenverhältnis",()->verhaeltnis()==v,new byte[]{(byte)b(9),(byte)v}); }
    String setzeFlimmer(int v){ return setze(0x46,"Anti-Flimmer",()->flimmer()==v,new byte[]{(byte)v}); }
    String setzeStil(int k,int v){ return setze(0x38+2*k,"Bildstil",()->stil(k)==v,new byte[]{(byte)v}); }
    String setzeWeiss(boolean auto,int kelvin){ if(!da()) return "kein Kamerastatus"; int h=kelvin/100, m=auto?0:6; byte[] a=lies(0x2d,"Weißabgleich?",2,b(23)); byte[] kurz={(byte)m,(byte)h}, lang={(byte)m,(byte)kelvin,(byte)(kelvin>>8),0,0};
        Pruef p=()->b(23)==m&&(auto||b(24)==h); if(a==null) return setze(0x2c,"Weißabgleich",p,kurz,lang); if(a.length>=5){ lang[3]=a[3]; lang[4]=a[4]; }
        return setze(0x2c,"Weißabgleich",p,a.length==2?kurz:Arrays.copyOf(lang,Math.min(a.length,5))); }
    String setzeVideo(int aufl,int rate){ if(!da()) return "kein Kamerastatus"; byte[] a=lies(0x19,"Videoformat?",2,b(13)); if(a!=null&&(a[1]&0xff)!=b(14)) a=null; if(a==null) a=new byte[]{0,0,(byte)b(15),(byte)b(16),(byte)b(17)};
        List<byte[]> l=new ArrayList<>(); int[] r=RATE_CODE[rate]; for(int c:AUFL_CODE[aufl]) for(int f:r){ byte[] v=a.clone(); v[0]=(byte)c; v[1]=(byte)f; l.add(v); }
        return setze(0x18,"Videoformat",()->aufl()==aufl&&rate()==rate,l.toArray(new byte[0][])); }
}
