# Pip and Maple

[Pip and Maple](https://pipandmaple.com/) is available under the [MIT license](LICENSE). Third-party assets retain their [original licenses](docs/ASSETS.md).

An offline game for ages 3–6 on Android phones and tablets, iPhone and iPad. Children learn to write letters and numerals, sound out words, read short stories and work with quantities up to 20. Each child chooses either Pip the fox or Maple the bear as their profile picture and animated guide. Siblings can pick the same buddy and switch later in **Grown-ups → Edit profile**.

![Two animal guides to choose from in Pip and Maple](docs/screenshots/buddies.png)

## Install on a tablet or phone

**iPhone and iPad:** [Build with Xcode](#ios) for iOS 17.2 or later. The downloadable preview below is Android only.

**Android:**

1. Use **Android 8.0 or later**. [Download the 1.5.1 preview](https://github.com/sagivo/pip-and-maple/releases/download/v1.5.1-preview/Pip-and-Maple-1.5.1-preview.apk). Open the APK in Files. The same APK works on tablets and phones.
2. If Android asks, allow this file manager to install the app. Tap **Install**, then **Open**. You can turn that permission off again immediately.
3. Choose a buddy, enter a first name or nickname (up to 16 characters), select an age and tap **Let’s play!** Set the media volume so you can comfortably hear the letter sounds.

### Automatic updates

Open **Grown-ups → App updates** to see the installed version, build number and instructions for your copy. The store checks for updates and installs them according to your device settings. The game never interrupts a lesson with an update prompt.

- **App Store:** In Settings, find **App Store** (under **Apps** on newer systems) and turn on [App Updates](https://support.apple.com/en-us/102629).
- **Google Play:** On the app’s Play Store page, tap **⋮ → [Enable auto update](https://support.google.com/googleplay/answer/113412)**.
- **TestFlight:** Open Pip and Maple in [TestFlight](https://testflight.apple.com/) and turn on **Automatic Updates** for beta builds.
- **Android preview APK:** Install a newer preview over the existing app and choose **Update**. The preview uses a local debug signing key, not the Google Play signing key. It cannot automatically switch to the store version. For local Xcode or Android Studio builds, install the next build from the same source.

**Don’t uninstall to update.** Uninstalling or clearing app storage erases all local profiles and progress.

### Language · שפה · Язык

Tap the **globe** on the buddy, profile or home screen to choose **English**, **עברית**, **Русский** or **Device language**. The default follows the first supported language in the device’s preference list, with English as a fallback. On Android 13 and later, you can also use the system’s app language settings. The choice applies to everyone on this device. Switching languages preserves profiles and unfinished activities.

**Reading and writing follow the selected language.** Hebrew starts with א and reads from right to left, Russian starts with Cyrillic А and English starts with A. Each child has a separate place in each language, including unfinished practice and reviews. Reading progress from older versions stays with English. Math progress is shared, with directions and stories in the selected language. Equations keep their left-to-right order.

The guide speaks the selected language, including math, hints and feedback. All three voices are generated in advance and included with the game. They work offline, even on devices without a speech engine. The guide never reads profile names aloud.

### Playing on a phone

A tablet gives small hands the most room to write. On a phone, start upright for [handwriting](docs/screenshots/phone-portrait.png). Turn it [sideways](docs/screenshots/phone-landscape.png) to put the controls and buddy beside the board. Lift your finger before turning the device to keep the last stroke. In either orientation, tap the lock on the home screen for **Grown-ups**. When entering a nickname, tap the keyboard's check mark to close it.

Profiles stay on the device where they were created. Installing on a second device starts a separate set of profiles.

## Try the first lesson together

Choose **Reading** to start with the first letter or **Math** to start with 1. Watch the guide, touch the yellow dot and follow the path. Lift a finger between strokes. The dot shows where to start again.

After tracing a letter, the child comes back to draw over pale lines in their own handwriting. Tap **Check** to see how it went. Once that feels familiar, the child can [write on a blank board](docs/screenshots/writing.png). If the letter needs another try, the pale lines reappear under the child's drawing. Add a stroke or tap **Undo** to remove the last one. The circular arrow clears the board. **Show me** brings back the guided path.

| Reading | Numbers and math |
| --- | --- |
| ![Pip helping a child trace the next stroke of A](docs/screenshots/tracing.png) | ![Tracing 2 beside two dots](docs/screenshots/numeral.png) |
| ![Joining the sounds of a and m to make am](docs/screenshots/model.png) | ![Counting two apples and choosing a numeral](docs/screenshots/counting.png) |
| ![Putting letters in order to build a word](docs/screenshots/building.png) | ![Choosing what happens to the balls in a math story](docs/screenshots/math-story.png) |

Give the child time to try. Tap the animal or speech bubble to hear the directions again. **Show me** helps with the current step. After a hint or two unsuccessful tries, **Try later** moves on and schedules another opportunity. The house returns home. After four activities at ages 3–4 or five at ages 5–6, the guide suggests an [off-screen activity](docs/screenshots/break.png). There is no automatic next lesson, timer, streak, leaderboard or reward shop.

For a quick look at a later skill, open **Grown-ups** on the home screen, answer the addition question and scroll down. Choose **Blending words** to try reading a word, or **Math stories** to work out what happens when Maple brings Pip another ball. The home screen still returns to the child's regular lesson.

### Watch a story together

Tap the **yellow play button** beside the lesson controls for an optional 11-second Pip and Maple story. Try it while tracing the first letter: follow the yellow dot to draw a path between the friends. Other stories show how to put letters in order, recall a detail, count, compare, add, take away and share equally.

The button appears on relevant activities. During independent reviews or when a story would give away the answer, it waits until a hint, a mistake or a solution. Pause, mute, replay or tap **Back to lesson** at any time. Watching doesn’t change the child’s work or score. The stories play offline with narration and captions in the selected language. **Reduce motion** replaces the animation with three still pictures.

## What children practice

This describes the current source. The 1.5.1 download has an earlier English path without listening, letter-changing or tricky-word activities.

**Reading.** English has 26 [short stories](docs/screenshots/story.png); Hebrew and Russian have 16 each. Tap a word to hear it or follow the highlight with **Read along**. Each story ends with a question about meaning.

- **Hebrew · 175 activities.** Trace and copy all 22 print letters and the five final forms. Match כ to ך and the other final pairs. Read pointed words such as דָּג, find missing letters and build 20 words from right to left. Vowel marks stay with their letters. Listen to the start of a word to find its picture, then change one letter to turn עֵץ into עֵט.
- **Russian · 222 activities.** Trace and copy all 33 Cyrillic capitals, match them with lowercase letters, and explore examples including ёж, съёмка and конь. Practice reading, completing and spelling 20 words such as кот and луна. Listen for the start of a word, then change one letter to turn кот into кит.
- **English · 310 activities.** Trace and copy capitals A–Z, [match uppercase and lowercase](docs/screenshots/case.png), and connect letters with pictures and sounds. The first three letters, A, M and P, already make a word. Then the lessons mix:
  - **Listening.** [Hear “mmmaaap”](docs/screenshots/listening.png) and find the map before seeing any letters.
  - **Reading and spelling.** The guide joins *a* and *m* to make *am*. The child [sounds out a word](docs/screenshots/blending.png), chooses its picture and later [builds it with tiles](docs/screenshots/building-portrait.png). There are 46 words, from *map* to *frog* and *nest*. Another 48 activities ask about a [missing sound](docs/screenshots/missing.png).
  - **Changing a letter.** Make *cap* [from *map*](docs/screenshots/changing.png), then *cat* from *cap*.
  - **Two letters, one sound.** Meet *sh*, *ck*, *ch* and *th* after the single letters.
  - **Tricky words.** Learn [which part of a word](docs/screenshots/tricky.png) such as *is* or *said* doesn't make its usual sound, then spell it.

**Numbers and math · 215 activities.** The seven stages start with 1, 2 and 3, then introduce zero and numbers to 5, numbers to 10, numbers to 20, arithmetic across ten, equal groups and sharing.

- **Start small.** Draw and identify numerals, tap each apple once, recognize small groups at a glance, make sets and compare quantities. Find the number [just before or after](docs/screenshots/order.png) another number.
- **Work within 10.** [Join groups](docs/screenshots/adding.png), [take objects away](docs/screenshots/subtract.png), [fill a frame](docs/screenshots/frame.png) or decide which operation fits an everyday story.
- **Build on ten.** See 13 as a full ten and three more. Use [two ten-frames](docs/screenshots/across-ten.png) to solve 9 + 2 by filling the last space and counting one more. Try the reverse with 11 − 2.
- **Explore multiplication and division.** Tap equal groups to connect 3 × 4 with 4 + 4 + 4. [Share dots](docs/screenshots/sharing.png) one per plate each round and work out how many each plate gets.

The guide uses independent answers, not age or handwriting, to open new stages. Confident children can try harder examples before finishing every variation. After a mistake or hint, pictures and smaller steps return. **Grown-ups** shows the current stage and what comes next. Tap any topic to practice without replacing the regular lesson. The guide uses familiar sums for larger numbers: for example, it says “ten plus three” while the screen shows 13.

New letter questions start with two choices. The guide brings the letter back after a few other activities, shows the example again if the child needed help, and checks each sound and letter pair twice before using them in a word. Independent answers can lead to more choices, fewer clues and longer gaps between reviews. A child can keep learning to read even while drawing still takes practice.

## Thinking and drawing games

**Games start off for every child.** Choose a profile, open **Grown-ups → Game limits** and switch on the games you want. You can also tap the locked **Games** card and answer the grown-up question. Set each daily limit with **− / +** (1–30 minutes, initially 5). **By age** follows the profile; choose 3, 4, 5 or 6 to use that level for just one game. Tap **Save changes**, then go back to the home screen.

Open **Games** to try **Memory pairs** (find matching pictures), **Picture puzzle** (tap two pieces to swap them), **Patterns** (continue a repeating sequence) or **Shape or number** (match the requested feature). Tap the light bulb for a hint. Each board ends with an idea to try away from the screen. [Age-by-age examples and sources](docs/RESEARCH.md#thinking-games-by-age) explain the choices.

**[Draw & Color](docs/screenshots/drawing.png)** has a butterfly, a fish, a flower and a blank page. Pick a color, then tap a shape to fill it or drag a finger to draw. The pencil opens the blank page. Switch between pictures without losing your work. **Undo** reverses the last change, even after **Clear**. Tap the check mark when you’re done. There’s no right answer. The level sets the palette size, from six colors at age 3 to twelve at age 6. Pictures stay in memory only until the round ends.

The limit counts time on an unfinished board while the app is in the foreground, including thinking time. Menus, finished boards, background time, reading and math are excluded. Leaving a game ends its board. Rotation keeps it. **Game limits** shows today's use in minutes and seconds. Reducing a limit, switching a game off and on, or changing its level preserves time spent. At the limit, the board closes and that game stays unavailable until local midnight. A grown-up can change the limit.

Settings and daily use stay with each profile on this device. The app reserves up to five seconds at a time and returns the unused portion on pause, exit or completion. A forced shutdown can count that last portion. The controls rely on the device date and the selected profile. Anyone who can answer the grown-up question can change settings, and children can select another existing profile. New profiles start with all games off.

## Family controls

- Tap the child's portrait on the [home screen](docs/screenshots/home.png) to [switch profiles](docs/screenshots/profiles.png) or choose **Add child**. After restarting, choose the same profile and subject to continue.
- Open **Grown-ups** and solve the addition question to see [progress and suggestions](docs/screenshots/progress.png). Counts show distinct activities the child has completed at least once without a mistake or hint. Each subject suggests something to try away from the screen and offers **Try this activity** for a single exercise.
- Scroll down and tap a skill such as **Building words** or **Taking away** to practice it together. Each subject keeps a separate place for its regular lesson, every practice topic and the suggested single activity. Use **Grown-ups** to return to a topic. Practice contributes to the child's learning history.
- **Edit profile** changes the name, age or buddy. **Remove profile** asks for confirmation and erases that child's local progress. Sound and **Reduce motion** are shared across profiles. The game also respects Android's disabled animation setting and iOS Reduce Motion.

See [the learning design and research](docs/RESEARCH.md) for the studies behind the reading lessons, examples, evidence, review rules and limitations. [Asset notes](docs/ASSETS.md) cover the artwork, audio, licenses and optional authoring tools.

## Privacy and limits

The app requires no account and uses no microphone, advertising, in-app purchases or cloud sync. It stores the nickname, age, avatar, random profile ID, settings, exercise history and current activities in private Android preferences or an atomic JSON file in iOS Application Support. Android backup and device transfer are disabled. The iOS profile directory is excluded from backup. The grown-up question discourages accidental changes; anyone who can answer it can edit profiles.

Creating, editing or deleting a profile keeps the form open until the device confirms the save. During a lesson the app writes changes in order in the background. Guided tracing saves the position on the model after a finger lift. Letter placements, counted objects, dots in a frame and solved turns can also resume. Freehand strokes stay in memory through rotation and are discarded when the child leaves the activity or the process ends.

Drawing checks are approximate. A child may need help with a perfectly reasonable stroke or an unfamiliar picture. The app cannot evaluate spoken reading. The prerecorded narration and US English phonemes are synthetic. Listen together, especially for vowel sounds. The reading path covers introductory letter sounds and short texts. Use it alongside conversation, paper, real objects and shared books.

### PostHog product analytics

Starting with 1.5.2, both apps and the live website send unsampled product events directly to PostHog US. [Mobile events](shared/src/commonMain/kotlin/dev/littlegrove/Usage.kt) and [website events](web/usage.js) use an installation or browser `distinct_id` that survives updates and returning visits. It measures installations, **not individual children**. Visits use `$session_id` and ordered `step` values. A new app launch, profile switch, 30 minutes without events or 24 hours starts a new session. Website sessions are per tab. Web and mobile identities are independent.

- **Paths:** start at `home_viewed` and break down `lesson_opened` or `game_started` by `feature`, `platform`, `language`, `layout`, `orientation` or `$app_version`. `layout` reflects the available compact or large play area, not a hardware model. Filter `channel` to exclude local builds.
- **Funnels:** use `lesson_opened` → `activity_solved` → `lesson_finished`, or `game_started` → `game_finished`. **Hold `attempt_id` constant** across steps. Reopening a lesson starts a separate attempt, even when `activity_resumed` restores the same work. `lesson_finished` means reaching the break, not necessarily solving every activity.
- **Friction:** compare `activity_retry`, `activity_deferred` and `hint_requested` by `topic`, `activity_type` and `hint_source`. Use `activity_ms` on the outcome, not a sum across events: it is cumulative foreground time for this activity since starting or resuming. `game_exited` is navigation; `game_limit_reached` and `game_interrupted` distinguish forced stops. Check `exit_reason` for details.
- **Retention:** use `home_viewed` → `home_viewed` on later days. Break down `app_opened` by `launch_type` (`first_observed`, `returning`, `version_changed`). First observed means first use with version tracking, not a verified new install. An iOS backup restore without the original local data starts a fresh installation ID. Website funnels can use `$pageview` → `tour_opened` → `download_clicked`. A download click doesn’t confirm installation.

[Mobile delivery](shared/src/commonMain/kotlin/dev/littlegrove/UsageDelivery.kt) validates records, batches up to 50 at a time, and preserves timestamps and event IDs across retries. Bad batches are split to isolate rejected records. The outbox holds 1,000 events; long offline periods, storage errors or rejected events can cause loss. Inspect `delivery_*` properties on subsequent events for counts of failures, retries and evictions since the previous report. These counters are best effort, not acknowledgments of ingestion. Website delivery is also best effort. Both clients use a public project token, not an administrative key. See the [privacy notice](web/privacy.html). Before distribution review the children’s privacy and store requirements, configure PostHog IP discard and retention, and update store data disclosures.

## Build from source

Both apps run the same Kotlin Multiplatform model and Compose screens, including the curriculum, practice scheduling, game limits and read-along highlighting. Neither app loads the website. Progress is local to each installation; there is no cross-device sync.

### iOS

On an Apple silicon Mac, install Xcode with an iOS simulator runtime, **JDK 17**, **Python 3** and **FFmpeg** (`brew install openjdk@17 ffmpeg`). Select Xcode in Settings → Locations → Command Line Tools. The build script finds Homebrew's JDK or uses `JAVA_HOME`.

Open [PipAndMaple.xcodeproj](ios/PipAndMaple.xcodeproj), select **PipAndMaple** and an iPhone or iPad simulator, and run. For a physical device, choose your signing team and a unique bundle identifier under Signing & Capabilities. The first build downloads Gradle and Kotlin/Native dependencies and converts the shared Ogg recordings to WAV. No CocoaPods or audio generation is required.

```sh
# From the repository root, with JDK 17 on PATH. Substitute an installed simulator name.
xcodebuild -project ios/PipAndMaple.xcodeproj -scheme PipAndMaple \
  -configuration Debug -destination 'platform=iOS Simulator,name=iPhone 17 Pro' build

# Shared Kotlin tests, with one iOS simulator booted:
./gradlew :shared:linkDebugTestIosSimulatorArm64
xcrun simctl spawn booted "$PWD/shared/build/bin/iosSimulatorArm64/debugTest/test.kexe"
```

Use **Product → Test** on a disposable English-language simulator for the [iOS UI test](ios/PipAndMapleUITests/LaunchTests.swift). It creates a profile, opens a reading lesson and a story, checks persistence after a relaunch and switches languages. [project.yml](ios/project.yml) is the XcodeGen source; run `cd ios && xcodegen generate` only when changing the project configuration.

### Android

Open the project root in Android Studio or use the included Gradle wrapper. Install **JDK 17**, **Android SDK Platform 36**, **Build Tools 35.0.0** and **Platform Tools**. Set `JAVA_HOME` and `ANDROID_HOME` or let Android Studio write the local SDK path to `local.properties`. The first build downloads dependencies. All game assets are included.

```sh
./gradlew :android:assembleDebug :android:assemblePreview :shared:testDebugUnitTest :shared:testPreviewUnitTest lintDebug lintPreview
adb install -r android/build/outputs/apk/preview/android-preview.apk
```

On Windows, use `gradlew.bat`. The package is `dev.littlegrove`. The preview and debug builds share the package ID. Gradle uses the current machine's debug keystore for both. A build signed with a different key cannot update the supplied preview; test it on a separate device or emulator. The separate `release` build has no publisher signing configuration or private key.

### Releasing an update

Publish a stable [GitHub release](https://github.com/sagivo/pip-and-maple/releases/new) tagged `vMAJOR.MINOR.PATCH` from `main` to submit both apps to the stores. The tag sets both versions in CI. Drafts and prereleases do not ship. See [Releasing](docs/RELEASING.md) for the privacy checklist, build-only test, signing and retries.

Before rollout, install the previous store build, create a profile and start a lesson, then offer the new build through TestFlight or Play internal testing. Verify the version in **Grown-ups** and resume the lesson without uninstalling. Local installs test data preservation, not store delivery.

### Project map

- [ios/](ios/) — SwiftUI application, Xcode project, icon, offline media packaging and UI test.
- [android/](android/) — Android application module, activity, manifest, launcher and signing configurations.
- [shared/src/commonMain/](shared/src/commonMain/) — both apps’ Kotlin code, artwork, fonts, audio and movies. [iosMain](shared/src/iosMain/) and [androidMain](shared/src/androidMain/) provide the platform adapters for storage, language, text boundaries, accessibility settings and native players.
- [Curriculum and teaching rules](shared/src/commonMain/kotlin/dev/littlegrove/learn/) — lesson bank, exercise prerequisites, scheduling, progress and stroke geometry.
- [Compose screens](shared/src/commonMain/kotlin/dev/littlegrove/ui/) — profiles, home, guided activities, hints, breaks and grown-up controls.
- [GroveModel](shared/src/commonMain/kotlin/dev/littlegrove/GroveModel.kt) and [FamilyStore](shared/src/commonMain/kotlin/dev/littlegrove/FamilyStore.kt) — navigation, profiles and ordered saves. [Voice](shared/src/commonMain/kotlin/dev/littlegrove/Voice.kt) — interruptible local audio.
- [Language picker](shared/src/commonMain/kotlin/dev/littlegrove/ui/LanguagePicker.kt), [translations](shared/src/commonMain/kotlin/dev/littlegrove/learn/Language.kt), [lesson text](shared/src/commonMain/kotlin/dev/littlegrove/learn/LessonText.kt) and [spoken prompts](shared/src/commonMain/kotlin/dev/littlegrove/learn/Narration.kt).
- [Shared tests](shared/src/commonTest/kotlin/dev/littlegrove/) and [JVM tests](shared/src/androidUnitTest/kotlin/dev/littlegrove/) — curriculum reachability, independent and supported practice, handwriting, letter placement, counting, interruptions, serialization and asset coverage.
- [Homepage](web/) — Cloudflare Pages publishes this directory from `main` with no build step. The [domain Worker](tools/domain.js) serves the Pages origin on `pipandmaple.com` and redirects `www` to the apex. Run `wrangler deploy --config tools/wrangler.jsonc` only when the Worker or its [domain configuration](tools/wrangler.jsonc) changes. Open `web/index.html` locally to preview it. The [illustration script](tools/homepage.py) uses the same Python dependencies as the game artwork. When publishing a new APK, update both download links and the version and size in `web/index.html` along with this README.

### Verification

The reading update after 1.5.1 passed 92 JVM tests in each of the debug and preview variants, Android lint (four notices about newer libraries, no errors) and the media checks for 1,335 audio clips, 114 images and 24 story videos. On an Android 15 tablet emulator, the tablet test passed on a new install and on an update from 1.5.1 with a partly spelled *cat*. The multilingual and compact phone (320 × 568 dp) tests passed too. A speech recognizer checked the new recordings; see the [speech notes](docs/ASSETS.md#speech).

The 1.5.1 preview passed 83 JVM tests, Android lint (three warnings, no errors), APK signature and 16 KB alignment checks, and the bundled media checks for 1,211 audio clips and 99 images. The Android package ID remains `dev.littlegrove` so existing installations can update in place. Earlier owl and rabbit profiles now use Pip and Maple respectively.

Version 1.4 passed 68 JVM tests and Android lint in each of the debug and preview variants. Both APKs passed the media checks for 955 clips, including 251 Hebrew and 251 Russian guide recordings. The preview passed signature and 16 KB alignment checks. On a fresh Android 15 tablet emulator, the update from 1.3 kept a profile and its partly traced A. With the device speech engine disabled, Android reported playback durations matching Hebrew and Russian prompts and the shared English letter name. Mute and language choices survived restarts. The [speech notes](docs/ASSETS.md#hebrew-and-russian) describe automated review and its limits.

The [language tests](shared/src/androidUnitTest/kotlin/dev/littlegrove/LanguageTest.kt) check the alphabets, stories, speech assets, curriculum progression, and saved lessons for each language. On a fresh Android 15 Pixel Tablet emulator, run `python3 tools/test_reading.py --serial emulator-5554 --apk android/build/outputs/apk/preview/android-preview.apk` with the appropriate serial to check switching languages, spelling, read-along, Hebrew reading direction and resuming after a restart. Add `--upgrade-from dist/Little-Grove-1.4-preview.apk` to start with a partly traced English A, switch the interface to Hebrew and check that each lesson opens in the right language after the update.

The 1.2 build passed all 52 JVM tests in each of the debug and preview variants. Offline Android lint reported no issues in either variant. Simulated paths at ages 3 and 6 reached all 363 activities with independent answers and with a mix of hints, retries and deferrals. Both APKs passed the [asset checks](docs/ASSETS.md#verify-the-bundled-assets): 415 narration clips, 26 isolated letter sounds, 61 images, three fonts and the license texts. The preview also passed signature and 16 KB alignment checks.

The signed APK passed a fresh install on a compact Android 15 phone emulator (320 × 568 dp) and an update from 1.1 on an Android 17 Pixel 10 emulator (1080 × 2424 pixels, density 420). The Pixel resumed a partly traced A after the update. Both phones passed 376 enabled lesson target measurements each, including repeated controls. A separate check of 32 compact lesson views at 200% text found a minimum enabled target of 48 dp. Android 17 logged a null video surface message during audio-only playback. Read-along highlighting advanced and the app reported no playback errors.

The [tablet test](tools/test_tablet.py) checks that Mia can finish a partly traced A, a partly spelled *map* and a count of two apples, then change a letter and spell a tricky word. Sam returns to his own question about the numeral 1. The test also checks read-along, addition and subtraction stories, mute, a partially filled frame after a restart, and handwriting in both orientations.

The [phone test](tools/test_phone.py) checks the software keyboard in both orientations, both landscape directions, a partial trace through a restart or update, free writing through rotation, profile editing with 200% text, counting, addition, spelling and read-along. It measures enabled lesson controls against Android's 48 dp touch target recommendation. Use an empty, English-language Pixel 10 emulator with Android 17 and the stock keyboard. With `adb` on `PATH`, substitute the serial from `adb devices`:

```sh
python3 tools/test_phone.py --serial emulator-5554 --apk android/build/outputs/apk/preview/android-preview.apk --screenshots phone-captures
```

For an in-place phone update, add `--upgrade-from dist/Little-Grove-1.1-preview.apk`. The test temporarily enables the on-screen keyboard and changes text scale and rotation. It restores these settings on exit.

To repeat the [tablet test](tools/test_tablet.py), start an **empty, disposable Android 15 (API 35) Pixel Tablet emulator** in English at 2560 × 1600, density 320 and default font scale. Put `adb` on your `PATH`. Replace `emulator-5554` with its serial from `adb devices`:

```sh
python3 tools/test_tablet.py --serial emulator-5554 --apk android/build/outputs/apk/preview/android-preview.apk --screenshots captures
```

The script refuses to run if Pip and Maple is already installed. It creates Mia and Sam, switches between their lessons and checks that unfinished work survives a restart. It also creates Jo, undoes an incorrect stroke, finishes a handwritten A after rotating the tablet, changes Jo's age and buddy, then cancels and confirms removal in separate attempts. Mia and Sam remain for inspection.

To test a tablet update, use another empty emulator, pass `--upgrade-from` with the path of the old APK and use a **1.5.1 APK signed by the same key** for `--apk`.

The emulators ran without audible output. Playback callbacks and file checks cannot establish pronunciation or clarity. Physical device ergonomics, assistive technology and learning outcomes still need [human review](docs/RESEARCH.md#what-to-check-with-a-child).
