#!/bin/bash
set -euo pipefail
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm clear org.watchtower.alert
# Smoke tests exercise local controls and fixtures, without relying on external connectivity.
adb shell svc wifi disable
adb shell svc data disable
adb shell run-as org.watchtower.alert mkdir -p files
python3 tests/preview_feeds.py
adb shell am instrument -w org.watchtower.alert.test/org.watchtower.alert.ReleaseSmoke | tee /tmp/watchtower-smoke.log
grep -q WATCHTOWER_RELEASE_SMOKE_PASS /tmp/watchtower-smoke.log
! grep -q WATCHTOWER_RELEASE_SMOKE_FAIL /tmp/watchtower-smoke.log

mkdir -p build/previews
for screen in home map regional intel reports news settings manual water-guide; do
  adb exec-out run-as org.watchtower.alert cat "files/preview-$screen.png" > "build/previews/$screen.png"
  test -s "build/previews/$screen.png"
done
python3 - <<'PY'
from PIL import Image
from pathlib import Path
for p in Path("build/previews").glob("*.png"):
    with Image.open(p) as im:
        im.verify()
    with Image.open(p) as im:
        assert im.width >= 320 and im.height >= 480, p
        assert len(im.convert("RGB").getcolors(1000000) or []) > 100, f"Blank/invalid screenshot: {p}"
PY
