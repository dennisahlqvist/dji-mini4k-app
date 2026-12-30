# Mini2 Bridge — scripted control for the DJI Mini 2 (no SDK)

A self-built Android app that talks to a **DJI Mini 2** through the **DJI RC-N1**
controller over USB, without DJI's Mobile SDK and without the DJI Fly app. It adds a
live map, waypoint-style photo missions (orthophoto / oblique), on-device subject
detection and tracking, quick-shots, a camera tilt readout, and manual virtual-stick
flight — all driven by the phone/tablet and sent down the controller's cable.

This tree is a **Mini 2 adaptation** of
[swigggis/dji-mini4k-app](https://github.com/swigggis/dji-mini4k-app) (Mini4K Bridge).
The original author is **swigggis**. Protocol work, the AOA/DUML stack, the flight
controller, tracking and the planner come from that project. This fork keeps the
GPL-3.0 license and that attribution.

![The original app's live overlay composited onto a real aerial](docs/img/aerial_tracking.jpg)

<sub>*Illustration from the Mini 4K original — overlay composited onto a real aerial.
Houses are blurred and image metadata is stripped. These pictures are **not** Mini 2
flight captures.*</sub>

The Mini 2 **is** in DJI's Mobile SDK v4, unlike the later Mini 4K. This project still
skips the SDK and speaks DJI's **DUML** protocol over the controller's USB/AOA link,
because that is the stack the original app already implemented.

> This is a hobby interoperability project. It is **not affiliated with, endorsed by,
> or connected to DJI**. "DJI", "Mini 2", "Mini 4K", "RC-N1" and "RC-N1C" are
> trademarks of their respective owner, used here only to say what the code talks to.

---

## ⚠️ Safety and legal — read this first

This software flies a real aircraft. You are the pilot in command and you carry all
responsibility.

- **No obstacle sensing.** The Mini 2 has downward vision for hovering only. There is
  no forward, backward or side sensing, so the app cannot see what it is about to hit.
  Keep the aircraft in sight and keep clear airspace around it.
- **You can always take over.** The physical sticks are never locked out. The moment
  you touch them, control snaps back to the controller. There is also a STOP and a
  LAND action. Keep a finger near the sticks during any automatic flight.
- **It does not remove DJI's limits.** Height, distance and no-fly-zone enforcement
  stay exactly as DJI set them in the aircraft. The app reads the drone's own limit
  and refuses to plan above it; it never patches geofencing, altitude or zone
  restrictions. Mountain mode raises only the app's own soft cap, is off by default,
  and does not touch the firmware limit.
- **Flying is regulated.** In the EU the Open category ceiling is 120 m AGL, plus
  registration, no-fly zones and keep-your-distance rules; other countries differ.
  Checking that you may fly where and how you intend is **your** job, not the app's.
- **Don't fly over people** and don't track uninvolved bystanders.
- **Nothing in this Mini 2 rewrite has been flown.** The Mini 4K original had a short
  set of real flights. Those results do **not** transfer automatically. First
  connection, first take-off and every automatic mode on a Mini 2 are untested.
  Start on the ground, props off, then low and slow over an open field.
- **If the cable is pulled or the app crashes mid-flight**, the aircraft's behaviour
  is not characterised on either model.

Using this likely violates DJI's Terms of Service. Reverse engineering for
interoperability is generally permitted in the EU; your jurisdiction may differ. Use
it on your own aircraft, at your own risk.

---

## What changed for the Mini 2

The Mini 4K (2024) is widely described as a Mini 2-class airframe with a 4K camera,
OcuSync 2.0 / DJI O2, and the RC-N1C. Public specs for the Mini 2 and Mini 4K match
on sensor, lens, 4K/2.7K/1080p modes, ISO 100–3200, RAW, gimbal tilt, live-view
720p, 31 min flight time and the same speed envelope. The work in this fork is
therefore mostly **identity, controller, limits and honest labelling**, not a new
radio stack.

| Topic | Mini 4K original | This Mini 2 build | Evidence |
| --- | --- | --- | --- |
| Aircraft | Mini 4K, OSD drone type **107** | Mini 2, OSD drone type **63**, product **WM161** | dji-log-parser `DroneType`; original FINDINGS for 107 |
| Controller | RC-N1C | RC-N1 (the Mini 2 kit controller) | DJI Mini 2 manual |
| USB accessory | `com.dji.logiclink`, `com.dji.link`, `WM160` | same, plus **`WM161`** | RC-N1 AOA reports; WM160 is the Mavic Mini code, kept because some filters still list it |
| Handshake | `03/80` ground-station open, then `03/8e` sticks | same opcodes kept | Confirmed on Mini 4K only. **Untested on Mini 2** |
| Camera menu | 4K / 2.7K / 1080p, ISO 100–3200, RAW | same tables | DJI Mini 2 spec sheet. DUML set commands **untested on Mini 2** |
| Gimbal | tilt −90° … +20° | same | DJI Mini 2 spec. `04/0c` **untested on Mini 2** |
| Sport speed | app allowed 17 m/s | capped at **16 m/s** | DJI Mini 2 spec (Sport 16, Normal 10, Cine 6) |
| Native waypoints `03/82…8b` | silent on Mini 4K; app flies sticks | still flies sticks | Mini 2 is SDK-capable, so native missions *might* exist. **Not assumed, not used** |
| Release gate | 30 m / 50 m until DJI Fly release; app control ~20 m | same logic kept | 30/50 m is in the Mini 2 manual. The 20 m app-control radius was measured on the Mini 4K only |
| Firmware | not gated | shown from `00/01`; warn if older than **v01.01.0000** | DJI Mini 2 release notes: RC-N1 support from that version |
| Wrong aircraft | not checked | Info sheet shows model; app control refused if a **non-Mini-2** type is reported | OSD byte 48 when `version_c` ≥ 2. Offset follows the public OSD layout; **not captured on a Mini 2 here** |

If the OSD type byte is missing, the app does **not** lock out a Mini 2. It waits
for a type or a `WM161` hardware string from Version Inquiry. That choice is
deliberate: a wrong offset would otherwise brick the intended aircraft.

---

## Status — what is verified vs untested

**Verified without a Mini 2 in this rewrite**

- Public identity: Mini 2 = WM161, OSD type 63; Mini 4K = 107; RC-N1 is the Mini 2
  controller.
- Public capabilities used by the UI: 4K 24/25/30, 2.7K and 1080p up to 60, ISO
  100–3200, JPEG/DNG, gimbal −90°…+20°, live view 720p/30, FOV 83°, Sport 16 m/s.
- The Gradle APK builds. Offline DUML codec tests and Mini 2 identity helper tests
  pass.

**Flown on a Mini 4K by the original author (not re-flown here)**

- Manual virtual sticks, five short follow runs, and the start of a photo mission.
- Stick latency, 1280×720 live view, detection timings on a Galaxy Tab A7.

**Untested on Mini 2 hardware (treat as unknown until you capture it)**

- USB open of an RC-N1, live video, OSD, battery, gimbal attitude.
- Ground-station authority (`03/80`), virtual sticks (`03/8e`), arm/takeoff/land.
- Camera set commands, photo/video, RAW write time.
- Release-gate distances, native waypoint opcodes, Version Inquiry payload layout.
- Every automatic mode: follow, orbit, mapping, return path.

The included [`docs/FIRST-FLIGHT.md`](docs/FIRST-FLIGHT.md) is the checklist for
taking features into the air **one step at a time**, after a props-off bench check.

---

## How it works (short version)

The controller exposes a USB accessory link; the app registers DJI accessory filter
strings, so Android can offer **this** app when the RC-N1 is plugged in. Live H.264
video and DUML telemetry/commands share the one cable.

1. **Hand-over of control authority.** The app sends `03/80 OPEN_GROUND_STATION`
   (payload `01`). On the Mini 4K the flight controller acknowledged and OSD
   reported `ctrlDev = APP`. `CLOSE_GROUND_STATION` (`02`) hands control back.
   **This path is untested on the Mini 2.** If the Mini 2 ignores it, the physical
   RC stays in charge and the app must not be used for flight.
2. **Virtual sticks.** While the app holds authority it streams `03/8e` stick
   values (roll / pitch / yaw / throttle as float32).
3. **Physical sticks win.** The app reads RC stick state and releases authority
   the instant the pilot moves them.
4. **No native missions in this app.** Waypoint uploads are not used. The app
   flies to every point itself with stick inputs.

Protocol notes: [`docs/PROTOCOL.md`](docs/PROTOCOL.md). Mini 4K findings, kept as
the historical record: [`docs/FINDINGS.md`](docs/FINDINGS.md). Mini 2 differences:
[`docs/MINI2.md`](docs/MINI2.md).

## The release gate

The Mini 2 manual states that without DJI Fly connected / logged in, flight is
limited to about **30 m height and 50 m range**. The original Mini 4K work also
found that app stick control dropped out around **20 m** from home until the
aircraft was released in DJI Fly. This app still **detects** a missing release,
stays inside the limit, and sends you to DJI Fly. It does not defeat the gate.
Whether the Mini 2 uses the same `03/44` reason codes is **untested**.

---

## Features

- Live camera view with overlay; live map; mission route on the map; gimbal tilt
  strip. Overlays individually toggleable.
- Manual virtual-stick flight (Cine / Default / Sport). Sport is capped at the
  Mini 2 Sport figure of 16 m/s.
- On-device detection + tracking, short-video moves, search patterns, profiles.
- Photo missions planned on a map: orthophoto and oblique.
- Pro camera menu (ISO / shutter / exposure / colour). Tables match the Mini 2
  spec sheet; the DUML set commands are **not confirmed on a Mini 2**.
- Camera tilt by command (`04/0c`, 0° / 45° / 90°).
- Measure recorder; STOP and LAND; wind watchdog.
- Info sheet: reported model, firmware, hardware string.

### Mountain mode (off by default)

Raises **only the app's own** soft ceiling for the manual + return-path case. It
does **not** change the aircraft firmware limit. Tracking and missions stay
disabled in mountain mode.

---

## Screenshots

The screenshots below are from the **original Mini 4K app** on a tablet. The Mini 2
rewrite has not been photographed on hardware. Map data © basemap.de / BKG,
© OpenStreetMap.

<table>
<tr>
<td width="50%"><img src="docs/img/planner_grid.png" alt="Area mapping-grid mission"><br><sub><em>Area → orthophoto grid.</em></sub></td>
<td width="50%"><img src="docs/img/planner_circle.png" alt="Orbit mission"><br><sub><em>Point → orbit.</em></sub></td>
</tr>
</table>

<table>
<tr>
<td width="33%"><img src="docs/img/menu_flight.png" alt="Flight settings menu"></td>
<td width="33%"><img src="docs/img/menu_camera.png" alt="Camera menu"></td>
<td width="33%"><img src="docs/img/menu_radio.png" alt="Radio and link settings menu"></td>
</tr>
</table>

![Live HUD overlay on an aerial](docs/img/aerial_hud.jpg)

---

## Build and run

See **[`BUILD.md`](BUILD.md)**. Short path:

1. `./fetch-deps.sh` — official ONNX Runtime 1.22.0 Android runtime.
2. JDK 17, Android SDK platform 34, build-tools 34.0.0.
3. `./gradlew assembleDebug` — output `app/build/outputs/apk/debug/app-debug.apk`.
4. Optional legacy pipeline: `cd app && ./build.sh` (same sources, no Gradle).
5. Install on an Android device, plug in the **RC-N1** (top USB-C / phone port),
   close DJI Fly, and allow this app.

Root is **not** required to fly. Root is only used to auto-stop DJI Fly on launch.

---

## Repository layout

```
app/        Android app source (package de.mini4k.bruecke — kept from the original)
planner/    standalone Leaflet mission planner
tools/      passive DUML analysis tools + opcode name table
docs/       PROTOCOL, FINDINGS, MINI2, WIRING, FIRST-FLIGHT
BUILD.md    Gradle and legacy toolchain
fetch-deps.sh  downloads ONNX Runtime (MIT)
```

User-facing app text is mixed German/English as in the original. Protocol notes in
`docs/` are English. Inline comments remain in German (the original author's
language).

## License and credits

Project code: **GPL-3.0** (see [`LICENSE`](LICENSE)).

- Original Mini4K Bridge: **swigggis**, [swigggis/dji-mini4k-app](https://github.com/swigggis/dji-mini4k-app).
- This Mini 2 adaptation lives in the fork `dennisahlqvist/dji-mini4k-app`.
- Third-party components: [`THIRD_PARTY.md`](THIRD_PARTY.md) — ONNX Runtime (MIT),
  NanoDet-Plus (Apache-2.0), Leaflet (BSD-2), and `dji-firmware-tools` opcode names.
