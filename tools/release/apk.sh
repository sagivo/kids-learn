#!/usr/bin/env bash
set -euo pipefail
apk="$RUNNER_TEMP/PipAndMaple.apk"
# Play can take a few minutes to generate APKs after accepting a bundle.
for attempt in {1..20}; do
  if node tools/release/play.mjs --apk "$apk"; then break; fi
  if (( attempt == 20 )); then exit 1; fi
  sleep 15
done
unset PLAY_SERVICE_ACCOUNT_JSON

tools="$ANDROID_HOME/build-tools/35.0.0"
cert=86e9293e9d2c04e88bcc01d69ca66ffe092305ab071a20d1aca1e7fe68d72b91
"$tools/apksigner" verify --print-certs "$apk" | grep -Fx "Signer #1 certificate SHA-256 digest: $cert"
"$tools/aapt" dump badging "$apk" | grep -F "package: name='dev.littlegrove' versionCode='$BUILD' versionName='$VERSION' "
"$tools/zipalign" -c -P 16 4 "$apk"
python3 tools/release/check-privacy.py "$apk"
