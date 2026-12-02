#!/bin/sh
# Rebuild ManiMoney.apk. Needs: openjdk-21-jdk-headless aapt apksigner zipalign dalvik-exchange
# and android.jar (API 34): https://raw.githubusercontent.com/Sable/android-platforms/master/android-34/android.jar
set -e
JAR=${1:-/tmp/android-34.jar}
rm -rf build && mkdir -p build/classes
aapt package -f -M AndroidManifest.xml -S res -A assets -I "$JAR" --min-sdk-version 24 --target-sdk-version 34 --version-code 1 --version-name 1.0 -F build/unsigned.apk
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$JAR" -d build/classes $(find src -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output=build/classes.dex build/classes
(cd build && aapt add unsigned.apk classes.dex && zipalign -f 4 unsigned.apk aligned.apk)
apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out build/ManiMoney.apk build/aligned.apk
