#!/bin/sh
set -eu
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
test_log=$(mktemp)
trap 'rm -f "$test_log"' EXIT
adb shell am instrument -w dev.retro.xperiashade.test/dev.retro.xperiashade.SmokeInstrumentation > "$test_log"
cat "$test_log"
grep -q '^PASS:' "$test_log"
