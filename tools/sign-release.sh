#!/bin/sh
# Builds the release APK and signs it with the public release key. Run from the project root.
# KEYSTORE and ALIAS can be set to use a key stored elsewhere.
set -e
key="${KEYSTORE:-$HOME/.cinema-home-signing/release.keystore}"
alias="${ALIAS:-cinema-home}"
[ -f "$key" ] || { echo "No key at $key. Run tools/create-release-key.sh first." >&2; exit 1; }
sdk="${ANDROID_HOME:-$(sed -n 's/^sdk\.dir=//p' local.properties)}"
apksigner="$sdk/build-tools/36.0.0/apksigner"
version=$(sed -n 's/.*versionName = "\(.*\)"/\1/p' app/build.gradle.kts)
out=dist/release
apk="$out/cinema-home-$version.apk"

gradle :app:testDebugUnitTest :app:assembleRelease
mkdir -p "$out"
"$apksigner" sign --ks "$key" --ks-key-alias "$alias" --out "$apk" app/build/outputs/apk/release/app-release.apk
rm -f "$apk.idsig"
certs=$("$apksigner" verify --print-certs "$apk")
if echo "$certs" | grep -q "CN=Android Debug"; then
  rm -f "$apk"
  echo "Refusing to release an APK signed with a debug key." >&2
  exit 1
fi
(cd "$out" && shasum -a 256 "cinema-home-$version.apk" > SHA256SUMS)
echo "$certs" | grep "SHA-256"
cat "$out/SHA256SUMS"
