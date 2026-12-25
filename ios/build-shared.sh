#!/bin/sh
set -eu
cd "$SRCROOT/.."
export PATH="/opt/homebrew/bin:/usr/local/bin:$PATH"
if [ -z "${JAVA_HOME:-}" ]; then
    for jdk in /opt/homebrew/opt/openjdk@17 /usr/local/opt/openjdk@17; do
        if [ -d "$jdk" ]; then
            export JAVA_HOME="$jdk/libexec/openjdk.jdk/Contents/Home"
            break
        fi
    done
fi
./gradlew :shared:embedAndSignAppleFrameworkForXcode
python3 ios/prepare_media.py "$TARGET_BUILD_DIR/$UNLOCALIZED_RESOURCES_FOLDER_PATH"
