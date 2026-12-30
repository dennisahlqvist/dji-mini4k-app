# Mini 2 adaptation notes

This file records what was checked for the Mini 2 rewrite and what still needs a
real aircraft. It does not replace [`PROTOCOL.md`](PROTOCOL.md), which describes
the DUML stack as captured on a Mini 4K + RC-N1C.

## Identity

| Item | Mini 2 | Mini 4K | Source |
| --- | --- | --- | --- |
| Marketing name | DJI Mini 2 | DJI Mini 4K | DJI |
| Firmware / product code | WM161 | WA1617 (aircraft firmware family) | public firmware indexes; original app used WM160 only as a USB accessory string |
| Label models | MT2WD, MT2PD | MT2PD | public model-number lists |
| OSD `drone_type` | 63 | 107 | dji-log-parser; original FINDINGS for 107 |
| Flight-log product type | 76 | not used by this app | dji-log-parser `ProductType` |
| Kit controller | RC-N1 | RC-N1C (RC-N1 also listed by DJI for Mini 4K) | DJI manuals / FAQ |
| Radio | OcuSync 2.0 | DJI O2 (OcuSync 2.0 class) | DJI specs |

The original accessory filter listed `WM160`. That is the **Mavic Mini** product
code, not the Mini 2. Community reports show some DJI USB filters still advertise
it, so it is kept. This build adds `WM161`.

OSD type is read from `03/43` byte 48 when byte 47 (`version_c`) is ≥ 2. That
layout matches the public OSD record used by dji-log-parser and matches the
original app's use of bytes 50 (motor stop) and 52 (controlling device). It has
**not** been confirmed on a Mini 2 capture in this rewrite.

## What looks the same on the spec sheets

From the DJI Mini 2 and Mini 4K specification pages / manuals:

- 1/2.3" 12 MP, f/2.8, 83° FOV
- Photo 4000×3000 (4:3) and 4000×2250 (16:9), JPEG and DNG
- Video: 4K 24/25/30, 2.7K and 1080p up to 60, 100 Mbps, H.264
- ISO 100–3200, shutter 4–1/8000 s
- Gimbal controllable tilt −90° to 0° default, −90° to +20° extended
- Live view 720p/30
- Sport 16 m/s, Normal 10 m/s, Cine 6 m/s
- 31 min, 2250 mAh class battery, no obstacle sensors except downward vision
- 30 m / 50 m limit when not connected / logged into DJI Fly

Because those tables match, the camera menu, gimbal limits and FOV default were
**not** rewritten. They remain **untested** on Mini 2 DUML.

## What is different enough to change in code

- App name, controller prompts, planner title, Sport cap 16 m/s.
- Model detection and a refusal to take app control when a non-Mini-2 type is
  reported.
- Version Inquiry (`00/01`) to the flight controller, displayed in Info. Payload
  layout follows dji-firmware-tools; untested on Mini 2.
- Firmware older than v01.01.0000 is flagged: DJI added RC-N1 support in that
  Mini 2 release.

## What must not be assumed

- That `03/80` ground-station authority works on Mini 2 firmware.
- That `03/8e` axis mapping is identical.
- That the Mini 4K 20 m app-control radius exists on the Mini 2.
- That native waypoint commands `03/82…8b` work just because the Mini 2 is in
  Mobile SDK v4. This app still flies points with virtual sticks.
- That Mini 4K flight timings, video codec behaviour after DJI Fly, or ISO
  intermediate-step rejection (`e3`) apply unchanged.

Capture your own DUML before trusting any of those on a Mini 2.
