package de.mini4k.bruecke;

/** DJI Mini 2 (WM161) ueber RC-N1. Kennungen und Datenblattwerte aus oeffentlichen Quellen
 *  (DJI-Datenblatt, dji-log-parser DroneType, dji-firmware-tools). Was nur am Geraet zu
 *  pruefen ist, steht als Hinweis und wird nicht stillschweigend als gemessen behandelt. */
public final class Modell {
    static final String NAME = "DJI Mini 2";
    static final String KURZ = "Mini 2";
    static final String PRODUKT = "WM161";
    static final String CONTROLLER = "RC-N1";
    static final String APP = "Mini2 Bridge";
    static final String APP_DE = "Mini2 Brücke";

    /** OSD 03/43, Byte 48, wenn version_c (Byte 47) >= 2. Mini 2 = 63, Mini 4K = 107. */
    static final int OSD_TYP = 63;
    static final int OSD_TYP_MINI4K = 107;
    static final int OSD_TYP_OFF = 48, OSD_VER_OFF = 47;

    /** Datenblatt DJI Mini 2: Sport 16 m/s, Normal 10, Cine 6. */
    static final float SPORT_MS = 16f, NORMAL_MS = 10f, CINE_MS = 6f;
    static final float SPORT_STEIG = 5f, SPORT_SINK = 3.5f;
    static final double GIMBAL_UNTEN = -90, GIMBAL_OBEN = 20;
    static final int ISO_MIN = 100, ISO_MAX = 3200;
    static final int LIVE_B = 1280, LIVE_H = 720, LIVE_FPS = 30;
    static final int FOV_DIAG = 83;
    /** RC-N1-Unterstuetzung ab Fluggeraet-Firmware v01.01.0000 (DJI Mini 2 Release Notes). */
    static final int FW_RC_N1_MAJOR = 1, FW_RC_N1_MINOR = 1;

    public static String typName(int t) {
        switch (t) {
            case OSD_TYP: return NAME;
            case OSD_TYP_MINI4K: return "DJI Mini 4K";
            case 53: return "DJI Mavic Mini";
            case 70: return "DJI Mini SE";
            case 88: return "DJI Mini 2 SE";
            case -1: return "noch unbekannt";
            default: return "Typ " + t;
        }
    }

    /** true = Mini 2, false = anderes gemeldetes Modell, null = noch keine Kennung. */
    public static Boolean istMini2(int osdTyp, String hw) {
        if (osdTyp == OSD_TYP) return Boolean.TRUE;
        if (hw != null && hw.toUpperCase(java.util.Locale.ROOT).contains(PRODUKT)) return Boolean.TRUE;
        if (osdTyp > 0) return Boolean.FALSE;
        if (hw != null && hw.length() > 0) return Boolean.FALSE;
        return null;
    }

    public static int osdTyp(byte[] d) {
        if (d == null || d.length <= OSD_TYP_OFF) return -1;
        if (d.length > OSD_VER_OFF && (d[OSD_VER_OFF] & 0xff) < 2) return -1;
        return d[OSD_TYP_OFF] & 0xff;
    }

    /** Antwort auf 00/01 Version Inquiry. Liefert Hardware-String oder null. */
    public static String hwAusVersion(byte[] d) {
        if (d == null || d.length < 18) return null;
        int start = (d[0] == 0) ? 2 : 0;                 // oft Statusbyte, dann zwei Fuellbytes
        if (d.length < start + 16) start = 0;
        String s = ascii(d, start, 16);
        if (s.length() >= 4) return s;
        s = ascii(d, 0, Math.min(32, d.length));
        return s.length() >= 4 ? s : null;
    }

    /** App-Firmware als "aa.bb.cc.dd", oder null. Layout laut dji-firmware-tools: nach 16 Byte Hardware folgen Loader (4) und App (4), little-endian. */
    public static String fwAusVersion(byte[] d) {
        if (d == null) return null;
        int start = (d[0] == 0 && d.length >= 26) ? 2 : 0;
        if (d.length < start + 16 + 8) return null;
        int o = start + 16 + 4;
        return String.format(java.util.Locale.ROOT, "%02d.%02d.%02d.%02d",
            d[o + 3] & 0xff, d[o + 2] & 0xff, d[o + 1] & 0xff, d[o] & 0xff);
    }

    public static boolean fwUnterRcN1(String fw) {
        if (fw == null) return false;
        String[] t = fw.split("\\.");
        if (t.length < 2) return false;
        try {
            int maj = Integer.parseInt(t[0]), min = Integer.parseInt(t[1]);
            return maj < FW_RC_N1_MAJOR || (maj == FW_RC_N1_MAJOR && min < FW_RC_N1_MINOR);
        } catch (NumberFormatException e) { return false; }
    }

    public static String hinweis(int osdTyp, String hw, String fw) {
        Boolean m = istMini2(osdTyp, hw);
        if (m == null) return "Fluggerät noch nicht erkannt. Diese App ist für die " + NAME + " (" + PRODUKT + ") mit " + CONTROLLER + ".";
        if (!m) return "Anderes Fluggerät erkannt: " + (osdTyp > 0 ? typName(osdTyp) : hw) + ". Diese App ist für die " + NAME + " gebaut; Steuerung nur nach eigener Prüfung.";
        if (fwUnterRcN1(fw)) return NAME + " erkannt, Firmware " + fw + " ist älter als v01.01.0000 (RC-N1). In DJI Fly aktualisieren.";
        return NAME + " erkannt" + (fw != null ? ", Firmware " + fw : "") + ".";
    }

    private static String ascii(byte[] d, int off, int n) {
        StringBuilder b = new StringBuilder();
        int end = Math.min(d.length, off + n);
        for (int i = off; i < end; i++) {
            int c = d[i] & 0xff;
            if (c == 0) break;
            if (c >= 32 && c < 127) b.append((char) c);
            else if (b.length() > 0) break;
        }
        return b.toString().trim();
    }
}
