#!/usr/bin/env bash
set -euo pipefail
mkdir -p settings-qa
a(){ adb -s emulator-5554 "$@"; }
[[ "$(a emu avd name | head -n1 | tr -d '\r')" == mouvlc-offline-settings-ci ]]
[[ "$(a shell getprop ro.kernel.qemu | tr -d '\r')" == 1 || "$(a shell getprop ro.boot.qemu | tr -d '\r')" == 1 ]]
a shell input keyevent 82
a shell wm dismiss-keyguard || true
# Disable emulator networking before app installation/launch. No live Transitous, OSM, GTFS or other requests.
a shell cmd connectivity airplane-mode enable
a shell svc wifi disable
a shell svc data disable
[[ "$(a shell settings get global airplane_mode_on | tr -d '\r')" == 1 ]]
a install app-android/build/outputs/apk/debug/app-android-debug.apk
a shell am start -W -n es.koalasan.mouvlc.debug/com.buddyapps.appandroid.MainActivity
python3 scripts/settings-offline-qa.py
a install app-android/build/outputs/apk/androidTest/debug/app-android-debug-androidTest.apk
a shell am instrument -w es.koalasan.mouvlc.debug.test/com.buddyapps.appandroid.SettingsSmokeInstrumentation | tee settings-qa/instrumentation.txt
grep -F 'PASS offer, bytes/percent, verify, rejected/retry, install confirmation, bounded privacy-safe crash summaries' settings-qa/instrumentation.txt
