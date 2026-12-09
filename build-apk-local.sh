#!/usr/bin/env bash
# 本地一键构建 vLLM 学习助手 debug APK
# 前提：已安装 Android SDK（ANDROID_HOME 或 ~/Library/Android/sdk）+ JDK 17
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
[ -d "$SDK" ] || { echo "未找到 Android SDK（$SDK）。请安装 Android Studio 或设置 ANDROID_HOME"; exit 1; }
BT=$(ls "$SDK/build-tools" | sort -V | tail -1)
PLATFORM=$(ls "$SDK/platforms" | grep ^android- | sort -V | tail -1)
echo "SDK=$SDK build-tools=$BT platform=$PLATFORM"

rm -rf build-out && mkdir -p build-out/classes build-out/dex
AAPT2="$SDK/build-tools/$BT/aapt2"
AJAR="$SDK/platforms/$PLATFORM/android.jar"

"$AAPT2" compile --dir app/src/main/res -o build-out/res.zip
"$AAPT2" link -o build-out/base.apk -I "$AJAR" \
  --manifest app/src/main/AndroidManifest.xml -R build-out/res.zip \
  -A app/src/main/assets --min-sdk-version 21 --target-sdk-version 34 --auto-add-overlay
javac -classpath "$AJAR" -d build-out/classes \
  app/src/main/java/com/example/vllmtutor/MainActivity.java
"$SDK/build-tools/$BT/d8" --release --min-api 21 \
  --output build-out/dex $(find build-out/classes -name '*.class')
(cd build-out && zip -qj base.apk dex/classes.dex)
"$SDK/build-tools/$BT/zipalign" -f 4 build-out/base.apk build-out/aligned.apk

KS=build-out/debug.keystore
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -alias androiddebugkey \
  -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"

"$SDK/build-tools/$BT/apksigner" sign --ks "$KS" --ks-pass pass:android \
  --key-pass pass:android --out "vLLM学习助手.apk" build-out/aligned.apk
"$SDK/build-tools/$BT/apksigner" verify --print-certs "vLLM学习助手.apk" | head -3
echo "✅ 产物：$(pwd)/vLLM学习助手.apk"
