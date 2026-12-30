#!/usr/bin/env python3
"""Offline checks for Mini 2 identity helpers. No aircraft required."""
import pathlib, subprocess, tempfile, textwrap, os, sys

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
        osd[47] = 2; osd[48] = 63;
        check(de.mini4k.bruecke.Modell.osdTyp(osd) == 63, "osd mini2");
        osd[48] = 107;
        check(de.mini4k.bruecke.Modell.osdTyp(osd) == 107, "osd mini4k");
        check(Boolean.TRUE.equals(de.mini4k.bruecke.Modell.istMini2(63, null)), "typ 63");
        check(Boolean.FALSE.equals(de.mini4k.bruecke.Modell.istMini2(107, null)), "typ 107");
        check(Boolean.TRUE.equals(de.mini4k.bruecke.Modell.istMini2(-1, "WM161 UAV")), "hw wm161");
        byte[] v = new byte[26];
        v[0] = 0; v[1] = 0;
        byte[] hw = "WM161 UAV Ver.A".getBytes();
        System.arraycopy(hw, 0, v, 2, hw.length);
        v[2+16+4] = 0; v[2+16+5] = 2; v[2+16+6] = 7; v[2+16+7] = 1;
        check("WM161 UAV Ver.A".equals(de.mini4k.bruecke.Modell.hwAusVersion(v)), "hw parse");
        check("01.07.02.00".equals(de.mini4k.bruecke.Modell.fwAusVersion(v)), "fw parse");
        check(!de.mini4k.bruecke.Modell.fwUnterRcN1("01.07.02.00"), "fw current");
        check(de.mini4k.bruecke.Modell.fwUnterRcN1("01.00.00.00"), "fw old");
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
        subprocess.check_call([javac, "-d", tmp, str(pkg / "Modell.java"), str(pathlib.Path(tmp) / "ModellProbe.java")])
        subprocess.check_call([java, "-cp", tmp, "ModellProbe"])

if __name__ == "__main__":
    main()
