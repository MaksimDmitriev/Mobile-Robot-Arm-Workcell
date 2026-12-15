# Shared robot client

Kotlin Multiplatform library used by the Android app and intended for the native
Swift iOS app. It contains robot models, input validation, the Ktor JSON client, and
the crash report format, storage and upload (`CrashReport`, `CrashReportStore`,
`CrashReportUploader`): one JSON file per crash, sent to the web dashboard's
`POST /api/crashes` in batches of up to 10 and deleted once the server accepts them.
See [dashboard telemetry over HTTPS](../README.md#dashboard-telemetry-over-https)
for Android endpoint and certificate trust settings.
Catching crashes and reading device and build details stay in each app. The UI, Android preferences, and Dagger remain in `app/`.
`RobotState` holds shared readback data. Android's `RobotControlUiState` contains
it as `readings` and adds UI operation status, without duplicating those fields.
The ViewModel passes the repository's `RobotState` directly into the UI state.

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
`RobotApiException` is an IOException subtype indicating that the robot answered
with an HTTP error or invalid response data. Transport IOExceptions remain
distinct, so Android can show a rejection without marking the robot disconnected.
`RobotCommandRejectedException` is its subtype for command responses with HTTP
400, 404, 409, or 422. These rejections preserve the last successful readings and
their revision. Controller failures, invalid acknowledgments, and failed readbacks
retain the existing behavior of clearing readings because the movement outcome
may be uncertain. A failed readback after a successful acknowledgment is never
treated as a rejected command.

Android treats operational errors as transient snackbar messages. Local validation
preserves the previous connection status; a robot response establishes reachability;
a network failure marks it disconnected. Pending messages are retained until
dismissed, with lifecycle-aware delivery and distinct IDs for repeated errors.
Cancellation restores the previous status without producing an error message.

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

Pass the app's localized readback-failure message when creating the client. For
example, inside a Swift async function, with `robot_readback_failed` defined in
the app's string resources:

```swift
import Foundation
import RobotShared

let client = RobotJointDataSourceImpl(
    readbackFailedMessage: NSLocalizedString("robot_readback_failed", comment: "Readback failure after a command")
)
defer { client.close() }
let settings = RobotConnectionSettings(ipAddress: "192.168.149.1", port: 8000)
let state = try await client.readRobotState(settings: settings)
```

## Verification

Run Gradle with JDK 17, matching CI. The existing Detekt version does not support
running under Java 25 (which some Android Studio installations bundle).

```sh
./gradlew :shared:jvmTest
./gradlew :shared:iosSimulatorArm64Test  # macOS with a simulator runtime installed
./gradlew regularBuild                # includes shared JVM tests
```

## Combined robot state

`readRobotState(settings)` sends one `GET /state` and returns a `RobotState`
containing all five joint angles in degrees and end-effector XYZ in centimetres:

```json
{
  "joints": {"J1":0.0,"J3":12.51,"J4":0.0,"J5":0.0,"J6":0.0},
  "end_effector_position": {"x":0.0,"y":6.0,"z":18.0}
}
```

The robot reads each of the five servo channels exactly once under the controller
lock. It derives both angles and XYZ from those PWM readings, using forward
kinematics for servos 3–6. The response has no diagnostic PWM, source, or units
fields. A missing reading or unavailable/invalid kinematics fails the entire
request with 503; partial state is never returned.

The client requires all five finite angles and all three finite coordinates.
The old flat `/state` response, separate `GET /end-effector/position`, and separate
mobile `readJointAngles` / `readEndEffectorPosition` methods are removed.

## Joint angle commands and readback

`setJointAngles(settings, mapOf("J1" to 12.5f, "J3" to 23.5f))` sends:

```http
POST /joints/angles
Content-Type: application/json

{"J1":12.5,"J3":23.5}
```

A nonempty subset of J1, J3, J4, J5, and J6 is accepted, with finite values in
−90…90 degrees inclusive. The shared client validates the entire map before
sending. The robot converts to PWM and moves changed targets together over three
seconds. Its successful acknowledgment is an empty **204 No Content**, which
the client does not JSON-decode. It immediately requests `/state` after this
acknowledgment, without an additional delay or automatic retries.

Android keeps all five drafts in saveable Manual UI state. Enter submits only
that field. **Send all angles to robot** submits all five and is enabled only
when every draft is valid and no operation is active. Fields and submission are
disabled while an operation is active. Successful readbacks advance a revision
and replace all five drafts, including unsent edits and identical-value
readbacks. Failed reads preserve drafts.

Deploy the updated robot API and mobile client together for the new combined
`/state` response. The old `POST /joints/{jointId}/angle` endpoint remains removed.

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

The successful XYZ acknowledgment is **204 No Content**, with no JSON body.
The robot returns it only after the SDK-reported movement duration has elapsed,
so the shared client reads the complete robot state immediately, as it does for
joint commands. This behavior applies to Android and future iOS callers. Android shows X (cm), Y (cm), Z (cm) in a column below
the joint controls, with a Send position to robot button. Typing does not send
requests. The existing busy state excludes overlapping movement commands.

## Joint steps and limit errors

`stepJoint(settings, "J6", JointDirection.INCREASE)` sends:

```http
POST /joints/J6/step
Content-Type: application/json

{"direction":"increase"}
```

`JointDirection.DECREASE` sends `"decrease"`. Each tap moves one joint by up to
50 PWM units in the 500–2500 range, calculated from fresh robot-side readings,
with a three-second movement duration. Near a boundary the robot clamps the step
and returns an empty 204 response. The shared client then immediately reads the
complete `/state`, with no automatic retries or additional delay.

At 2500 an increase, or at 500 a decrease, returns **409 Conflict**:

```json
{"error":"Joint angle limit reached"}
```

The shared client propagates this as `RobotCommandRejectedException` without retrying or
reading back. Android displays the server message in a snackbar and keeps the
robot Connected, retaining the previous reported angles, XYZ, and readback revision.
These remain a snapshot from the last successful read, not a new measurement.
Movement buttons and typed controls are disabled while a command
or its readback is active. An absolute angle already matching its target still
succeeds with 204.

## Observed state and UI drafts

Connect and all movement methods use the combined `/state` response. Each command
returns the actual `RobotState` from one GET immediately
after acknowledgment. There are
no additional coordinate GET requests and no automatic command retries.

The repository publishes the complete state in one update and advances
`readbackRevision` only after successful readback. This revision is local metadata,
not an HTTP response field. Identical-value readbacks also advance it so both joint
and XYZ drafts refresh together, including unsent edits. Failed reads preserve
drafts and do not consume a successful revision. Movement commands remain excluded
until the complete readback finishes.
