# JNA spike (phase 0)

Phase 0 of the design "Android wrapper on JNA": does JNA, calling the released
`libnabto_client.so` directly, work on Android, and is it fast enough? This
directory is throwaway; phase 1 starts from the code in `core`.

Nothing here changes `library` or the published artifacts.

## Layout

- `core/` is a plain Java module:
  - `impl/jna/NabtoNative`: JNA direct mapping of the C functions the spike needs.
  - `impl/jna/NativeConstants`: error codes read from the library's data symbols.
  - `impl/runtime/`: `ClientHandle`, `NativeOp`, `Dispatcher`, `NativeLog` and `NativeResource`, the lifetime rules of the SDK's C++ wrapper ported to Java.
  - `jnaspike/`: a thin API over the runtime (client, connection, CoAP, stream), standing in for the `impl` classes.
  - Host tests that run on the JVM against the release's `linux-x86_64` library.
- `app/` is an Android app with the on-device checks (`SpikeChecks`) and a benchmark (`Benchmark`) against the published 3.3.0 (SWIG/JNI). The release build uses R8 with `app/proguard-rules.pro`, the candidate consumer rules.
- `run-on-device.sh` runs the app on whatever device adb is connected to.
- `.github/workflows/jna-spike.yml` runs the host tests and an x86_64 emulator in CI.

The SDK comes from the v5.16.1 release, pinned by SHA-256 in `NabtoConfig.kt`
and downloaded by the root task `clientSdkRelease`. While nabto-client-sdk is
private, the download needs a token:

```
export GH_TOKEN=$(gh auth token)
```

## Running

```
./gradlew -PjnaSpike=true :jna-spike:core:test   # host tests; needs internet for the remote devices
./jna-spike/run-on-device.sh                     # device: checks + benchmark, release build (R8)
./jna-spike/run-on-device.sh --ci                # device or emulator: checks only, debug and release
```

The results are printed and saved in `jna-spike/app/build/spike-*.txt`.

## What to run on a real phone

The benchmark is only meaningful on a real arm64 phone, and the Wi-Fi binding
check only on one with Wi-Fi. On one phone:

1. Connect it with USB debugging enabled, and make sure it is on Wi-Fi.
2. Run `./jna-spike/run-on-device.sh`. It takes a few minutes.
3. Copy `jna-spike/app/build/spike-device.txt` into the results below.

Run it twice, to see how much the numbers vary between runs.

The spike modules are only part of the build with `-PjnaSpike=true`, so the
main build and CI are unchanged.

## Findings so far

- Host tests (17) pass against the v5.16.1 Linux library: bindings, error codes
  read from data symbols, `char**` out parameters, logs with module, connect/CoAP/stream
  against the shared remote devices, and the lifetime rules (close in any order,
  close from a callback, blocking call in a callback returns `COULD_BLOCK`, ops
  started after stop).
- The GC stress test catches the bug it is there for: passing a new callback
  object per call instead of the static one crashes the JVM with SIGSEGV.
- The release APK builds with R8. `app/proguard-rules.pro` keeps `com.sun.jna.**`,
  the native methods of `NabtoNative` and the callback classes; R8 renamed
  everything else.
- 16 KB alignment: `zipalign -c -P 16` passes, and the 64-bit `libnabto_client.so`
  and `libjnidispatch.so` have 0x4000 LOAD alignment.
- The JNA AAR also ships `libjnidispatch.so` for armeabi, mips and mips64 (about
  400 kB). Apps get these unless they filter ABIs; phase 3 should decide whether
  the library repackages JNA's native library for the four ABIs only.
- The 3.3.0 library and the JNA layer load side by side in one process, so the
  benchmark compares them in the same app run.

## Go / no-go criteria (proposed)

- Go: every check passes in the release (R8) build, with no native crash; CoAP
  round trips are within noise of 3.3.0; stream throughput is at least ~90% of 3.3.0.
- Go, with work in phase 1: everything works, but stream throughput is clearly
  lower. Fix the hot path (direct buffers, fewer copies).
- No-go: JNA cannot load or keep callbacks working on ART, or there are
  unexplained native crashes.

## Results

| Where | Checks | Notes |
|---|---|---|
| Linux host, JDK 21, 2026-12-17 | 17/17 host tests pass, 3 runs | Includes CoAP and a 100 kB stream echo against the shared remote devices |
| Emulator, API 34 x86_64 (CI), 2026-12-17 | 11/11 checks pass in the debug build (instrumented) and the release build (R8) | Wi-Fi binding ran on the emulator's Wi-Fi network. [Run](https://github.com/nabto/edge-client-android/actions/runs/50008358685) |
| Real arm64 phone: moto g75 5G, Android 16, 2026-12-18 | 11/11 checks pass in the release build (R8), 3 runs | Wi-Fi binding ran on the phone's Wi-Fi network, with mobile data also up |

### Benchmark on a real phone

moto g75 5G (arm64-v8a), Android 16, release build (R8), phone on Wi-Fi.
The CoAP and stream devices are the shared remote devices, so both go through
the internet.

| | Run 1 | Run 2 | Run 3 |
|---|---|---|---|
| `version()` call, median | jni 0.10 µs, jna 0.71 µs | jni 0.11 µs, jna 0.69 µs | jni 0.10 µs, jna 0.69 µs |
| JNA int-only call (`future_error_code` on an unresolved future) | 5.80 µs | 5.66 µs | 5.68 µs |
| CoAP round trip, median/p90 (100 each) | jni 35.6/38.0 ms, jna 37.1/39.6 ms | jni 37.2/40.2 ms, jna 35.3/38.4 ms | jni 36.1/39.3 ms, jna 34.6/38.1 ms |
| Stream echo 4 MB in 16 kB chunks, MB/s per round | jni 0.41/0.40/0.40, jna 0.39/0.38/0.40 | jni 0.36/0.40/0.38, jna 0.40/0.41/0.40 | jni 0.29/0.27/0.41, jna 0.31/0.33/0.34 |

Reading:

- JNA adds about 0.6 µs to a call that returns a string, about 7x JNI, which
  is far below anything a CoAP request or a stream operation costs.
- CoAP round trips are within noise of 3.3.0: JNA is slower in one run and
  faster in two.
- Stream throughput is within noise of 3.3.0, but the benchmark is bound by
  the network: every 16 kB chunk waits for an echo from the remote device
  (about 40 ms), so it says little about the JNA hot path. A pipelined or
  local stream benchmark would; `local_test_device` has no stream echo.
- The int-only call costs 5.7 µs, 8x the string-returning call, because of
  the SDK, not JNA. Explained in phase 1: from C on a Linux host,
  `nabto_client_future_error_code` costs 2.0–2.6 µs and `nabto_client_version`
  2 ns. Every SDK function that takes a client object creates an
  `ApiCallLogger` with a `std::vector` of arguments (`src/api/api_future.cpp`),
  whatever the log level; `version()` takes no client and skips it. 3.3.0 pays
  the same cost through JNI.

Phase 1 changed the stream benchmark, so the next phone run measures the
stream hot path despite the network: besides lockstep echo it runs a pipelined
echo (a writer thread writes everything while the reader reads the echo, so the
round trip no longer sets the pace), and for both it reports the process CPU
time per MB. The network sets the throughput; the CPU each wrapper spends per
MB is its own cost.

### Verdict

Go, by the criteria above: every check passes in the R8 build with no native
crash, CoAP round trips are within noise of 3.3.0, and stream throughput is
not below 90% of 3.3.0. The stream criterion is met on a network-bound
benchmark only; phase 1 should measure the stream hot path without the network.

### Found on the phone

- The published 3.3.0 fails under R8 when the app has no keep rules: creating
  a client throws `NoSuchMethodError` for `SwigDirector_Logger_log`, which its
  SWIG native code calls by name. Its AAR ships no consumer rules, so every app
  that minifies 3.3.0 must already keep `com.nabto.edge.client.swig.**`. The
  spike app does that for the baseline only.
- The first benchmark run crashed with SIGSEGV in `nabto_client_future_error_code`:
  the benchmark passed NULL. That was a bug in the benchmark, not in JNA; it now
  uses a valid future.
- `run-on-device.sh` now streams logcat to a file from the start (the phone's
  log buffer wrapped during the benchmark and lost the first lines of a dump),
  and stops with the crash buffer in `app/build/crash.txt` if the app dies.
