# Publishing Pip and Maple

From a clean, pushed `main` with Node 22 and `gh` signed in, run:

```sh
./release "Describe the changes for families."
```

`./release` alone uses generic notes. `./release --dry-run` previews without publishing. The script checks for new commits, increments the last stable patch, pins the exact commit and starts [Mobile store releases](https://github.com/sagivo/pip-and-maple/actions/workflows/stores.yml). It returns immediately. CI handles tests, privacy checks, signing, Play production rollout, App Review submission, automatic release after approval, and the homepage APK. Cloudflare Pages already deploys website files from `main`. Success means submitted, not necessarily live.

Normally wait for the previous review. To intentionally supersede the previous patch **while Apple is still waiting for review**, use `./release --replace-pending "What changed"`. This adds an invisible version-specific instruction to the release notes. Only after Apple validates the new build will CI withdraw the matching single-item waiting submission and reuse its version record. It will not withdraw an in-progress review or unrelated items. Cancellation can reset queue position. Stores run independently: if one fails, the other may already be submitted.

Check privacy, age, export and policy answers against the actual changes. The workflow does not make legal declarations. For a minor or major version, publish a stable `vMAJOR.MINOR.PATCH` release from `main` with `gh release create ... --latest=false` using your authenticated CLI. Do not use another workflow’s default `GITHUB_TOKEN` (it suppresses downstream runs).

**Run workflow** only tests and builds both platforms without store secrets. Drafts, prereleases, and plain tag pushes never publish. Publishing a prerelease as stable requires a valid final tag. Don't move tags. GitHub builds the release commit, not the working tree. Only trusted maintainers should be able to create `v*` tags or change workflows.

## Homepage APK

After Play accepts the bundle, the `apk` job downloads Google’s signed universal APK for that build, verifies its signing certificate, package, version, alignment and privacy checks, then attaches `PipAndMaple.apk` to the tag. Both homepage links and the README use [GitHub’s latest download](https://github.com/sagivo/pip-and-maple/releases/latest/download/PipAndMaple.apk). No website edits are needed. The script keeps the old download active until the verified asset is attached, then CI marks the newest release latest. Avoid manually marking it latest early. If generation times out, rerun the failed job. An existing asset with a different digest is never overwritten automatically.

## Versions and retries

Use increasing `vMAJOR.MINOR.PATCH` tags with no leading zeros, minor and patch below 1000. CI writes `ios/Version.xcconfig` in the runner checkout only. Both apps use the tag without `v` and the same integer `major × 1,000,000 + minor × 1,000 + patch` (1.5.2 → 1005002). Local builds use the checked-in file. Do not reuse a version or manually upload a different binary with the same build number.

If one job fails, fix the store issue or credentials and **Re-run failed jobs**. Already uploaded builds are reused. If you change code, publish a higher version instead. Check [Play Console](https://play.google.com/console/u/0/developers/8099776116346765776/app/4972788257841479025/publishing) or [App Store Connect](https://appstoreconnect.apple.com/apps/6851915075/distribution) for pending reviews, agreements or a required manual submission. Neither store can guarantee approval.

## Credentials and maintenance

Keep credentials out of Git. The two GitHub environments allow only `v*` tags, not branches. Use `gh secret set NAME --env ENVIRONMENT < file` to rotate a secret. For binary files pipe `openssl base64 -A -in file` to `gh secret set` instead.

- `play-production`: `ANDROID_UPLOAD_P12` (base64 PKCS12 with alias `upload`), `ANDROID_UPLOAD_PASSWORD`, `PLAY_SERVICE_ACCOUNT_JSON` (raw JSON with production permission on `dev.littlegrove`). Google retains the app signing key.
- `apple-production`: `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8` (raw PEM), `APPLE_TEAM_ID`, `IOS_DISTRIBUTION_P12_BASE64`, `IOS_DISTRIBUTION_P12_PASSWORD`. Renew the Apple Distribution certificate before expiry and update both P12 secrets. The runner obtains a provisioning profile and signs in a temporary keychain. Revisit the non-exempt encryption setting if adding cryptography beyond OS transport services.

Run `node --test tools/release/*.test.mjs`, `shellcheck tools/release/*.sh` and `actionlint` locally. The App Store Connect helper, tests, notes parser and iOS signing logic are adapted from [DroidHands](https://github.com/sagivo/droidhands/tree/b024aa96c7cbc50a88bf37400b8b03871076507b/scripts) under [Apache-2.0](../tools/release/LICENSE). No sibling checkout is required in CI.
