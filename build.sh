#!/bin/sh
set -eu
# Local Gradle debug build: separate package, never install/sign the stable identity with a test key.
cd "$(dirname "$0")"
exec ./gradlew :app-android:assembleDebug "$@"
