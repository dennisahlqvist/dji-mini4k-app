# Air 3 adaptation notes

This branch adapts the Mini4K Bridge stack for a **DJI Air 3** bench test. It
depends on the Mini 2 model-detection work in PR #1. PR #1 itself is unchanged.

Nothing here has been captured from an Air 3. Public sources are listed so a
later capture can confirm or reject each item.

## Identity

| Item | Air 3 | Source |
| --- | --- | --- |
| Marketing name | DJI Air 3 | DJI |
| Firmware / product code | WA233 | dji-firmware-tools `PRODUCT_CODE`, public firmware indexes |
| Label model | EB3WBC | DJI manual / FCC SS3-EB3WBC2303 |
| OSD `drone_type` | 90 | dji-log-parser; Goggles 3 compatibility list (`wa233`, type 90) |
| Primary controller | **RC-N2 (RC151)** | owner hardware; DJI Air 3 FAQ |
| Optional controller | DJI RC 2 | same FAQ; **not supported here, untested** |
| Radio | O4, live view up to 1080p/60 | DJI Air 3 specs |
| SDK | not in Mobile SDK v5 | DJI MSDK issue 496 |

WM162 is the Mini 3 Pro, not the Air 3.

## USB and DUML

RC-N2 still presents an Android Open Accessory. A December 2026 community
diagnostic reported `manufacturer=DJI`, `model=com.dji.logiclink`,
`description=DJI RC-N2/3`, and DUML inside the same `55 CC` RCLink envelope
used by RC-N1. That is evidence the **USB pipe** is the same family. It is
**not** evidence that Air 3 accepts `03/80` ground-station authority or
`03/8e` virtual sticks.

The bench path is:

1. Phone cable in the **top** RC-N2 USB-C port (the phone cradle). The bottom
   port is charging only.
2. RC-N2 is USB host; the phone is the Android Open Accessory.
3. Android matches `manufacturer=DJI` and `model=com.dji.logiclink` (also
   `com.dji.link` / `WA233` if a unit advertises those).
4. The app opens the accessory and reads/writes the existing `55 CC` RCLink
   stream. DUML on port `0x4957` is forwarded by the RC-N2 over O4 to the
   Air 3. Video is expected on `0x4A57`.

DJI RC 2 does **not** come for free. It has its own screen, DJI says a phone
cannot replace that screen, and public USB notes describe RC 2 as a computer
DUML/MTP device rather than a phone AOA accessory. This PR does not add RC 2
support. Treat RC 2 as untested and out of scope.

No public capture in this rewrite shows that the Air 3 USB link is fully
encrypted. DUML can mark a payload as encrypted (`cmd_type` low bits). Newer
goggles research describes a reversible XOR with the sequence number. If a
bench log shows encrypted payloads, the current parser will not decode them.
That possibility is flagged; it is not treated as proven for Air 3.

Some newer DJI USB devices start live video only after host commands. This
app does **not** invent those commands. If the RC-N2 opens and telemetry
arrives but the picture stays black, capture DJI Fly's start sequence before
adding anything.

O4 live view is specified up to 1080p/60. Community streamers treat DJI Fly
live view on RC-N2 aircraft as H.265, with an H.264 fallback on some phones.
The existing decoder already switches between H.264 and H.265. Whether an
Air 3 sends either codec on this USB path is untested. The decoder hint is
1920×1080.

## Aircraft differences that matter

From the DJI Air 3 spec sheet and user manual:

- Dual cameras: wide 1/1.3" 48 MP, 82°, f/1.7; medium tele 1/1.3" 48 MP, 35°, f/2.8, 3x
- Photo 12 MP and 48 MP, JPEG/DNG
- Video: 4K 24/25/30/48/50/60/100 (100 fps is H.265 slow-motion), FHD up to 200 fps, vertical 2.7K/FHD
- ISO video Normal 100–6400; D-Log M / HLG 100–1600; Night 100–12800; photo 100–6400 (12 MP) or 100–3200 (48 MP)
- Gimbal controllable tilt −90° to +60°
- Sport 21 m/s (19 m/s in the EU), Normal 12 m/s, Cine slower and adjustable
- Climb/descent up to 10 m/s
- Omnidirectional binocular vision plus downward infrared. Sport disables obstacle sensing
- 30 m / 50 m limit when not connected or logged into DJI Fly
- Weight 720 g, class C1 in the EU

The Mini 4K camera DUML codes, ISO steps, and `04/0c` gimbal command are
**not** assumed to work. This branch does not send them.

## What this branch does

- Identify Air 3 from OSD type 90 and/or a `WA233` / `EB3WBC` hardware string
- Offer the app when an RC-N2 accessory appears
- Keep link ping / keepalive so a bench session can try to read telemetry
- Show model, firmware, and the flight lock in the UI
- Refuse arm, virtual stick, missions, tracking flight, camera sets, shutter,
  and gimbal commands

## What would unlock flight later

A props-off capture showing all of the following on the owner's Air 3 + RC-N2:

1. Accessory opens and DUML CRC checks pass
2. OSD type reads 90 and telemetry fields match a known layout
3. Live view decodes, or the missing start commands are recorded from DJI Fly
4. `03/80` open is acknowledged and OSD `ctrlDev` becomes APP, then close returns RC
5. Physical sticks still override

Until that capture exists, automatic flight stays disabled.
