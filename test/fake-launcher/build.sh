#!/usr/bin/env bash
# 构造一个最小假桌面 APK，仅用于验证 LSPatch 补丁流程。
# 使用独立测试签名，绝不引用发布密钥或发布口令。
set -euo pipefail
export TZ=UTC
ROOT=$(cd "$(dirname "$0")" && pwd)
SDK=${ANDROID_HOME:-/home/user/Android/Sdk}
BT=${BUILD_TOOLS:-$SDK/build-tools/34.0.0}
JDK=${JAVA_HOME:-/home/user/jdk-17.0.13+11}
ANDROID_JAR=${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}
OUT=$ROOT/dist
KS=${FAKE_KS:-$ROOT/build/test.jks}
KS_PASS=${FAKE_KS_PASS:-fake123456}
KEY_ALIAS=${FAKE_KEY_ALIAS:-fake}

rm -rf "$ROOT/build"; rm -f "$OUT/fake-launcher.apk"
mkdir -p "$ROOT/build/classes" "$ROOT/build/dex" "$ROOT/build/stage" "$OUT"

if [[ ! -f $KS ]]; then
  "$JDK/bin/keytool" -genkeypair \
    -keystore "$KS" -storetype PKCS12 \
    -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 3650 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=Fake Launcher, OU=Test, O=Test, L=Test, ST=Test, C=CN"
fi

find "$ROOT/src" -name '*.java' | sort > "$ROOT/build/sources.txt"
"$JDK/bin/javac" -encoding UTF-8 --release 8 -classpath "$ANDROID_JAR" -d "$ROOT/build/classes" @"$ROOT/build/sources.txt"
"$BT/d8" --release --min-api 26 --lib "$ANDROID_JAR" --output "$ROOT/build/dex" $(find "$ROOT/build/classes" -name '*.class' | sort)

"$BT/aapt2" link -o "$ROOT/build/base.apk" \
  --manifest "$ROOT/AndroidManifest.xml" \
  -I "$ANDROID_JAR" \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 1 --version-name 1.0

cp "$ROOT/build/base.apk" "$ROOT/build/unsigned.apk"
cp "$ROOT/build/dex/classes.dex" "$ROOT/build/stage/"
( cd "$ROOT/build/stage" && zip -q -9 -D -X -r "$ROOT/build/unsigned.apk" classes.dex )
"$BT/zipalign" -f -p 4 "$ROOT/build/unsigned.apk" "$ROOT/build/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled false --v4-signing-enabled false \
  --out "$OUT/fake-launcher.apk" "$ROOT/build/aligned.apk"
echo "built: $OUT/fake-launcher.apk"
