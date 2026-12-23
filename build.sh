#!/bin/sh
set -eu
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH=$JAVA_HOME/bin:$PATH
bash ~/.agents/skills/android-app/build-apk.sh app-android
