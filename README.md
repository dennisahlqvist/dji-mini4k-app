# Air3 Bridge — bench link for the DJI Air 3 (no SDK)

This branch adapts the Mini4K Bridge Android app so the owner can **bench-test**
a **DJI Air 3** through an **RC-N2**. It does **not** fly the aircraft.

The original app is [swigggis/dji-mini4k-app](https://github.com/swigggis/dji-mini4k-app)
by **swigggis**. This fork keeps GPL-3.0 and that attribution. The Mini 2 rewrite
is a separate pull request and is left unchanged.

> Not affiliated with DJI. "DJI", "Air 3", "RC-N2" and "DJI RC 2" are trademarks
> of their owner.

---

## Safety — props off

This software can talk to a real aircraft. On this branch it must not take
control.

- **Remove the propellers** before any USB test.
- Use the **RC-N2**. Plug the phone into the **top** USB-C port in the phone
  cradle. The bottom port is charging only. The RC-N2 forwards DUML and video
  to the Air 3 over O4.
- **DJI RC 2** is optional and **not included**. It does not present the same
  phone accessory path, and it is untested.
- Close DJI Fly first. Only one app can hold the accessory.
- Do not arm, do not take off, and do not rely on the app STOP path. The
  physical controller remains the only flight control.
- The Air 3 has omnidirectional obstacle sensing in Normal/Cine. **Sport turns
  that sensing off.** This app does not read the vision system.
- EU Open-category rules, 120 m, registration and no-fly zones are the pilot's
  job. The Air 3 is C1, not a sub-250 g Mini.
- If the cable is pulled, behaviour is unknown. Keep the aircraft powered down
  after the bench check.

Using this likely violates DJI's Terms of Service. Use it on your own aircraft,
at your own risk.

---

## Feasibility

SDK-free DUML over USB is **not ruled out**. RC-N2 still shows up as an AOA
accessory (`DJI` / `com.dji.logiclink`), and community tools still wrap DUML in
the same `55 CC` envelope. DJI has also said Mobile SDK v5 will not support the
Air 3, so an SDK app is not the fallback.

What is **not** shown by any capture in this rewrite:

- that Air 3 firmware still accepts `03/80` ground-station authority
- that `03/8e` virtual sticks work
- that OSD `03/43` still uses the Mini-era layout
- that live view starts without extra host commands
- that camera and gimbal DUML codes match the Mini 4K

Because those flight paths are unverified, **this PR disables app flight**.
The defensible scope is detection, connection, and whatever read-only telemetry
or video the bench actually produces.

A fully encrypted USB link was **not** confirmed. If a bench log shows
encrypted DUML payloads, decoding will fail until that encoding is captured.
That is a possible blocker, not a proven one.

---

## What changed

| Topic | Mini 4K / Mini 2 stack | This Air 3 branch |
| --- | --- | --- |
| Aircraft | Mini 4K type 107, Mini 2 type 63 / WM161 | Air 3 type **90**, **WA233**, label **EB3WBC** |
| Controller | RC-N1 / RC-N1C | **RC-N2** primary. DJI RC 2 not included, untested |
| USB filter | logiclink, link, WM161, WM160 | same RC-N AOA strings, plus **WA233** |
| Connection | open first accessory | prefer DJI `com.dji.logiclink`, log model and description |
| Live view | 720p, often H.264 | spec 1080p/60; decoder hint 1920×1080; H.265 possible |
| Camera | one 1/2.3" camera, 4K/30, ISO 3200 | two 1/1.3" 48 MP cameras, 4K/100, ISO to 6400. Sets locked |
| Gimbal | −90° … +20° | spec −90° … +60°. Command locked |
| Speed | Mini Sport 16 m/s | spec Sport 21 m/s (EU 19). Not commanded |
| Sensing | none | omnidirectional. Not read by the app |
| Flight | Mini 2 PR left Mini 4K opcodes in place, untested | **locked** |

Details: [`docs/AIR3.md`](docs/AIR3.md).

This branch is stacked on the Mini 2 branch because that work added Gradle,
OSD type parsing and Version Inquiry. After PR #1 merges, this PR can be
retargeted to `main`.

---

## Verified vs untested

**Checked without an Air 3**

- Public identity: WA233, EB3WBC, OSD type 90, RC-N2 as the phone controller.
- Public specs used only as labels: dual cameras, 4K/100, ISO, gimbal, speeds,
  O4 1080p, omnidirectional sensing.
- RC-N2 AOA identity `com.dji.logiclink` from a public diagnostic report.
- Gradle debug APK builds. Offline identity tests pass.

**Untested — needs the owner's Air 3, props off**

- RC-N2 opens, DUML CRCs pass, OSD type 90, battery, GPS, gimbal attitude
- Live view starts and decodes
- Version Inquiry payload
- Whether payloads are encrypted
- `03/80`, `03/8e`, arm/land, camera sets, dual-camera switch
- Obstacle-sensing telemetry
- DJI RC 2 (not implemented; would not come for free)

---

## Bench steps (props off)

1. Remove all four propellers. Aircraft and RC-N2 charged, DJI Fly force-stopped.
2. Install the debug APK. Plug the phone into the **top** RC-N2 port.
3. Open Air3 Bridge. Confirm the accessory opens. Do **not** arm.
4. Power the aircraft. Info should show Air 3 / type 90 / WA233 if telemetry
   and Version Inquiry work. If the type stays unknown, save the flight log.
5. Watch whether a live picture appears. A black view is a result, not a reason
   to send guessed start commands.
6. Leave the lock switch secured. If the app offers Start, V-Stick or Mission,
   it must refuse.
7. Unplug, close the app, and only then refit propellers if you fly with DJI Fly.

---

## Build

See [`BUILD.md`](BUILD.md).

```bash
./fetch-deps.sh
./gradlew assembleDebug
python3 tools/test_modell.py
python3 tools/test_duml.py
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## License

GPL-3.0. Original Mini4K Bridge by **swigggis**. Third-party credits:
[`THIRD_PARTY.md`](THIRD_PARTY.md).
