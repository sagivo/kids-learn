# Pip and Maple assets

The project includes the rendered artwork, fonts and audio. Android packages the original clips. The [iOS build](../ios/prepare_media.py) decodes Ogg Vorbis to 16-bit PCM WAV with FFmpeg and copies the other media unchanged. Both apps use the same Compose resources for the artwork and fonts. Running the optional Python tools, downloading a speech model and connecting to the internet are unnecessary for play. Both apps include [credits and license texts](../shared/src/commonMain/assets/licenses/).

## Illustrations and print

- **Original illustrations.** [buddies.py](../tools/buddies.py) draws Pip and Maple in two poses, the stump and the shared two-face logo for Android, iOS and the website. [meadow.py](../tools/meadow.py) draws landscape and portrait backgrounds; [covers.py](../tools/covers.py) draws the reading, math and games covers. [paint.py](../tools/paint.py) renders the vector shapes with a seeded paper texture. These produce 13 WebP files in [drawable-nodpi](../shared/src/commonMain/composeResources/drawable/). The interface icons, launcher mask, [coloring pages](../shared/src/commonMain/kotlin/dev/littlegrove/games/Drawing.kt) and [handwriting paths](../shared/src/commonMain/kotlin/dev/littlegrove/learn/Handwriting.kt) were made for the game.
- **Vocabulary and counting.** The `pic_*.png` files come from Google's [Noto Emoji 2D PNG collection](https://github.com/googlefonts/noto-emoji/tree/main/2D/png/512), copyright 2013 Google LLC. [pictures.py](../tools/pictures.py) maps each image key to its source code point and downloads missing files at 512 × 512. The [upstream README](https://github.com/googlefonts/noto-emoji#license) identifies most image resources as Apache-2.0. The repository's root license contains the SIL Open Font License. Both [Apache-2.0](../shared/src/commonMain/assets/licenses/apache-2.0.txt) and the [upstream license](../shared/src/commonMain/assets/licenses/noto.txt) are included. The spinning top and localized reading covers are original artwork rendered by [covers.py](../tools/covers.py).
- **Typefaces.** The three bundled font files are from Google Fonts under the SIL Open Font License 1.1. [Fredoka](https://github.com/google/fonts/tree/main/ofl/fredoka) 2.001 is used for large labels ([license](../shared/src/commonMain/assets/licenses/fredoka.txt)), [Nunito](https://github.com/google/fonts/tree/main/ofl/nunito) 3.602 for instructions ([license](../shared/src/commonMain/assets/licenses/nunito.txt)), and [Andika Bold](https://github.com/google/fonts/tree/main/ofl/andika) 6.101 for reading and number forms ([license](../shared/src/commonMain/assets/licenses/andika.txt)). Compose sets the weights of the variable fonts when rendering.

## Speech

The stories and prompts are original. The guide uses prerecorded synthetic speech in English, Hebrew and Russian. The English reading curriculum uses US English. Listen with a child before relying on a particular pronunciation; the sounds in a family's variety of English may differ.

- **Letter sounds:** [Open Letter Sounds](https://github.com/purplecomputerorg/openlettersounds) by Purple Computer, `en-us/marin`, [CC0 1.0](../shared/src/commonMain/assets/licenses/openlettersounds.txt). The 26 mono WAVs in [phoneme](../shared/src/commonMain/assets/phoneme/) match the primary `a.wav`–`z.wav` files in the [distribution](https://purplecomputerorg.github.io/openlettersounds/openlettersounds-en-us-marin.zip) byte for byte. The source metadata marks each primary clip as reviewed. The app plays these short sounds separately from spoken letter names. `sh.wav`, `ch.wav` and `th.wav` aren't in that collection. [narration.py](../tools/narration.py) cuts them from the first sound of *sheep*, *chick* and *thumb* in the English guide's voice. *ck* uses the /k/ recording.
- **Character voices:** [Pip and Maple](../tools/voices/) are the original synthetic speakers from the [welcome video](videos/Pip-and-Maple-Welcome.mp4). Keep these clean reference takes out of the app. The English game directions, introductions, short movies and selected prompts were performed with VoxCPM2 using these references. For the other clips, [buddy_voice.py](../tools/buddy_voice.py) transfers the same two voices onto existing takes with the [OpenVoice V2 converter](https://huggingface.co/myshell-ai/OpenVoiceV2) (MIT). This keeps the timing of individual words, localized lessons and arithmetic. The isolated sounds below are deliberately shared.
- **Offline files:** The five `voice*` and `reading-*` folders hold Maple’s lines. [pip/](../shared/src/commonMain/assets/pip/) mirrors them for Pip, except for `buddy`, `who`, `pip` and `maple`. Those four pre-profile cues live in the original banks: Maple hosts the pickers and each character introduces themselves. Changing the profile’s buddy cancels any previous speech. The website’s math examples use Maple’s `problem_play` and `operation` clips.
- **English source takes:** [narration.py](../tools/narration.py) defines 538 cues and generates base takes at 24 kHz mono. It uses [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) v1.0, the [ONNX Community conversion](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX) and the `af_heart` voice. The model is Apache-2.0 licensed. Only the rendered audio is bundled. [phonics.py](../tools/phonics.py) shapes the recordings of single words, as described [below](#words-for-sounding-out).
- **Hebrew and Russian source takes:** [guide.py](../tools/guide.py) uses [VoxCPM2](https://huggingface.co/openbmb/VoxCPM2) (Apache-2.0) to design an original teacher voice for each language. Audio is generated at 48 kHz and mastered to 24 kHz mono Ogg Vorbis. [Narration.kt](../shared/src/commonMain/kotlin/dev/littlegrove/learn/Narration.kt) selects the local guide and reading recordings. [primer.py](../tools/primer.py) extracts words, stories and comprehension questions from [Primers.kt](../shared/src/commonMain/kotlin/dev/littlegrove/learn/Primers.kt) and supplies the letter names and prompts. Each reading passage has a complete recording and separate word clips for highlighting and replay. No device speech engine, model download or voice pack is required.
- **Playback:** [Voice.kt](../shared/src/commonMain/kotlin/dev/littlegrove/Voice.kt) drives Android `MediaPlayer` and iOS `AVAudioPlayer`. It queues sounds in order and stops on mute, page changes and app pause. The highlighted letter, story word or number follows the playback callback for that clip. The 47 `slow_*` clips say a word without a break between its sounds. The article *a*, the isolated sound of *a* in *apple* and the letter name A each have a separate recording. The app never asks for the child's voice.

## Animated story tutorials

[BuddyStory.kt](../shared/src/commonMain/kotlin/dev/littlegrove/learn/BuddyStory.kt) contains the scripts, captions and rules for offering a story. The [eight original shorts](../shared/src/commonMain/assets/movies/) reuse the buddy and meadow artwork, vocabulary pictures and fonts described above. Each 10.8-second MP4 has three equal scenes, H.264 baseline video at 768 × 432 and mono AAC speech with Pip in the first and last scenes and Maple in the middle. The word tiles use the selected alphabet and reading direction. [StoryPlayer.kt](../shared/src/commonMain/kotlin/dev/littlegrove/ui/StoryPlayer.kt) follows the playback position for captions and uses WebP stills for reduced motion or a decoder failure.

### Keeping the voices consistent

Use the same character reference for every new line. For direct English takes use the VoxCPM2 environment below with `ref_audio` pointing at `tools/voices/pip.flac` or `tools/voices/maple.flac`. For continuation, the corresponding transcripts are “Oh, hey there! I'm Pip. You see that little star up there? Let's see if we can catch it!” and “And I'm Maple! We're so glad you're here. Can you give us a big wave?” Trim any lead-in from the reference and master to mono 24 kHz Vorbis. Check the speaker, words and timing before replacing an existing clip.

For voice transfer, use **uncast** source recordings, never a previously converted bank. The source-take tools below write into the project by default; run them in a disposable copy. The original five banks are also available in the project history before character voices. Install NumPy, SoundFile, SciPy and PyTorch 2.5, put the [OpenVoice](https://github.com/myshell-ai/OpenVoice) source on `PYTHONPATH`, and save `converter/config.json` and `converter/checkpoint.pth` from OpenVoice V2 outside the project. The output directory is separate; existing files are skipped, so place any approved direct takes there first.

```sh
python3 tools/buddy_voice.py /path/to/converter /path/to/uncast/assets /path/to/cast
```

For the shorts, generate source takes in a fresh scratch directory using the English and Hebrew/Russian environments below. Put approved direct recordings (e.g. `path-en-0.ogg`) into `cast-scenes` before converting the remaining lines. Check each take against its caption and keep it under 3.4 seconds. The last command needs Pillow and FFmpeg with libx264, not a speech model.

```sh
python3 tools/movie_voice.py /path/to/scratch --kokoro /path/to/kokoro-files
python3 tools/movie_voice.py /path/to/scratch --vox /path/to/VoxCPM2-bf16 --references /path/to/voice-work
python3 tools/buddy_voice.py /path/to/converter /path/to/scratch /path/to/cast-scenes --movies
python3 tools/movies.py /path/to/cast-scenes
```

## Verify the bundled assets

Install `ffmpeg` and `ffprobe` on your `PATH` to decode the movies and check both tracks, timing and speech in every scene. From the project root, after building the Android preview:

```sh
python3 -m pip install numpy pillow soundfile
python3 tools/check_assets.py android/build/outputs/apk/preview/android-preview.apk
```

[check_assets.py](../tools/check_assets.py) decodes all audio clips, checks their names against the scripts and alphabet, and looks for missing samples, silence, invalid values and identical files across languages or buddies. It decodes the images, checks vocabulary pictures and loads all three fonts. With the APK argument it also checks ZIP integrity, direct access to audio, identical audio, image and font bytes and bundled license texts. Pass `--ios-app /path/to/PipAndMaple.app` to check the iOS bundle as well: the checker compares decoded samples to the shared Ogg files and verifies the remaining assets byte for byte. Omit both arguments to check just the source assets. The speech model is unnecessary for these checks.

## Optional authoring workflow

The following commands run from the project root in a Python 3.13 environment. The first three drawing commands overwrite the generated art. The pictures tool requires `curl` and internet access. Keep a copy of existing art if you want to compare the results.

```sh
python -m pip install numpy==2.4.2 pillow==12.2.0 resvg-py==0.5.0
python tools/buddies.py
python tools/meadow.py
python tools/covers.py
python tools/pictures.py
```

### Hebrew and Russian

On an Apple Silicon Mac, download the JSON files and weight shards from [the pinned VoxCPM2-bf16 snapshot](https://huggingface.co/mlx-community/VoxCPM2-bf16/tree/a7fb80d9056983135a54ca3f71fcc5a637ccddf5) into a separate directory. In a dedicated Python 3.13 environment:

```sh
python -m pip install mlx-audio==0.6.13 mlx==0.33.0 transformers==5.27.1 numpy==2.5.5 scipy==1.18.1 soundfile==0.14.0
python tools/guide.py /path/to/VoxCPM2-bf16 /path/to/voice-work
python tools/render_reading.py /path/to/VoxCPM2-bf16 /path/to/voice-work
```

The work directory holds generated voice references. Keep these for later revisions. The renderer skips existing clips. To revise a guide line, edit `guide.tsv`, move the old clip out of the asset directory and use e.g. `--language he --key buddy` to regenerate just that prompt. The optional `--seed` changes the delivery while keeping the speaker reference. For short phrases, try `--continue-reference` to provide the preceding sentence as context. The packaged clips include selected retakes and edits to silence between sentences; regenerated audio may differ.

Check each take for extra words, clipped consonants and odd pauses. Also play the numbers in sequence and in complete sums. The 1.4 review used Whisper large-v3-turbo transcripts, pitch and pause measurements, and [UTMOS22](https://huggingface.co/OpenVoiceOS-Model-Exports/utmos-onnx) to identify takes for review.

For 1.5, the reading renderer separates the printed Hebrew with niqqud from the speech input. The model can read vowel marks as extra characters. Some short clips use phonetic spellings to disambiguate the vowels. Listen to the letter names both alone and in a sequence, and compare the word-by-word reading with the complete passage. Automated transcription helped select retakes, but is unreliable for individual letters, vowel points and word stress. The new recordings still need a fluent listener's review.

### English

For new English narration, put these inputs **outside** the app directory. The hashes identify the files used for this build.

| Save as | Source | SHA-256 |
| --- | --- | --- |
| `kokoro.json` | [Configuration](https://huggingface.co/hexgrad/Kokoro-82M/resolve/main/config.json) | `5abb01e2403b072bf03d04fde160443e209d7a0dad49a423be15196b9b43c17f` |
| `kokoro.onnx` | [Full model](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX/resolve/main/onnx/model.onnx) | `8fbea51ea711f2af382e88c833d9e288c6dc82ce5e98421ea61c058ce21a34cb` |
| `af_heart.bin` | [Voice](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX/resolve/main/voices/af_heart.bin) | `d583ccff3cdca2f7fae535cb998ac07e9fcb90f09737b9a41fa2734ec44a8f0b` |

```sh
python -m pip install numpy==2.4.2 onnxruntime==1.24.2 soundfile==0.14.0 phonemizer-fork==3.3.2 espeakng-loader==0.2.4
python tools/narration.py /path/to/kokoro-files
```

The generator reads vocabulary and passages from [Curriculum.kt](../shared/src/commonMain/kotlin/dev/littlegrove/learn/Curriculum.kt) and math stories from [NumberStories.kt](../shared/src/commonMain/kotlin/dev/littlegrove/learn/NumberStories.kt). It skips existing audio. To revise a line, move the corresponding old `.ogg` out of the assets folder, regenerate and listen to the result. When adding a story, check its full reading, question and the individual words. Run `./gradlew testDebugUnitTest` and the asset checks after changing content. File and decoding checks cannot determine whether a pronunciation is correct.

#### Words for sounding out

A child who is blending needs to hear exactly where a word starts and ends. At the slower speed used before this version, Kokoro put 60–90 ms of humming in front of many single words, so *sun* sounded like “a sun”. It also let go of a final /p/ or /b/ loudly enough to make *cup* sound like “cuppy”.

- **Words and letter names** are now rendered at natural speed with the voice style for very short text. A few use another take, listed in `takes`. `soften_ending` limits the puff of air after a final stop.
- **Stretched words** come from those recordings. Slowing the model itself brings back the hum. `stretch` repeats short pieces of each steady sound, up to about 0.4 seconds, and leaves the bursts in /p/, /t/ and /k/ alone so they don't turn into “puh”.
- **sh, ch and th** are cut before the vowel begins. A longer hiss is built for *sh* and *th* from the same recording.

Whisper large-v3-turbo transcribed 84 of the earlier word recordings. It wrote down exactly the intended word for 41, and added another word to 23. For the new set of 223 words, letter names, stretched words, prompts and stories, 187 transcripts matched exactly. Most of the rest were letter names written as letters or words spelled another way, such as *dug* and “Doug”. Recordings that can still be misheard include *chick* (“check”), *ant* (“and”) and the stretched *nut* (“not”). A recognizer guesses from context and can't judge a sound on its own. Please listen to these with a child.
