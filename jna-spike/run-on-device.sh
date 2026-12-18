#!/bin/bash
#
# Runs the JNA spike on the device or emulator adb is connected to.
#
#   ./jna-spike/run-on-device.sh         checks and benchmark, release build (R8)
#   ./jna-spike/run-on-device.sh --ci    instrumented checks (debug), then the
#                                        release build's checks, no benchmark
#
# Output is printed and saved in jna-spike/app/build/spike-*.txt. While
# nabto-client-sdk is private, the build needs GH_TOKEN (GH_TOKEN=$(gh auth token)).

set -euo pipefail

cd "$(dirname "$0")/.."
OUT=jna-spike/app/build
PKG=com.nabto.edge.client.jnaspike.app
MODE=${1:-}

mkdir -p "$OUT"

run_release() {
    local benchmark=$1
    local log=$2
    local timeout=$3
    adb install -r "$OUT/outputs/apk/release/app-release.apk"
    adb shell am force-stop "$PKG"
    adb logcat -c
    # Stream the log to a file from the start: on a busy phone the log buffer
    # wraps during the benchmark, and a dump at the end loses the first lines.
    local raw="$log.raw"
    adb logcat -s JnaSpike:I > "$raw" &
    local logcat_pid=$!
    adb shell am start -n "$PKG/.MainActivity" --ez benchmark "$benchmark"
    local done_line="JNA-SPIKE RESULT"
    if [ "$benchmark" = "true" ]; then
        done_line="BENCH (done|failed)"
    fi
    local waited=0
    until grep -Eq "$done_line" "$raw"; do
        sleep 5
        waited=$((waited + 5))
        if ! adb shell pidof "$PKG" > /dev/null; then
            echo "The app process died; native crash, if any, in $OUT/crash.txt"
            adb logcat -d -b crash > "$OUT/crash.txt"
            break
        fi
        if [ "$waited" -ge "$timeout" ]; then
            echo "Timed out after ${timeout}s"
            break
        fi
    done
    sleep 1
    kill "$logcat_pid" 2> /dev/null || true
    wait "$logcat_pid" 2> /dev/null || true
    grep JnaSpike "$raw" | sed 's/^.*JnaSpike *: //' | tee "$log"
    grep -q "JNA-SPIKE RESULT: PASS" "$log"
}

if [ "$MODE" = "--ci" ]; then
    adb logcat -c
    status=0
    ./gradlew --console=plain -PjnaSpike=true :jna-spike:app:connectedDebugAndroidTest \
        -Pandroid.testInstrumentationRunnerArguments.class=$PKG.SpikeTest#checks || status=$?
    adb logcat -d -s JnaSpike:I | sed 's/^.*JnaSpike *: //' | tee "$OUT/spike-debug.txt"
    run_release false "$OUT/spike-release.txt" 300 || status=1
    exit $status
fi

./gradlew --console=plain -PjnaSpike=true :jna-spike:app:assembleRelease
adb shell getprop ro.product.model
run_release true "$OUT/spike-device.txt" 1200
