#!/usr/bin/env bash
# Fetch the ONNX Runtime Android runtime (MIT) the app builds against.
# This downloads Microsoft's official release from Maven Central and places
# the Java classes + arm64-v8a native libraries under app/lib/ (git-ignored).
#
# The NanoDet-Plus model is already in app/assets/ (see THIRD_PARTY.md).
set -e
VER=1.22.0
HERE="$(cd "$(dirname "$0")" && pwd)"
LIB="$HERE/app/lib"
mkdir -p "$LIB/arm64-v8a"

AAR="onnxruntime-android-$VER.aar"
URL="https://repo1.maven.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/$VER/$AAR"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

echo "Downloading ONNX Runtime $VER (MIT) from Maven Central ..."
curl -fL "$URL" -o "$TMP/$AAR"

echo "Extracting ..."
( cd "$TMP" && unzip -o -q "$AAR" )

cp "$TMP/jni/arm64-v8a/libonnxruntime.so"       "$LIB/arm64-v8a/"
cp "$TMP/jni/arm64-v8a/libonnxruntime4j_jni.so" "$LIB/arm64-v8a/"
cp "$TMP/classes.jar"                           "$LIB/ort-klassen.jar"

echo "Done:"
echo "  $LIB/ort-klassen.jar"
echo "  $LIB/arm64-v8a/libonnxruntime.so"
echo "  $LIB/arm64-v8a/libonnxruntime4j_jni.so"
echo
echo "Now build with: ./gradlew assembleDebug   (see BUILD.md)."
