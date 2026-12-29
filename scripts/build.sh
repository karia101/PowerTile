#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION="1.3.0"
APP_NAME="PowerTile-${VERSION}"
SRC="$ROOT/app/src/main"
LIBS="$ROOT/libs"
BUILD="$ROOT/build"

die() { echo "error: $*" >&2; exit 1; }

find_android_jar() {
  if [[ -n "${ANDROID_JAR:-}" ]]; then
    printf '%s\n' "$ANDROID_JAR"
    return
  fi
  local sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [[ -z "$sdk" ]]; then
    for candidate in "$HOME/Android/Sdk" /usr/lib/android-sdk /opt/android-sdk; do
      if [[ -d "$candidate" ]]; then sdk="$candidate"; break; fi
    done
  fi
  [[ -n "$sdk" ]] || die "set ANDROID_HOME or ANDROID_JAR"
  for api in 35 34 36; do
    if [[ -f "$sdk/platforms/android-$api/android.jar" ]]; then
      printf '%s\n' "$sdk/platforms/android-$api/android.jar"
      return
    fi
  done
  die "Android platform 34+ not found under $sdk/platforms"
}

find_tool() {
  local name="$1" explicit="${2:-}"
  if [[ -n "$explicit" ]]; then printf '%s\n' "$explicit"; return; fi
  command -v "$name" 2>/dev/null || die "$name not found (set ${name^^})"
}

ANDROID_JAR="$(find_android_jar)"
ANDROID_RES_JAR="${ANDROID_RES_JAR:-$ANDROID_JAR}"
AAPT2="$(find_tool aapt2 "${AAPT2:-}")"
D8="$(find_tool d8 "${D8:-}")"
ZIPALIGN="$(find_tool zipalign "${ZIPALIGN:-}")"
APKSIGNER="$(find_tool apksigner "${APKSIGNER:-}")"

for jar in \
  "$LIBS/shizuku-api-13.1.5.jar" \
  "$LIBS/shizuku-provider-13.1.5.jar" \
  "$LIBS/shizuku-aidl-13.1.5.jar"; do
  [[ -f "$jar" ]] || die "missing $jar"
done

rm -rf "$BUILD"
mkdir -p "$BUILD/classes" "$BUILD/dex"

mapfile -t JAVA_FILES < <(find "$SRC/java" -name '*.java' | sort)
javac -source 8 -target 8 -Xlint:-options \
  -cp "$ANDROID_JAR:$LIBS/shizuku-api-13.1.5.jar:$LIBS/shizuku-provider-13.1.5.jar:$LIBS/shizuku-aidl-13.1.5.jar" \
  -d "$BUILD/classes" "${JAVA_FILES[@]}"

jar cf "$BUILD/app.jar" -C "$BUILD/classes" .

"$AAPT2" compile --dir "$SRC/res" -o "$BUILD/res.zip"
"$AAPT2" link -I "$ANDROID_RES_JAR" \
  --manifest "$SRC/AndroidManifest.xml" \
  -R "$BUILD/res.zip" --auto-add-overlay \
  -o "$BUILD/unsigned.apk"

"$D8" --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD/dex" \
  "$BUILD/app.jar" \
  "$LIBS/shizuku-api-13.1.5.jar" \
  "$LIBS/shizuku-provider-13.1.5.jar" \
  "$LIBS/shizuku-aidl-13.1.5.jar"

cp "$BUILD/unsigned.apk" "$BUILD/with-dex.apk"
( cd "$BUILD/dex" && zip -q -j "$BUILD/with-dex.apk" classes.dex )
"$ZIPALIGN" -f 4 "$BUILD/with-dex.apk" "$BUILD/aligned.apk"

if [[ -n "${KEYSTORE:-}" ]]; then
  : "${KEYSTORE_PASSWORD:?set KEYSTORE_PASSWORD}"
  : "${KEY_ALIAS:?set KEY_ALIAS}"
  : "${KEY_PASSWORD:?set KEY_PASSWORD}"
  "$APKSIGNER" sign --ks "$KEYSTORE" --ks-pass "pass:$KEYSTORE_PASSWORD" \
    --ks-key-alias "$KEY_ALIAS" --key-pass "pass:$KEY_PASSWORD" \
    --out "$BUILD/$APP_NAME.apk" "$BUILD/aligned.apk"
  "$APKSIGNER" verify --verbose --print-certs "$BUILD/$APP_NAME.apk"
else
  cp "$BUILD/aligned.apk" "$BUILD/$APP_NAME-unsigned.apk"
  echo "Built unsigned APK: $BUILD/$APP_NAME-unsigned.apk"
fi

( cd "$BUILD" && sha256sum "$APP_NAME"*.apk > SHA256SUMS.txt )
ls -lh "$BUILD"/*.apk
