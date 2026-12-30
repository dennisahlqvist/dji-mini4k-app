# Building the APK

The Mini 2 build uses **Gradle**. The original aapt2 pipeline in
[`app/build.sh`](app/build.sh) is still present and builds the same sources.

## 1. Toolchain

- **JDK 17**
- **Android SDK** with:
  - `build-tools;34.0.0`
  - `platforms;android-34` (Gradle)
  - `platforms;android-33` is enough for the legacy `app/build.sh` script

```bash
sdkmanager "build-tools;34.0.0" "platforms;android-34" "platforms;android-33"
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_SDK_ROOT=$HOME/android-sdk   # or your SDK path
```

Point Gradle at the SDK with `ANDROID_SDK_ROOT` / `ANDROID_HOME`, or a
`local.properties` file containing `sdk.dir=...` (git-ignored).

## 2. Runtime dependency (ONNX Runtime)

```bash
./fetch-deps.sh
```

This places `app/lib/ort-klassen.jar` and `app/lib/arm64-v8a/*.so`. These are
**not** committed. The NanoDet-Plus model `app/assets/nanodet_416x256.onnx` **is**
included.

## 3. Gradle build (preferred)

From the repository root:

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

The debug APK is signed with the local Android debug keystore. Rebuild and sign
with your own key if you want to trust a binary.

Offline checks that do not need a phone or a drone:

```bash
python3 tools/test_duml.py
python3 tools/test_modell.py
```

## 4. Legacy pipeline (no Gradle)

```bash
export MINI4K_TC=$HOME/mini4k-toolchain   # jdk/ + android-sdk/, or set JAVA_HOME and ANDROID_SDK
cd app
./build.sh
```

Output: `app/mini4k-bruecke.apk` (legacy filename kept so the old script stays
unchanged). Prefer the Gradle APK for the Mini 2 build.

## 5. Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Plug the **RC-N1** into the Android device (the phone-holder USB-C port). Android
should offer "Mini2 Brücke". Allow it, and optionally tick "always open". Close
DJI Fly first — only one app can hold the accessory.

- `minSdk` 24, `targetSdk` 34.
- arm64-only (bundled ONNX Runtime libraries are `arm64-v8a`).
- Root is optional and only used to auto-stop DJI Fly on launch.

## 6. Planner and tools

- `planner/index.html` is a standalone offline map planner.
- `tools/` holds the passive Python DUML scripts. They only read; they do not
  send to the drone.
