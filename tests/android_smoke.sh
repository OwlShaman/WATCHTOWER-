#!/bin/bash
set -euo pipefail
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm clear org.watchtower.alert
# Smoke tests exercise local controls and fixtures, without relying on external connectivity.
adb shell svc wifi disable
adb shell svc data disable
adb shell am instrument -w org.watchtower.alert.test/org.watchtower.alert.ReleaseSmoke | tee /tmp/watchtower-smoke.log
grep -q WATCHTOWER_RELEASE_SMOKE_PASS /tmp/watchtower-smoke.log
! grep -q WATCHTOWER_RELEASE_SMOKE_FAIL /tmp/watchtower-smoke.log
