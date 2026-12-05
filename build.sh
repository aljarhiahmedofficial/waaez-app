#!/bin/bash
set -e
export JAVA_HOME=~/jdk; export PATH=$JAVA_HOME/bin:$PATH
SDK=~/sdk; BT=$SDK/build-tools/34.0.0; JAR=$SDK/platforms/android-34/android.jar
cd ~/waed; rm -rf build gen; mkdir -p build/compiled gen build/classes
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk --manifest AndroidManifest.xml -I $JAR build/res.zip -A assets --java gen --min-sdk-version 21 --target-sdk-version 34 --version-code 12 --version-name 12.0 -0 wav -0 m4a
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -bootclasspath $JAR:$BT/core-lambda-stubs.jar -d build/classes $(find src gen -name '*.java')
$BT/d8 --min-api 21 --lib $JAR --output build $(find build/classes -name '*.class')
cd build && cp base.apk unsigned.apk && zip -q -j unsigned.apk classes.dex
$BT/zipalign -f -p 4 unsigned.apk aligned.apk
$BT/apksigner sign --ks ~/adhan/keys/adhan-release.jks --ks-key-alias adhan --ks-pass file:$HOME/adhan/keys/keystore-password.txt --out waed-phase12.apk aligned.apk
$BT/apksigner verify --verbose waed-phase12.apk | head -8
ls -la waed-phase12.apk
