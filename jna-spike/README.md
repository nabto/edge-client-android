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
| Real arm64 phone | not run yet | |

Benchmark on a real phone: not run yet.
