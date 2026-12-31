# Building the APK

## Toolchain

- JDK 17
- Android SDK `build-tools;34.0.0` and `platforms;android-34`

```bash
./fetch-deps.sh
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_SDK_ROOT=$HOME/android-sdk
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

Offline checks:

```bash
python3 tools/test_duml.py
python3 tools/test_modell.py
```

The legacy `app/build.sh` pipeline still exists. Prefer Gradle.

## Install for a props-off bench test

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Use an **RC-N2**. Remove the propellers first. See the README bench steps.
