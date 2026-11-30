#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
resolution=${1:-1080p}
serial=${ANDROID_SERIAL:-emulator-5554}
[[ "$serial" == emulator-* ]] || { echo "Only a disposable emulator is allowed"; exit 1; }
boot_qemu=$(adb -s "$serial" shell getprop ro.boot.qemu | tr -d '\r')
kernel_qemu=$(adb -s "$serial" shell getprop ro.kernel.qemu | tr -d '\r')
[[ "$boot_qemu" == 1 || "$kernel_qemu" == 1 ]] || { echo "Emulator identity could not be verified"; exit 1; }
case "$resolution" in
  1080p) adb -s "$serial" shell wm size 1920x1080; adb -s "$serial" shell wm density 320 ;;
  720p) adb -s "$serial" shell wm size 1280x720; adb -s "$serial" shell wm density 213 ;;
  *) echo "Expected 1080p or 720p"; exit 1 ;;
esac
bash ./gradlew --no-daemon connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.enigma.aminlivetv.CinematicNavigationTest \
  -Pandroid.testInstrumentationRunnerArguments.capturePrefix="$resolution"
mkdir -p app/build/outputs/cinematic-checks
adb -s "$serial" pull /sdcard/Android/data/com.enigma.aminlivetv.qa/files/cinematic-checks app/build/outputs/cinematic-checks/
