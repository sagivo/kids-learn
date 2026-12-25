# Publishing Pip and Maple

1. Confirm both stores can accept an update. Resolve earlier reviews first; check privacy, age, export and policy answers against the actual changes. Analytics are website-only. Check that mobile builds remain free of analytics and match the stores’ no-data-collection disclosures. The workflow does not make legal declarations in the consoles.
2. Open [New GitHub release](https://github.com/sagivo/pip-and-maple/releases/new), create a new tag such as `v1.5.2` on `main`, and write a short user-facing description. A `## What's new` section takes priority. The same plain text, up to 500 characters, is sent to both stores.
3. Publish the stable release. Alternatively: `gh release create v1.5.2 --target main --title 'Pip and Maple 1.5.2' --notes 'Describe the changes here.'` Use the UI or your own authenticated CLI, not another workflow's default GITHUB_TOKEN (which suppresses downstream runs).
4. Follow [Mobile store releases](https://github.com/sagivo/pip-and-maple/actions/workflows/stores.yml). After tests pass, Android goes to Google Play production (full rollout) and iOS to App Review with automatic release after approval. Green means submitted or already present, not necessarily live. Wait for both reviews before publishing another version.

**Run workflow** only tests and builds both platforms without store secrets. Drafts, prereleases, and plain tag pushes never publish. Publishing a prerelease as stable requires a valid final tag. Don't move tags. GitHub builds the release commit, not the working tree. Only trusted maintainers should be able to create `v*` tags or change workflows.

## Homepage APK

Mark the stable release as latest. After Play accepts the bundle, the `apk` job downloads Google’s signed universal APK for that build, verifies its signing certificate, package, version, alignment and privacy checks, then attaches `PipAndMaple.apk` to the tag. Both homepage links and the README use [GitHub’s latest download](https://github.com/sagivo/pip-and-maple/releases/latest/download/PipAndMaple.apk). No website edits are needed. The link may be unavailable between publishing the release and completing this job. If generation times out, rerun the failed job. An existing asset with a different digest is never overwritten automatically.

## Versions and retries

Use increasing `vMAJOR.MINOR.PATCH` tags with no leading zeros, minor and patch below 1000. CI writes `ios/Version.xcconfig` in the runner checkout only. Both apps use the tag without `v` and the same integer `major × 1,000,000 + minor × 1,000 + patch` (1.5.2 → 1005002). Local builds use the checked-in file. Do not reuse a version or manually upload a different binary with the same build number.

If one job fails, fix the store issue or credentials and **Re-run failed jobs**. Already uploaded builds are reused. If you change code, publish a higher version instead. Check [Play Console](https://play.google.com/console/u/0/developers/8099776116346765776/app/4972788257841479025/publishing) or [App Store Connect](https://appstoreconnect.apple.com/apps/6851915075/distribution) for pending reviews, agreements or a required manual submission. Neither store can guarantee approval.

## Credentials and maintenance

Keep credentials out of Git. The two GitHub environments allow only `v*` tags, not branches. Use `gh secret set NAME --env ENVIRONMENT < file` to rotate a secret. For binary files pipe `openssl base64 -A -in file` to `gh secret set` instead.

- `play-production`: `ANDROID_UPLOAD_P12` (base64 PKCS12 with alias `upload`), `ANDROID_UPLOAD_PASSWORD`, `PLAY_SERVICE_ACCOUNT_JSON` (raw JSON with production permission on `dev.littlegrove`). Google retains the app signing key.
- `apple-production`: `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8` (raw PEM), `APPLE_TEAM_ID`, `IOS_DISTRIBUTION_P12_BASE64`, `IOS_DISTRIBUTION_P12_PASSWORD`. Renew the Apple Distribution certificate before expiry and update both P12 secrets. The runner obtains a provisioning profile and signs in a temporary keychain. Revisit the non-exempt encryption setting if adding cryptography beyond OS transport services.

Run `node --test tools/release/*.test.mjs`, `shellcheck tools/release/*.sh` and `actionlint` locally. The App Store Connect helper, tests, notes parser and iOS signing logic are adapted from [DroidHands](https://github.com/sagivo/droidhands/tree/b024aa96c7cbc50a88bf37400b8b03871076507b/scripts) under [Apache-2.0](../tools/release/LICENSE). No sibling checkout is required in CI.
