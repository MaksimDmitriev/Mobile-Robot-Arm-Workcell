# Shared robot client

Kotlin Multiplatform library used by the Android app and intended for the native
Swift iOS app. It contains robot models, input validation, and the Ktor JSON client.
The UI, Android preferences, Dagger, and crash reporting remain in `app/`.

## Targets and dependencies

- `commonMain`: API requests, typed kotlinx.serialization payloads, models, validation.
- `androidJvmMain`: one OkHttp factory source directory compiled by both `androidMain`
  and `jvmMain`; it is not a separate Kotlin source set.
- `androidMain`: Ktor OkHttp engine, consumed by `app/`.
- `iosMain`: Ktor Darwin engine (Apple URLSession).
- `jvmMain`: OkHttp engine for the existing JVM `contracts/` consumer and host tests.
- `commonTest`: portable validation and MockEngine networking tests.

`contracts/` re-exports the moved models/interfaces with `api(project(":shared"))`.
The dependency direction is `app -> contracts -> shared`. The app receives the
shared client and validation transitively, without a direct dependency on `shared/`.

Ktor 3.3.0 and serialization 1.9.0 are pinned to the existing Kotlin 2.2.10
toolchain. Upgrade the compiler and these libraries together, checking Native
compatibility as well as Android.

## Android

Dagger provides one application-scoped `RobotJointDataSourceImpl`. It owns one
HTTP client, uses the configured robot host/port on each call, and preserves
command-then-readback behavior. HTTP/JSON failures remain IOExceptions on Android.
Requests have ten-second timeouts, redirects are disabled, and OkHttp automatic
connection retries are disabled to avoid repeating a possibly delivered command.
Coroutine cancellation propagates without being converted into a robot error.

## iOS framework

Build on macOS with Xcode selected:

```sh
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
./gradlew :shared:linkDebugFrameworkIosArm64
```

These produce static `RobotShared.framework` bundles under
`shared/build/bin/<target>/debugFramework/`. The targets support Apple Silicon
simulators and physical iPhones/iPads. An iOS application is not created here;
it can keep its UI in Swift/SwiftUI and import this framework. Retain one client
for the app/session and call `close()` when disposing it. The suspending API
declares IOExceptions for Swift error propagation.

The future iOS app must configure local-network access and App Transport Security
for the robot's local HTTP endpoint. Framework integration, permission text, and
device-level networking must be validated in that app.

For example, inside a Swift async function:

```swift
import RobotShared

let client = RobotJointDataSourceImpl()
defer { client.close() }
let settings = RobotConnectionSettings(ipAddress: "192.168.149.1", port: 8000)
let angles = try await client.readJointAngles(settings: settings)
```

## Verification

Run Gradle with JDK 17, matching CI. The existing Detekt version does not support
running under Java 25 (which some Android Studio installations bundle).

```sh
./gradlew :shared:jvmTest
./gradlew :shared:iosSimulatorArm64Test  # macOS with a simulator runtime installed
./gradlew regularBuild                # includes shared JVM tests
```

## XYZ command

`setEndEffectorPosition(settings, EndEffectorPosition(x, y, z))` sends
`POST /end-effector/position` with a flat JSON body, in centimetres:

```json
{"x": -5.5, "y": 0.0, "z": 18.25}
```

All three values must be finite numbers. Positive, negative, and zero values
are accepted without arbitrary workspace bounds; robot IK checks reachability.
An unreachable coordinate is returned as an HTTP 422 error without retrying.
The attached robot server calls `MasterPiKinematics.move_to`, matching the
dashboard `KinematicsArm.move_to` pitch defaults (-90, -90, 0), with a
three-second movement duration and the existing shared controller board.

After XYZ acknowledgment, `COMMAND_READBACK_DELAY_MILLIS` waits six seconds in
`commonMain` before reading actual joint angles. This behavior applies to Android
and future iOS callers. Android shows X (cm), Y (cm), Z (cm) in a column below
the joint controls, with a Send position to robot button. Typing does not send
requests. The existing busy state excludes overlapping movement commands.
