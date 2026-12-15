#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."

: "${ANDROID_SERIAL:?Set ANDROID_SERIAL to an emulator}"
[[ "$ANDROID_SERIAL" == emulator-* ]] || { echo "This test erases the app's data, so it runs on an emulator only"; exit 1; }

APP=dev.tkuenneth.librarian.debug
RUNNER=$APP.test/androidx.test.runner.AndroidJUnitRunner
TEST=dev.tkuenneth.librarian.backup.BackupRoundTripTest
LOCAL=com.android.localtransport/.LocalTransport
CLOUD=com.google.android.gms/.backup.BackupTransportService
TRANSFER=com.google.android.gms/.backup.migrate.service.D2dTransport

./gradlew :app:assembleDebug :app:assembleDebugAndroidTest --console=plain

restore_transport() {
    adb shell settings delete secure backup_local_transport_parameters >/dev/null
    adb shell settings delete secure backup_enable_d2d_test_mode >/dev/null
    adb shell bmgr transport "$CLOUD" >/dev/null
    adb uninstall "$APP" >/dev/null || true
    adb uninstall "$APP.test" >/dev/null || true
}
trap restore_transport EXIT

install() {
    adb install -t app/build/outputs/apk/debug/app-debug.apk
    adb install -t -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
}

run() {
    local output
    output=$(adb shell am instrument -w "${@:2}" -e class "$TEST#$1" "$RUNNER")
    echo "$output"
    grep -q "OK (1 test)" <<<"$output"
}

round_trip() {
    echo "=== $1"
    adb uninstall "$APP" >/dev/null || true
    adb shell bmgr enable true
    adb shell bmgr transport "$2"
    adb shell bmgr init "$2"
    install
    run fill -e records "$3"
    local result
    result=$(adb shell bmgr backupnow "$APP" | grep -v "with progress")
    echo "$result"
    grep -q "Package $APP with result: Success" <<<"$result"
    adb uninstall "$APP"
    [[ "$2" != "$TRANSFER" ]] || adb shell bmgr transport "$CLOUD"
    install
    run check -e records "$3" -e allCoversFit "$4"
}

adb shell settings put secure backup_local_transport_parameters is_encrypted=true
round_trip "Cloud backup" "$LOCAL" 3 true
round_trip "Cloud backup with more covers than fit" "$LOCAL" 100 false
adb shell settings put secure backup_enable_d2d_test_mode 1
round_trip "Device transfer with more covers than fit in the cloud" "$TRANSFER" 100 true
echo "Backup and restore work"
