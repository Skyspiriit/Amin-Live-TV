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
if [[ "${P1A_PREBUILT_APKS:-0}" == 1 ]]; then
  node scripts/verify-tv-packages.cjs .ci-packages
  app_apk=.ci-packages/app.apk
  test_apk=.ci-packages/tests.apk
else
  bash ./gradlew --no-daemon assembleDebug assembleDebugAndroidTest
  app_apk=app/build/outputs/apk/debug/app-debug.apk
  test_apk=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
fi
adb -s "$serial" install -r --user 0 "$app_apk"
adb -s "$serial" install -r --user 0 "$test_apk"
output="app/build/outputs/cinematic-checks/$resolution"
mkdir -p "$output"
# Keep the QA app installed until evidence is collected. Screenshots live in its internal test
# directory, exported through its own debuggable UID; Android 11 restricts shell access to external files.
adb -s "$serial" shell am instrument -w -r \
  -e class com.enigma.aminlivetv.CinematicNavigationTest,com.enigma.aminlivetv.P1aNavigationTest,com.enigma.aminlivetv.P1aPlayerTest,com.enigma.aminlivetv.GoldenVisualTest,com.enigma.aminlivetv.P1cCaptionUiTest,com.enigma.aminlivetv.CinemaPlayerTest,com.enigma.aminlivetv.P3aVisualTest,com.enigma.aminlivetv.P3aSeriesPlaybackTest,com.enigma.aminlivetv.P3aLiveChannelTest -e capturePrefix "$resolution" \
  com.enigma.aminlivetv.captions.qa.test/androidx.test.runner.AndroidJUnitRunner | tee "$output/instrumentation.log"
grep -q 'OK (28 tests)' "$output/instrumentation.log"
bash scripts/check-p3a-process-resume.sh "$resolution"
mkdir -p "$output/screenshots"
adb -s "$serial" exec-out run-as com.enigma.aminlivetv.captions.qa tar -C files -cf - cinematic-checks p1a-checks golden-checks p3a-checks \
  | tar -xf - -C "$output/screenshots"
