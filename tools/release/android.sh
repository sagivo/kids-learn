#!/usr/bin/env bash
set -euo pipefail
umask 077
key=$(mktemp)
trap 'rm -f "$key"' EXIT
printf '%s' "$ANDROID_UPLOAD_P12" | base64 --decode > "$key"
unset ANDROID_UPLOAD_P12
bundle=android/build/outputs/bundle/release/android-release.aab
signed="$RUNNER_TEMP/PipAndMaple-$VERSION.aab"
jarsigner -keystore "$key" -storetype PKCS12 -storepass:env ANDROID_UPLOAD_PASSWORD -signedjar "$signed" "$bundle" upload
unset ANDROID_UPLOAD_PASSWORD
jarsigner -verify -verbose -certs "$signed" > "$RUNNER_TEMP/verification.txt"
grep -q 'jar verified' "$RUNNER_TEMP/verification.txt"
if grep -q 'CN=Android Debug' "$RUNNER_TEMP/verification.txt"; then exit 1; fi
node tools/release/play.mjs "$signed"
