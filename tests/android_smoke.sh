#!/bin/bash
set -euo pipefail
# Run destructive smoke checks only on the disposable emulator.
case "$(adb get-serialno)" in emulator-*) ;; *) exit 1 ;; esac
adb shell wm size 1080x2424
adb shell wm density 420
sleep 2
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm clear org.watchtower.alert.reserve
# Smoke tests exercise local controls and fixtures, without relying on external connectivity.
adb shell svc wifi disable
adb shell svc data disable
adb shell run-as org.watchtower.alert.reserve mkdir -p files
python3 tests/preview_feeds.py
adb shell am instrument -w org.watchtower.alert.reserve.test/org.watchtower.alert.ReleaseSmoke | tee /tmp/watchtower-smoke.log
adb logcat -d -s PreviewFeeds:I | head -50 || true
grep -q WATCHTOWER_RELEASE_SMOKE_PASS /tmp/watchtower-smoke.log
! grep -q WATCHTOWER_RELEASE_SMOKE_FAIL /tmp/watchtower-smoke.log

mkdir -p build/previews
python3 tests/desktop_kit.py || echo "Reserve desktop test failed. Inspect before sharing laptop kit."
for screen in reserve kitchen garden route first-aid water-math scenario home populated tall map regional oregon intel reports wind smoke satellite fire-edge news bulletins settings manual water-guide; do
  adb exec-out run-as org.watchtower.alert.reserve cat "files/preview-$screen.png" > "build/previews/$screen.png"
  test -s "build/previews/$screen.png"
done
for name in flow0 flow1 sky0 sky1 sky2 sky3 sky4 sky5 sky6; do
  if adb shell run-as org.watchtower.alert.reserve test -s "files/preview-$name.png" ; then
    adb exec-out run-as org.watchtower.alert.reserve cat "files/preview-$name.png" > "build/previews/$name.png"
  fi
done
python3 - <<'PY'
from PIL import Image
from pathlib import Path
for p in Path("build/previews").glob("*.png"):
    with Image.open(p) as im:
        im.verify()
    with Image.open(p) as im:
        print("Preview size",p.name,im.size)
        assert im.width >= 320 and im.height >= 480, p
        assert len(im.convert("RGB").getcolors(1000000) or []) > 100, f"Blank/invalid screenshot: {p}"
PY
