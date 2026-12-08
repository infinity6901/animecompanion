#!/usr/bin/env bash
set -u

APK="${1:?apk path required}"
OUT_DIR="${2:-device-out}"
CYCLES="${3:-5}"
PKG="com.infinity.animecompanion"
ACTIVITY="com.infinity.animecompanion/.MainActivity"

mkdir -p "$OUT_DIR/ci-logs" "$OUT_DIR/ci-status"
LOG="$OUT_DIR/ci-logs/device-tests.log"
exec > >(tee -a "$LOG") 2>&1

# local ci helpers (self-contained so artifact paths are stable)
CI_STATUS_DIR="$OUT_DIR/ci-status"
CI_LOG_DIR="$OUT_DIR/ci-logs"

ci_record() {
  local id="$1" status="$2" desc="$3" rc="${4:-0}"
  printf '%s\t%s\t%s\t%s\n' "$id" "$status" "$rc" "$desc" > "$CI_STATUS_DIR/${id}.tsv"
  echo "[${status}] ${id}: ${desc}"
}
ci_step() {
  local id="$1"; shift
  local desc="$1"; shift
  local log="$CI_LOG_DIR/${id}.log"
  echo "::group::${desc}"
  set +e
  "$@" 2>&1 | tee "$log"
  local rc=${PIPESTATUS[0]}
  set +e
  echo "::endgroup::"
  if [ "$rc" -ne 0 ]; then
    ci_record "$id" FAIL "$desc (exit $rc)" "$rc"
    return 0
  fi
  ci_record "$id" PASS "$desc" 0
  return 0
}

echo "== Device test start =="
echo "APK: $APK"
echo "Cycles: $CYCLES"

adb wait-for-device
adb devices
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true

adb logcat -c || true
adb logcat -v time > "$OUT_DIR/felicity-logcat.txt" 2>&1 &
LOGCAT_PID=$!

cleanup() {
  echo "== Collecting final state =="
  adb shell screencap -p /sdcard/final-screen.png >/dev/null 2>&1 || true
  adb pull /sdcard/final-screen.png "$OUT_DIR/final-screen.png" >/dev/null 2>&1 || true
  adb logcat -d -v time > "$OUT_DIR/logcat-crash.txt" 2>&1 || true
  kill "$LOGCAT_PID" >/dev/null 2>&1 || true
}
trap cleanup EXIT

ci_step device-install "Install debug APK" adb install -r "$APK"

ci_step device-launch "Cold launch MainActivity" bash -c "adb shell am force-stop '$PKG' || true; adb shell am start -W -n '$ACTIVITY' && sleep 3"

set +e
PID=$(adb shell pidof "$PKG" | tr -d '\r')
set +e
if [ -n "$PID" ]; then
  ci_record device-process "PASS" "App process is running (pid $PID)" 0
else
  ci_record device-process "FAIL" "App process not running after launch" 1
fi

BG_OK=1
for i in $(seq 1 "$CYCLES"); do
  echo "-- background/foreground cycle $i/$CYCLES --"
  adb shell input keyevent 3 || BG_OK=0
  sleep 2
  adb shell am start -W -n "$ACTIVITY" || BG_OK=0
  sleep 2
done
if [ "$BG_OK" -eq 1 ]; then ci_record device-background "PASS" "Background/foreground cycles ($CYCLES)" 0; else ci_record device-background "FAIL" "Background/foreground cycles had errors" 1; fi

ROT_OK=1
adb shell content insert --uri content://settings/system --bind name:s:accelerometer_rotation --bind value:i:0 || true
for i in $(seq 1 "$CYCLES"); do
  adb shell content insert --uri content://settings/system --bind name:s:user_rotation --bind value:i:1 || ROT_OK=0
  sleep 1
  adb shell content insert --uri content://settings/system --bind name:s:user_rotation --bind value:i:0 || ROT_OK=0
  sleep 1
done
if [ "$ROT_OK" -eq 1 ]; then ci_record device-rotation "PASS" "Rotation cycles ($CYCLES)" 0; else ci_record device-rotation "FAIL" "Rotation cycles had errors" 1; fi

LOCK_OK=1
for i in $(seq 1 "$CYCLES"); do
  adb shell input keyevent 223 || LOCK_OK=0
  sleep 1
  adb shell input keyevent 224 || LOCK_OK=0
  sleep 1
  adb shell wm dismiss-keyguard || true
  adb shell input keyevent 82 || true
  sleep 1
  adb shell am start -W -n "$ACTIVITY" || LOCK_OK=0
  sleep 1
done
if [ "$LOCK_OK" -eq 1 ]; then ci_record device-lock "PASS" "Lock/unlock cycles ($CYCLES)" 0; else ci_record device-lock "FAIL" "Lock/unlock cycles had errors" 1; fi

adb shell am force-stop "$PKG" || true
sleep 1
adb shell am start -W -n "$ACTIVITY" || true
sleep 3
PID2=$(adb shell pidof "$PKG" | tr -d '\r' || true)
if [ -n "$PID2" ]; then ci_record device-restart "PASS" "Process restart launch succeeded (pid $PID2)" 0; else ci_record device-restart "FAIL" "App did not relaunch after force-stop" 1; fi

ci_step device-monkey "Monkey smoke (150 events)" adb shell monkey -p "$PKG" -s 12345 --throttle 100 --pct-syskeys 0 -v 150

sleep 2
adb logcat -d -v time > "$OUT_DIR/logcat-crash.txt" 2>&1 || true
CRASHES=$(grep -E "FATAL EXCEPTION|ANR in ${PKG}|has died: .*${PKG}" "$OUT_DIR/logcat-crash.txt" || true)
if [ -n "$CRASHES" ]; then
  echo "Crash/ANR evidence:"
  echo "$CRASHES" | tail -100
  ci_record device-crash-scan "FAIL" "Crash/ANR markers found for ${PKG}" 1
else
  ci_record device-crash-scan "PASS" "No crash/ANR markers found for ${PKG}" 0
fi

echo "== Device test end =="
