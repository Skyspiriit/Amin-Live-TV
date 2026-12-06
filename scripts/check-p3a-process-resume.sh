#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
serial=${ANDROID_SERIAL:-emulator-5554}
[[ "$serial" == emulator-* ]] || exit 1
[[ $(adb -s "$serial" shell getprop ro.kernel.qemu | tr -d '\r') == 1 || $(adb -s "$serial" shell getprop ro.boot.qemu | tr -d '\r') == 1 ]] || exit 1
output="app/build/outputs/cinematic-checks/${1:-1080p}"
mkdir -p "$output"
runner=com.enigma.aminlivetv.captions.qa.test/androidx.test.runner.AndroidJUnitRunner
adb -s "$serial" shell am instrument -w -r -e class \
  'com.enigma.aminlivetv.P3aSeriesPlaybackTest#backStopPauseAndBackgroundKeepEpisodeAndAccuratePositionAcrossRecreation' "$runner" \
  | tee "$output/p3a-save-process.log"
grep -q 'OK (1 test)' "$output/p3a-save-process.log"
adb -s "$serial" shell am force-stop com.enigma.aminlivetv.captions.qa
adb -s "$serial" shell am instrument -w -r -e class com.enigma.aminlivetv.P3aProcessResumeTest "$runner" \
  | tee "$output/p3a-new-process.log"
grep -q 'OK (1 test)' "$output/p3a-new-process.log"
