package de.mini4k.bruecke;

/** DJI Air 3 (WA233) ueber RC-N2. Kennungen und Datenblattwerte aus oeffentlichen Quellen
 *  (DJI-Datenblatt und Handbuch, dji-log-parser DroneType, dji-firmware-tools, Goggles-3-Kompatibilitaetsliste).
 *  App-Steuerung bleibt aus, bis Bank und Mitschnitt sie bestaetigen. Mini-2-Kennungen bleiben zum Vergleich. */
public final class Modell {
    static final String NAME = "DJI Air 3";
    static final String KURZ = "Air 3";
    static final String PRODUKT = "WA233";
    static final String LABEL = "EB3WBC";
    static final String CONTROLLER = "RC-N2";
    static final String APP = "Air3 Bridge";
    static final String APP_DE = "Air3 Brücke";

    /** App-Flug (Start, V-Stick, Mission, Folgen, Kamerabefehle, Gimbalbefehl) ist fuer die Air 3 gesperrt. */
    public static final boolean FLUG_GESPERRT = true;

    /** OSD 03/43, Byte 48, wenn version_c (Byte 47) >= 2. Air 3 = 90. Mini 2 = 63, Mini 4K = 107. */
    static final int OSD_TYP = 90;
    static final int OSD_TYP_MINI2 = 63;
    static final int OSD_TYP_MINI4K = 107;
    static final int OSD_TYP_OFF = 48, OSD_VER_OFF = 47;

    /** Datenblatt: Sport 21 m/s (EU 19), Normal 12, Cine langsamer und einstellbar. Nur Anzeige, solange Flug gesperrt ist. */
    static final float SPORT_MS = 21f, SPORT_EU_MS = 19f, NORMAL_MS = 12f, CINE_MS = 5f;
    static final float SPORT_STEIG = 10f, SPORT_SINK = 10f;
    static final double GIMBAL_UNTEN = -90, GIMBAL_OBEN = 60;
    static final int ISO_MIN = 100, ISO_MAX = 6400;
    static final int LIVE_B = 1920, LIVE_H = 1080, LIVE_FPS = 60;
    static final int FOV_WEIT = 82, FOV_TELE = 35;

    public static String typName(int t) {
        switch (t) {
            case OSD_TYP: return NAME;
            case OSD_TYP_MINI2: return "DJI Mini 2";
            case OSD_TYP_MINI4K: return "DJI Mini 4K";
            case 105: return "DJI Air 3S";
            case 53: return "DJI Mavic Mini";
            case 88: return "DJI Mini 2 SE";
            case -1: return "noch unbekannt";
            default: return "Typ " + t;
        }
    }

    public static Boolean istAir3(int osdTyp, String hw) {
        if (osdTyp == OSD_TYP) return Boolean.TRUE;
        if (hw != null) {
            String h = hw.toUpperCase(java.util.Locale.ROOT);
            if (h.contains(PRODUKT) || h.contains(LABEL)) return Boolean.TRUE;
        }
        if (osdTyp > 0) return Boolean.FALSE;
        if (hw != null && hw.length() > 0) return Boolean.FALSE;
        return null;
    }

    /** true = Mini 2. Auf diesem Zweig nur zur Unterscheidung, nicht als Flugziel. */
    public static Boolean istMini2(int osdTyp, String hw) {
        if (osdTyp == OSD_TYP_MINI2) return Boolean.TRUE;
        if (hw != null && hw.toUpperCase(java.util.Locale.ROOT).contains("WM161")) return Boolean.TRUE;
        if (osdTyp > 0) return Boolean.FALSE;
        if (hw != null && hw.length() > 0) return Boolean.FALSE;
        return null;
    }

    public static int osdTyp(byte[] d) {
        if (d == null || d.length <= OSD_TYP_OFF) return -1;
        if (d.length > OSD_VER_OFF && (d[OSD_VER_OFF] & 0xff) < 2) return -1;
        return d[OSD_TYP_OFF] & 0xff;
    }

    public static String hwAusVersion(byte[] d) {
        if (d == null || d.length < 18) return null;
        int start = (d[0] == 0) ? 2 : 0;
        if (d.length < start + 16) start = 0;
        String s = ascii(d, start, 16);
        if (s.length() >= 4) return s;
        s = ascii(d, 0, Math.min(32, d.length));
        return s.length() >= 4 ? s : null;
    }

    public static String fwAusVersion(byte[] d) {
        if (d == null) return null;
        int start = (d[0] == 0 && d.length >= 26) ? 2 : 0;
        if (d.length < start + 16 + 8) return null;
        int o = start + 16 + 4;
        return String.format(java.util.Locale.ROOT, "%02d.%02d.%02d.%02d",
            d[o + 3] & 0xff, d[o + 2] & 0xff, d[o + 1] & 0xff, d[o] & 0xff);
    }

    public static boolean fwUnterRcN1(String fw) { return false; }

    public static String hinweis(int osdTyp, String hw, String fw) {
        Boolean m = istAir3(osdTyp, hw);
        if (m == null) return "Fluggerät noch nicht erkannt. Dieser Zweig ist für die " + NAME + " (" + PRODUKT + ") mit " + CONTROLLER + ". App-Flug bleibt gesperrt.";
        if (!m) return "Anderes Fluggerät erkannt: " + (osdTyp > 0 ? typName(osdTyp) : hw) + ". Dieser Zweig ist für die " + NAME + ". App-Flug bleibt gesperrt.";
        return NAME + " erkannt" + (fw != null ? ", Firmware " + fw : "") + ". Nur Anzeige und Telemetrie; App-Flug ist gesperrt, bis ein Banktest ihn freigibt.";
    }

    public static String flugSperre() {
        return FLUG_GESPERRT ? "Air 3: App-Flug ist gesperrt. Nur Verbindung, Telemetrie und Anzeige. Propeller für den Banktest abnehmen." : null;
    }

    /** RC-N2 meldet sich als DJI-Accessory. model ist meist com.dji.logiclink; die Beschreibung oft "DJI RC-N2/3". */
    public static boolean rcN2Accessory(String manufacturer, String model) {
        if (manufacturer == null || model == null) return false;
        if (!"DJI".equalsIgnoreCase(manufacturer.trim())) return false;
        String m = model.trim();
        return m.equalsIgnoreCase("com.dji.logiclink") || m.equalsIgnoreCase("com.dji.link")
            || m.equalsIgnoreCase(PRODUKT) || m.equalsIgnoreCase("WM161") || m.equalsIgnoreCase("WM160");
    }

    public static String accessoryText(String manufacturer, String model, String description) {
        return (manufacturer == null ? "?" : manufacturer) + " / " + (model == null ? "?" : model)
            + (description == null || description.length() == 0 ? "" : " / " + description);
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
