# Robot Arm Workcell

Android robot workcell app with a Kotlin Multiplatform robot client.
See [the shared module documentation](shared/README.md) for client architecture,
platform targets, and verification commands.

## Pair an Android phone with the robot

In **Settings → Robot pairing**, copy the displayed SHA-256 hash into the
robot's pairing file under a label for this phone. See the
[robot server setup](https://github.com/MaksimDmitriev/MasterPi-Hiwonder-Robot-Arm-Workcell#start-the-https-server)
for the file location and format.

Opening the app or tapping **Connect** requests control. While the robot is
idle, the last successful connection takes over. The previous phone loses
access to status and commands and shows **Disconnected** when it next checks
the robot. During movement or Auto, the app shows a busy message and the
current phone retains control. Try **Connect** again once the robot stops.

## Dashboard telemetry over HTTPS

In the app's dashboard settings, enter the dashboard computer's LAN IP and HTTPS
port. This setup defaults to `192.168.1.100:8443`. If the app previously saved
port `3001`, update that setting to `8443`.

The app sends crash reports and events to Nginx over HTTPS. Nginx forwards the
requests to the API on the dashboard computer. The Android app trusts the bundled
CA for `192.168.1.100`. If the dashboard moves to a different IP, issue a server
certificate for that IP and update
[Android's network security configuration](app/src/main/res/xml/network_security_config.xml)
to match before rebuilding. See [dashboard issue #16](https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/issues/16)
for the server-side deployment.

## Robot Wi-Fi and state readback

Update, 10 November 2026: follow-up testing traced the command timeouts and missing
state readback reported in
[#58](https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/issues/58)
(keyboard Done/Enter),
[#59](https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/issues/59)
(send all angles),
[#61](https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/issues/61)
(joint +/− steps), and
[#62](https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/issues/62)
(XYZ commands) to the robot's own Wi-Fi hotspot.

| Network setup | Server location | State readback |
|---|---|---|
| Phone connected to the robot's Wi-Fi hotspot | On the robot | Timeouts or missing readback occurred |
| Robot and phone connected to the home router | On the robot | No readback issue observed |

The server remained on the robot in both setups. The reported failures were
caused by the robot's Wi-Fi hotspot connection; no server or mobile-client defect
was found for these failures. Use the shared home-router connection for reliable
readback while continuing to run the server on the robot.

## Dependency layout and build-time benchmark

Measured on 24 October 2026. **Layout A is retained:** `contracts` exports `shared`
through `api`, and the app receives `shared` transitively through `contracts`.
There is no direct app dependency on `shared`.

| Layout | contracts → shared | app → contracts | app → shared |
|---|---|---|---|
| A (retained) | `api` | `implementation` | Absent |
| B | `implementation` | `implementation` | `implementation` |

The comparison changes both dependency declarations, so it measures these complete
layouts rather than the isolated effect of `api` versus `implementation`.
Both layouts retain the `java-library` plugin and select the same Android variants
of `shared`: `androidApiElements` for compilation and `androidRuntimeElements` at
runtime.

### Results

All times are wall-clock seconds. Standard deviation is the sample standard
deviation. Cleanup, dependency downloads, baseline builds, and warm-ups are excluded.

| Scenario | Layout | Runs | Mean | Median | Standard deviation |
|---|---|---:|---:|---:|---:|
| Clean APK assembly | A | 12 | 8.738 | 8.664 | 1.012 |
| Clean APK assembly | B | 12 | 10.877 | 9.632 | 4.168 |
| Incremental APK assembly | A | 6 | 1.590 | 1.505 | 0.365 |
| Incremental APK assembly | B | 6 | 1.362 | 1.348 | 0.100 |

A's observed clean-build mean was 19.67% lower; B's observed incremental mean was
14.37% lower. **Neither difference was statistically conclusive.** The 95%
confidence intervals for mean(A) minus mean(B) were:

- Clean: **−4.864 to +0.585 seconds**.
- Incremental: **−0.169 to +0.626 seconds**.

The selection rule required at least a 3% lower clean-build mean and a 95%
confidence interval excluding zero. The first six clean runs per layout were
inconclusive, so six additional runs per layout were collected. The combined
result was still inconclusive; A was retained by the agreed fallback because
`shared` types appear in the public interfaces of `contracts`.

Confidence intervals use a conservative Welch-style t interval with degrees of
freedom `min(nA - 1, nB - 1)`. System load spiked during the first clean batch,
including two B builds taking 17–22 seconds. No outliers were discarded. These
single-machine measurements do not establish a universal performance advantage.

### Individual measurements

Run numbers list samples in collection order within each layout; rows are not
matched pairs. A dash means no additional incremental sample was collected.

| Run | Clean A | Clean B | Incremental A | Incremental B |
|---:|---:|---:|---:|---:|
| 1 | 8.944 | 8.443 | 2.151 | 1.250 |
| 2 | 8.251 | 8.458 | 1.618 | 1.309 |
| 3 | 7.554 | 7.999 | 1.346 | 1.368 |
| 4 | 11.427 | 9.547 | 1.169 | 1.354 |
| 5 | 9.106 | 17.193 | 1.864 | 1.342 |
| 6 | 8.261 | 21.693 | 1.392 | 1.545 |
| 7 | 7.951 | 9.812 | — | — |
| 8 | 9.093 | 9.065 | — | — |
| 9 | 9.199 | 8.661 | — | — |
| 10 | 8.800 | 9.870 | — | — |
| 11 | 8.527 | 10.071 | — | — |
| 12 | 7.742 | 9.718 | — | — |

### Method

- Environment: Apple Silicon macOS 15.6.1, Zulu JDK 17.0.15, Gradle wrapper 9.1.0,
  and project Kotlin plugin 2.2.10.
- All Gradle invocations used `--daemon --no-build-cache --no-configuration-cache
  --max-workers=4 --console=plain`. Timed builds also used `--offline` after
  dependencies had been resolved.
- Each batch ran `A × 3, B × 3, B × 3, A × 3` sequentially. Layout switches were
  followed by untimed cleanup, assembly, and no-op warm-up builds.
- Clean samples first ran `:app:clean :contracts:clean :shared:clean
  :lint-rules:clean` in a separate untimed invocation, then timed
  `:app:assembleDebug`.
- Incremental samples established an up-to-date original-source baseline, changed
  the validator implementation from `ip.split('.')` to the equivalent
  `ip.split('.', limit = 0)`, and timed `:app:assembleDebug`. Each temporary edit
  was restored before rebuilding the next baseline.
- Every incremental sample executed the same 11 tasks in both layouts, including
  Android and JVM shared compilation. Neither layout recompiled app or contracts
  Kotlin for this implementation-only edit.

### Verification and dependency advice

The retained layout passed debug APK assembly, **19 app unit tests**, and **37
shared JVM tests**, with no failures or skips. `buildHealth` completed successfully.
All temporary source edits were restored, and unrelated working-tree changes were
preserved.

Compared with the original working tree, which declared both `api(shared)` in
`contracts` and a direct app dependency on `shared`, layout A adds non-fatal
dependency-analysis advice to declare `shared` directly in the app's
`implementation`, `testImplementation`, and `androidTestImplementation`
configurations. Layout B added no new advice. Existing unrelated dependency advice
was left unchanged.
