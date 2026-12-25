#!/usr/bin/env bash
# Adapted from sagivo/droidhands scripts/store-release.sh (Apache-2.0; see LICENSE).
set -euo pipefail
umask 077
WORK=$(mktemp -d)
SECURITY=security
bundle=dev.littlegrove
export ASC_KEY_PATH="$WORK/AuthKey_$ASC_KEY_ID.p8"
printf '%s\n' "$ASC_KEY_P8" > "$ASC_KEY_PATH"
IOS_DISTRIBUTION_P12="$WORK/distribution.p12"
printf '%s' "$IOS_DISTRIBUTION_P12_BASE64" | base64 --decode > "$IOS_DISTRIBUTION_P12"
unset ASC_KEY_P8 IOS_DISTRIBUTION_P12_BASE64

die() { echo "$*" >&2; exit 1; }
asc() { node tools/release/app-store-connect.mjs "$@"; }
KEYCHAIN=""
OLD_KEYCHAINS=()
CERT_SERIAL=""

# Puts the distribution certificate in a keychain of its own for this run (removed on exit), and sets
# CERT_SERIAL to the certificate's serial number.
ios_keychain() {
  KEYCHAIN="$WORK/signing.keychain-db"
  local password
  password="$(openssl rand -hex 16)"
  local line
  while IFS= read -r line; do
    line="${line#"${line%%[![:space:]]*}"}"
    line="${line#\"}"
    OLD_KEYCHAINS+=("${line%\"}")
  done < <("$SECURITY" list-keychains -d user)
  "$SECURITY" create-keychain -p "$password" "$KEYCHAIN" || die "Could not create a keychain for signing."
  "$SECURITY" set-keychain-settings -lut 21600 "$KEYCHAIN"
  "$SECURITY" unlock-keychain -p "$password" "$KEYCHAIN"
  "$SECURITY" import "$IOS_DISTRIBUTION_P12" -k "$KEYCHAIN" -f pkcs12 -P "$IOS_DISTRIBUTION_P12_PASSWORD" \
    -T /usr/bin/codesign -T /usr/bin/security >/dev/null || die "Could not import $IOS_DISTRIBUTION_P12 (is IOS_DISTRIBUTION_P12_PASSWORD right?)."
  # Apple's intermediate certificate, so codesign can build the chain on a machine that lacks it.
  if "${CURL:-curl}" -sSf --max-time 60 -o "$WORK/AppleWWDRCAG3.cer" https://www.apple.com/certificateauthority/AppleWWDRCAG3.cer; then
    "$SECURITY" import "$WORK/AppleWWDRCAG3.cer" -k "$KEYCHAIN" >/dev/null 2>&1 || true
  fi
  "$SECURITY" set-key-partition-list -S apple-tool:,apple:,codesign: -s -k "$password" "$KEYCHAIN" >/dev/null ||
    die "Could not allow codesign to use the certificate's key."
  "$SECURITY" list-keychains -d user -s "$KEYCHAIN" ${OLD_KEYCHAINS[@]+"${OLD_KEYCHAINS[@]}"}
  local serial
  serial="$("$SECURITY" find-certificate -c "Apple Distribution" -p "$KEYCHAIN" | openssl x509 -noout -serial 2>/dev/null)" ||
    die "$IOS_DISTRIBUTION_P12 holds no Apple Distribution certificate."
  CERT_SERIAL="${serial#serial=}"
  [ -n "$CERT_SERIAL" ] || die "$IOS_DISTRIBUTION_P12 holds no Apple Distribution certificate."
}

ios_keychain_cleanup() {
  [ -n "$KEYCHAIN" ] || return 0
  "$SECURITY" list-keychains -d user -s ${OLD_KEYCHAINS[@]+"${OLD_KEYCHAINS[@]}"} 2>/dev/null || true
  "$SECURITY" delete-keychain "$KEYCHAIN" 2>/dev/null || true
  KEYCHAIN=""
}

cleanup() {
  ios_keychain_cleanup
  rm -rf "$WORK"
}
trap cleanup EXIT
args=(--bundle-id "$bundle" --version "$VERSION" --build "$BUILD")
uploaded=$(asc has-build "${args[@]}")
if [[ $uploaded == no ]]; then
  ios_keychain
  unset IOS_DISTRIBUTION_P12_PASSWORD
  profile=$(asc profile --bundle-id "$bundle" --certificate-serial "$CERT_SERIAL" --out "$WORK/profile.mobileprovision")
  name=$(jq -er .name <<< "$profile")
  uuid=$(jq -er .uuid <<< "$profile")
  profiles="$HOME/Library/Developer/Xcode/UserData/Provisioning Profiles"
  mkdir -p "$profiles"
  cp "$WORK/profile.mobileprovision" "$profiles/$uuid.mobileprovision"
  # Only OS-provided transport encryption is used by this app.
  plutil -replace ITSAppUsesNonExemptEncryption -bool NO ios/PipAndMaple/Info.plist
  xcodebuild archive -project ios/PipAndMaple.xcodeproj -scheme PipAndMaple -configuration Release \
    -destination 'generic/platform=iOS' -archivePath "$WORK/app.xcarchive" \
    DEVELOPMENT_TEAM="$APPLE_TEAM_ID" CODE_SIGN_STYLE=Manual CODE_SIGN_IDENTITY='Apple Distribution' \
    PROVISIONING_PROFILE_SPECIFIER="$name" OTHER_CODE_SIGN_FLAGS="--keychain $KEYCHAIN"
  cat > "$WORK/export.plist" <<PLIST
<plist version="1.0"><dict>
  <key>method</key><string>app-store-connect</string>
  <key>teamID</key><string>$APPLE_TEAM_ID</string>
  <key>signingStyle</key><string>manual</string>
  <key>signingCertificate</key><string>Apple Distribution</string>
  <key>provisioningProfiles</key><dict><key>$bundle</key><string>$name</string></dict>
  <key>manageAppVersionAndBuildNumber</key><false/>
</dict></plist>
PLIST
  xcodebuild -exportArchive -archivePath "$WORK/app.xcarchive" -exportPath "$WORK/out" -exportOptionsPlist "$WORK/export.plist"
  ios_keychain_cleanup
  xcrun altool --upload-app -f "$WORK/out/PipAndMaple.ipa" --type ios --apiKey "$ASC_KEY_ID" --apiIssuer "$ASC_ISSUER_ID" --p8-file-path "$ASC_KEY_PATH"
fi
if [[ -n ${REPLACE_PENDING:-} ]]; then args+=(--replace-pending "$REPLACE_PENDING"); fi
asc submit "${args[@]}" --notes-file "$NOTES_FILE" --wait-minutes 60
