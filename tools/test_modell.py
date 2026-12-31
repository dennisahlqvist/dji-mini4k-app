#!/usr/bin/env python3
"""Offline checks for Air 3 identity helpers. No aircraft required."""
import pathlib, subprocess, tempfile, os

ROOT = pathlib.Path(__file__).resolve().parents[1]
SRC = ROOT / "app/java/de/mini4k/bruecke/Modell.java"

HARNESS = r"""
public class ModellProbe {
    static void check(boolean ok, String was) {
        if (!ok) { System.err.println("FAIL " + was); System.exit(1); }
        System.out.println("ok " + was);
    }
    public static void main(String[] args) {
        byte[] osd = new byte[53];
        osd[47] = 2; osd[48] = 90;
        check(de.mini4k.bruecke.Modell.osdTyp(osd) == 90, "osd air3");
        osd[48] = 63;
        check(de.mini4k.bruecke.Modell.osdTyp(osd) == 63, "osd mini2");
        check(Boolean.TRUE.equals(de.mini4k.bruecke.Modell.istAir3(90, null)), "typ 90");
        check(Boolean.FALSE.equals(de.mini4k.bruecke.Modell.istAir3(63, null)), "typ 63");
        check(Boolean.TRUE.equals(de.mini4k.bruecke.Modell.istAir3(-1, "WA233 UAV")), "hw wa233");
        check(Boolean.TRUE.equals(de.mini4k.bruecke.Modell.istMini2(63, null)), "mini2 still named");
        check(de.mini4k.bruecke.Modell.FLUG_GESPERRT, "flight locked");
        check(de.mini4k.bruecke.Modell.flugSperre() != null, "lock text");
        check(de.mini4k.bruecke.Modell.rcN2Accessory("DJI", "com.dji.logiclink"), "rc-n2 accessory");
        check(!de.mini4k.bruecke.Modell.rcN2Accessory("Google", "com.dji.logiclink"), "reject other maker");
        byte[] v = new byte[26];
        v[0] = 0; v[1] = 0;
        byte[] hw = "WA233 UAV Ver.A".getBytes();
        System.arraycopy(hw, 0, v, 2, hw.length);
        v[2+16+4] = 0; v[2+16+5] = 0; v[2+16+6] = 0; v[2+16+7] = 1;
        check("WA233 UAV Ver.A".equals(de.mini4k.bruecke.Modell.hwAusVersion(v)), "hw parse");
        check("01.00.00.00".equals(de.mini4k.bruecke.Modell.fwAusVersion(v)), "fw parse");
        System.out.println("ALL OK");
    }
}
"""

def main():
    javac = os.environ.get("JAVAC", "javac")
    java = os.environ.get("JAVA", "java")
    with tempfile.TemporaryDirectory() as tmp:
        pkg = pathlib.Path(tmp) / "de/mini4k/bruecke"
        pkg.mkdir(parents=True)
        (pkg / "Modell.java").write_text(SRC.read_text())
        (pathlib.Path(tmp) / "ModellProbe.java").write_text(HARNESS)
        subprocess.check_call([javac, "-source", "8", "-target", "8", "-d", tmp, str(pkg / "Modell.java"), str(pathlib.Path(tmp) / "ModellProbe.java")])
        subprocess.check_call([java, "-cp", tmp, "ModellProbe"])

if __name__ == "__main__":
    main()
