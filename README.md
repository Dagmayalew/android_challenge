# Android Challenge — Greeter

An Android app that calls the `Greeter.SayHello` gRPC service and shows the greeting on screen.

Built with MVVM: `MainActivity` renders state and forwards input, `GreetingViewModel` owns the
state, and a `GreeterRepository` behind an interface does the networking.

## Running it

1. Use JDK 17–21 for Gradle.
2. Start the server: `./gradlew :server:run` (plaintext, port 50051).
3. Run `app` on an emulator. It reaches the host at `10.0.2.2:50051`.

Host and port come from `BuildConfig` (`GRPC_HOST` / `GRPC_PORT`, set in `app/build.gradle`), so
pointing at a different server is a build-config change rather than a code change.

## Architecture

```
MainActivity          observes UiState, renders views, forwards clicks
      │
GreetingViewModel     validates input, guards concurrent calls, owns LiveData<UiState>
      │
GreeterRepository     interface — the networking boundary
      │
GrpcGreeterRepository gRPC call, deadline, Status → GreetingError translation
```

### Why the repository is an interface

`GreeterRepository` mentions no gRPC types — only `String`, `GreetingCallback` and
`GreetingError`. Three consequences:

- **The ViewModel never imports `io.grpc`.** Networking is an implementation detail; swapping
  gRPC for something else would not change the ViewModel.
- **The ViewModel is testable without a server.** Its tests run on the JVM in about a second
  against a hand-written fake.
- **Errors are translated at the boundary.** gRPC status codes become domain errors inside
  `GrpcGreeterRepository`, so nothing above it needs to know what `UNAVAILABLE` means.

### State modelling

The screen is driven by a single `LiveData<UiState>` rather than separate `loading` / `greeting` /
`error` streams. Separate streams can contradict each other — a spinner left running under an
error, or a stale greeting beneath a new request. With one state object, `MainActivity.render()`
sets *every* affected view on *every* emission, so no inconsistent combination is reachable.

`UiState` has a private constructor and four factories (`idle`, `loading`, `success`, `error`),
which makes invalid states such as "success with an error and no greeting" impossible to build.

### Errors carry resource IDs, not strings

`GreetingError` holds a `@StringRes int` rather than message text. Resolving text needs a
`Context`, and a `Context` in a ViewModel leaks the Activity and breaks JVM testing. The Activity
resolves the ID at render time, so the ViewModel stays plain Java and translations still work.

## Cases handled

| Case | Behaviour |
|---|---|
| Server not running (`UNAVAILABLE`) | "Can't reach the server…" + Retry |
| Server hangs (`DEADLINE_EXCEEDED`) | 5s client deadline, then "The server took too long…" + Retry |
| Server-side failure (`INTERNAL`, etc.) | Generic message; no status code reaches the user |
| Any unmapped status code | Falls back to the generic message — cannot crash |
| Empty or whitespace-only name | Rejected before any network call; no Retry, since retrying cannot help |
| Repeated taps while loading | Ignored in the ViewModel, and the button is disabled |
| Rotation mid-request | State lives in the ViewModel, so the in-flight request and the result survive |
| Leaving the screen | `onCleared()` shuts the channel down, releasing its threads |
| Edge-to-edge (targetSdk 35) | Window insets applied so content clears the system bars and keyboard |

Two details worth noting:

- **The deadline is applied per call**, not on a stored stub. gRPC stubs are immutable and
  `withDeadlineAfter` starts counting immediately, so a stub built once in the constructor would
  make every call fail after the first five seconds of the screen's life.
- **The gRPC channel is created lazily in the ViewModel factory.** `onCreate` runs again on every
  configuration change, so building it there directly would leak one channel per rotation.

## Tests

```bash
./gradlew :app:testDebugUnitTest          # 13 tests, JVM, no emulator
./gradlew :app:connectedDebugAndroidTest  # 4 tests, needs an emulator
```

**`GreetingViewModelTest`** (9) — runs against a fake repository that records how it was called,
so behaviour is proven rather than asserted: three taps while loading produce exactly one call,
a blank name produces zero calls, the name is trimmed before being sent, retry resends the last
name, and clearing the ViewModel shuts the repository down.

**`GrpcGreeterRepositoryMappingTest`** (4) — the status-code translation, including an unmapped
code and a non-gRPC throwable, both of which must fall back to `UNKNOWN`.

**`GrpcGreeterRepositoryTest`** (4) — the real repository against a real gRPC server running
in-process, with no socket and no external server. Separate fake services cover a normal reply,
`UNAVAILABLE`, `INTERNAL`, and a server that accepts the call and never answers — which is the
only way to prove the client-side deadline actually fires.

Fakes are hand-written rather than mocked. They are short, and a reader can see exactly what they
do without decoding mocking syntax.

## What I would do next

- **TLS instead of plaintext.** `usePlaintext()` and `usesCleartextTraffic` are acceptable for a
  local challenge server, but production needs transport security.
- **Dependency injection.** The channel is currently constructed in `MainActivity`. With more than
  one screen, Hilt would own it as an application-scoped singleton instead.
- **Retry with backoff** for transient `UNAVAILABLE`, rather than relying on the user to tap.
- **`values-night/themes.xml`** to set `windowLightStatusBar` correctly in dark mode; right now the
  status bar icons can be low-contrast in light mode.
- **A UI test** with Espresso covering the render paths end to end. The current instrumented test
  covers the networking layer; the Activity's rendering is verified manually.
