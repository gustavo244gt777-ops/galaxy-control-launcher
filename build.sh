#!/usr/bin/env bash
# Build manual (sem Gradle): aapt2 + javac + d8 + zipalign + apksigner.
# Requer: JDK 17 (JAVA_HOME) e Android SDK com platforms;android-34 e
# build-tools;34.0.0 (ANDROID_HOME). Sem dependencias externas do app.
set -euo pipefail

cd "$(dirname "$0")"

: "${JAVA_HOME:?Defina JAVA_HOME (JDK 17, ex.: Temurin)}"
: "${ANDROID_HOME:?Defina ANDROID_HOME (Android SDK)}"
export PATH="$JAVA_HOME/bin:$PATH"

BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
OUT="build"
FINAL="${1:-$OUT/galaxy-control-launcher.apk}"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$(dirname "$FINAL")"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/compiled-res.zip"

echo "== aapt2 link =="
"$BT/aapt2" link \
  -o "$OUT/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --java "$OUT/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code 1 \
  --version-name 1.0 \
  "$OUT/compiled-res.zip"

echo "== javac =="
find app/src/main/java -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR" \
  -cp "$ANDROID_JAR" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt"

echo "== d8 =="
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 \
  --output "$OUT/dex" \
  @"$OUT/classes.txt"

echo "== empacotar classes.dex =="
cp "$OUT/unsigned.apk" "$OUT/with-dex.apk"
(cd "$OUT/dex" && zip -q ../with-dex.apk classes.dex)

echo "== zipalign =="
"$BT/zipalign" -f -p 4 "$OUT/with-dex.apk" "$OUT/aligned.apk"

echo "== chave debug + assinatura =="
KEYSTORE="${DEBUG_KEYSTORE:-debug.keystore}"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass android -keypass android \
    -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "$FINAL" \
  "$OUT/aligned.apk"

echo "== verificacao =="
"$BT/apksigner" verify --verbose --print-certs "$FINAL"
"$BT/aapt" dump badging "$FINAL" | head -20
ls -lh "$FINAL"
echo "OK: $FINAL"
