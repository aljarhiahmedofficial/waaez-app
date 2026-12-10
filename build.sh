#!/bin/bash
# Builds واعظ from whatever folder this script sits in, so a fresh clone builds the same way.
# Override from the environment: VC (versionCode), VN (versionName), OUT (apk file name), KS (keystore).
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
VC="${VC:-20}"
VN="${VN:-1.5}"
OUT="${OUT:-waed-phase$VC.apk}"
KS="${KS:-$HOME/adhan/keys/adhan-release.jks}"
KSPASS="${KSPASS:-$HOME/adhan/keys/keystore-password.txt}"
export JAVA_HOME=~/jdk; export PATH=$JAVA_HOME/bin:$PATH
SDK=~/sdk; BT=$SDK/build-tools/34.0.0; JAR=$SDK/platforms/android-35/android.jar
cd "$ROOT"
rm -rf build gen
mkdir -p build/compiled gen build/classes
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk --manifest AndroidManifest.xml -I $JAR build/res.zip -A assets \
  --java gen --min-sdk-version 21 --target-sdk-version 35 \
  --version-code "$VC" --version-name "$VN" -0 wav -0 m4a
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -bootclasspath $JAR:$BT/core-lambda-stubs.jar \
  -d build/classes $(find src gen -name '*.java')
$BT/d8 --min-api 21 --lib $JAR --output build $(find build/classes -name '*.class')
cd build && cp base.apk unsigned.apk && zip -q -j unsigned.apk classes.dex
$BT/zipalign -f -p 4 unsigned.apk aligned.apk
$BT/apksigner sign --ks "$KS" --ks-key-alias adhan --ks-pass file:"$KSPASS" --out "$OUT" aligned.apk
$BT/apksigner verify --verbose "$OUT" | head -8
ls -la "$OUT"
