# Robot Arm Workcell UX audit

Reviewed 21 November 2026 for [issue #69, Create UX audit framework][issue]. The Android baseline is [`43c4fc0`][android]. This is a static review of the current Compose source, checked-in Android preview images, and Figma frames. No device or robot flows were exercised.

The [shared ChatGPT conversation][chat] focuses on connection recovery and manual joint steps. This audit also covers Android startup, the shared shell, Manual and XYZ controls, Auto, Settings, light and dark themes, and responsive layouts. The requested Light page includes the web dashboard, which is compared with the separate [dashboard checkout][web-baseline].

| Figma source | Coverage and baseline |
| --- | --- |
| [Auto candidate comparison prototype][candidate-proto] and [design page][candidate-page] | Candidate A, the recommended workcell view. Reviewed Ready and Running, finishing and stop states, and reusable map, progress, navigation, STOP, and Reset components. Candidates B and C are alternatives. |
| [Candidate A animated prototype][ready] and [connection prompts][connection] | Reviewed the 15 normal-sequence frames, 13 pairs of pending and confirmed stop frames, and three alternative disconnected prompts using frame metadata and representative renders. |
| [Main Workcell Light page][main-light] | All 26 top-level groups and sections, including nine Android window sizes, the exact-breakpoint group, startup, Auto lifecycle and responsive stopped frames, three web sizes, and the launcher and splash designs. |
| [Main Workcell Dark page][main-dark] and [Components & states][main-components] | Dark counterparts and component variants for Manual and XYZ, Settings, buttons, Auto, and web records. Compared layer metadata and representative renders with current source and saved previews. |

The main Figma file identifies its Android reconstruction as commit [`a657b05`][reconstruction] from 12 November 2026. Its cover still describes Auto as a placeholder, but the current canvas includes newer Ready, lifecycle, and responsive Stopped frames in both themes. Read the older Manual and Settings reconstruction and the later Auto frames as different points in the design history.

## Android shell, startup, Manual, and Settings

| ID / priority | Figma and current Android | Operator impact or verification |
| --- | --- | --- |
| **M1 · Medium** | **Robot status moved into a shared header.** The main phone Manual frame puts plain Connected text below a full-width console title. Its disconnected frames put plain Not connected text above the joints, and the split-layout frames omit a global title row. Android now pins a compact status pill beside the shared title on Manual, Auto, and Settings, including split layouts. On a 320 dp preview the title wraps to three lines. A manual-command status is also announced through the pill. [Figma phone Manual][fig-manual] · [Figma startup][fig-startup] · [Figma landscape Manual][fig-landscape-manual] · [Header][header] · [Pill][pill] · [Narrow Android preview][shot-narrow] | Connection remains visible while scrolling. Header height and first-card position differ from the reconstruction, especially on narrow phones and split windows. |
| **M2 · Medium** | **Manual recovery and enablement.** The Figma startup frame and Android both lack an inline Connect action on the Manual phone screen. The split form already exposes Connect. Android gates J1/J3/J4/J5/J6 and XYZ entry on confirmed connection. Some Figma disconnected controls still look ready, and current Android step controls are also visually similar in the enabled and disabled states because the custom fill, border, and symbol stay the same. [Figma startup][fig-startup] · [Android Manual source][manual] · [Joint enablement and rendering][joints] · [Settings form][settings] | The operator must discover Settings on a phone and may try a step control that cannot act. The saved disconnected Manual preview predates the shared header and is evidence for the control layout and appearance. |
| **M3 · Medium** | **Joint increment is unspecified in both.** Figma and Android use ± step buttons. Android accessibility labels supply the direction and joint ID. The request supplies only direction. The checked-out controller applies 50 pulse units, equivalent to a nominal 4.5° under its angle conversion, with smaller changes near a limit. [Figma joint variants][fig-joints] · [Android joint preview][shot-joints] · [Joint controls][joints] · [Request][step-request] · [Controller conversion][controller-joints] | The operator cannot predict the size of a step from either UI. Any increment label should follow the controller contract and account for limits. |
| **M4 · Low** | **Manual scroll edge differs.** Android starts the joint cards in line with the Connection card in split layouts and adds a 24 dp fade only once content scrolls under the fixed header. The Figma reconstruction places link text above the joint cards and uses clipped viewport examples. Joint order, compact and regular button sizing, and the separate XYZ card with centimetre units are consistent. Composed startup XYZ values can be zero with empty readings, so the Figma sample angles and XYZ values are illustrative. [Figma split Manual][fig-landscape-manual] · [Figma XYZ variants][fig-xyz] · [Manual scroll and layout][manual] · [Android XYZ source][xyz] | Use the current shell and scroll treatment for any refreshed Manual reference. |
| **S1 · Medium** | **Settings cards and crash workflow changed.** Figma shows Connection, Report Crash with a pending/empty state, Debug in debug builds, and About. Android shows Connection, Dashboard with its own IP, Port and Save, Debug in debug builds, and About. Pending crashes upload at app startup. The old Report button and pending/empty UI are gone, and upload failures are logged. Connect is disabled while busy. The code defaults to the configured robot connection constants and the dashboard emulator address; Figma uses fixture values. [Figma phone Settings][fig-settings] · [Figma Report Crash variants][fig-report] · [Android Settings][settings] · [Startup upload][startup-upload] · [Wide Android preview][shot-tablet] | The design omits a user-facing destination configuration and shows a manual flow that no longer exists. The stand-alone Settings PNGs also predate the Dashboard card. |
| **S2 · High** | **A failed Connect can display Connected.** Connect clears readings and attempts a robot state read. An HTTP error or invalid robot data raises `RobotApiException`. Android sets the green Connected state and shows a snackbar, allowing Auto Start and Manual stepping despite the failed read. Ordinary transport errors follow the disconnected path. Figma shows startup disconnected and connected examples without resolving this error transition. [Figma startup][fig-startup] · [Connection readback][connect-readback] · [API errors][robot-response] · [Status transitions][operations] · [Command gate][command-gate] | Verify initial connection and reconnect with a mock endpoint that returns an HTTP error or invalid readings. This is supported by the current source and has not been exercised live. |
| **S3 · Medium** | **Settings validation lacks field feedback.** Both cards check the IPv4 address and port before enabling submission. Invalid values leave Connect or Save disabled, and pressing the keyboard action supplies no error. The Connection Figma component shows only filled examples in both themes. [Figma Connection variants][fig-connection-card] · [Address form][settings-validation] · [IPv4 and port validation][validator] | A user recovering a connection must work out which field failed and what format is accepted. |

At the layout level, Figma and Android use bottom navigation in single-column windows, and a Manual/Auto rail beside persistent Settings in split windows. Android retains the 599/600 dp and 839/840 dp width behavior, the 479/480 dp height switch at expanded widths, and the 399/400 dp joint-content width switch represented in Figma. The selected-item treatment in the **main Figma file** is close to the Android palette in both themes. The portrait Candidate A animation uses a different light bottom bar. [Figma breakpoint group][fig-breakpoints] · [Android layout rules][layout] · [Android navigation][app] · [Joint width constants][joint-sizing]

The Light page also includes the Slots launcher and splash assets. Android uses the same cyan two-filled/two-outline mark, a white adaptive launcher tile, a monochrome layer for themed icons, and light and dark splash backgrounds through the SplashScreen API. Asset and theme wiring agree. Launcher masking, system tint and splash timing still depend on device rendering. [Figma Slots design][fig-brand] · [Android adaptive icon][launcher] · [Android splash theme][splash-theme] · [Existing theme checks][splash-test]

## Auto mode discrepancies

### A1 · Stop confirmation differs between Figma, Android previews, and the app — High

Both the [Candidate A Stop requested frame][pending] and the [main Figma Stop requested frame][fig-main-pending] keep the fixed STOP button visible while Manual and Settings are disabled. The saved [Android Stop requested preview][shot-pending] also shows STOP. In the app, `WorkcellApp` shows the button only while the backend run status is `Running`. Once polling reports `Stopping`, the body still says **Stop requested** and navigation stays locked, but the button disappears. The preview and the layout tests construct `WorkcellNavigation` with the default `canStopAuto = true`, which explains the conflicting evidence. The app also has a brief start interval before a running response in which STOP is absent.

The disappearance changes what an operator sees between asking for a stop and receiving confirmation. Agree on a single pending-state presentation, including whether to reserve the STOP position with a non-actionable pending indicator, and verify it against the production run-state mapping. The current stop endpoint requests a stop between controller steps, so the interface should communicate that the current step may finish before the backend reports **Stopped**. [Android app wiring][app] · [Preview fixture][preview] · [Layout tests][auto-tests] · [Controller stop handling][controller-stop]

### A2 · Auto link loss clears the active status before the run outcome is known — High

The [Figma feedback contract][lifecycle] calls for holding the last confirmed state when feedback is missing. If a transport error interrupts Android polling, the UI switches to **Not connected** and **Not ready to start**. The last received milestone can still feed the map, but the map loses its **Last confirmed layout** treatment, the arm snaps to its default home illustration, and the local Auto navigation lock and STOP disappear. Starting a new connection also clears the remembered run. A backend stop or completion can still be unknown at this point. An invalid polling response or a mismatched run ID takes a separate path through `RobotApiException`. Android can then show **Connected** and **Ready to start** and enable Start while the previous outcome is still unknown.

Keep the last confirmed layout and make the unconfirmed run outcome visible on connection loss. Verify what recovery should show before and after reconnecting, including how the app re-establishes the backend run state. [Polling and readback][repo] · [Connection state transitions][operations] · [Auto phase mapping][phases] · [Auto motion mapping][motion] · [Navigation guard][nav] · [Reconnect action][vm]

### A3 · Disconnected Auto lacks the recovery action shown in Figma — Medium

All three [connection prompt variants][connection] explain that Auto requires a connection and provide an action that opens Settings. Android shows the amber **Not connected** header, a red **Not ready to start** heading, the workcell map, and a disabled **Start**. On phones, operators can reach **Settings → Connection → Connect** through the bottom navigation. On wider layouts, the connection form is already visible in the side panel. Android uses the same Auto heading for disconnected, connecting, and a manual command in flight.

Choose the connection prompt for phones and give each unavailable state copy that reflects its cause. The disconnected state is the one that needs the shortcut. [Android disconnected preview][shot-not-ready] · [Auto screen][auto] · [Auto phase mapping][phases] · [Settings connection form][settings]

### A4 · Transfer Progress and phase details are absent — Medium

[Candidate A][ready] and the [main Auto state group][fig-main-auto] place two transfer rows, **1 → 3** and **2 → 4**, below the map in the phone layout. The [prototype’s running][running], [returning home][home], [stop requested][pending], and [stopped][stopped] frames use those rows to show what has been placed and which transfer is stopping or was interrupted. Ready, complete, and stop frames also include short guidance below the heading. Android shows a phase title, the map, and Start or Reset. It omits the rows, the completion detail about being home, the explicit pending-stop confirmation wording, and the reset guidance before restarting at 1 → 3. The records show deliberate Android removals of both the progress card and phase details. The phase-detail commit cites avoiding shifts in the layout between phases. Tapping Android Reset clears the local run state and brings back Ready. It sends no motion command and does not verify the physical cube layout. The missing reset guidance matters because the operator still needs to prepare the workcell. [Android Reset handler][vm]

Operators must infer transfer progress from station tiles. The highest-value information to reconcile is the stop confirmation and reset guidance. Agree whether the two-row progress card still belongs in the design baseline. [Android complete preview][shot-complete] · [Android stopped preview][shot-stopped] · [Transfer-card removal][progress-removal] · [Phase-detail removal][detail-removal]

### A5 · The Android map has fewer transfer states and uses an illustrative arm pose — Medium

The [animated prototype][carry] can show a destination as **Target**, a source as empty while its cube is in transit, and the arm reaching the relevant tile. Its stop branches preserve different depicted positions depending on when STOP was tapped. Android derives the map from four backend pickup and placement milestones. After a pickup, the source stays **Picking** and the destination stays empty until the placement milestone. Pending and stopped views snap the arm to a milestone-derived pose. For example, the [stop during the approach to station 2][pending] highlights station 2 as **Target** in Figma. The Android fixture with placement at station 3 as its last milestone displays station 2 as occupied and unhighlighted. The main Figma Stop requested screen uses a neutral station 2 and a static arm, similar to Android’s conservative occupancy at that milestone. Candidate A’s animated branches show more visual states. Android’s arm interpolates inside the central artwork, with a different gripper and limited reach compared with the animated prototype. [Main Figma stop screen][fig-main-pending]

This affects how precisely an operator can infer where the cube or arm is. Keep the distinction between confirmed occupancy, planned movement, and estimated pose clear. The [controller source][controller-steps] sequences timed moves. Android receives milestone and run-status updates and displays **Job complete** after backend `completed`, but the illustration does not consume live arm pose and the controller sets that status after the final timed move without comparing a position readback to the home pose. Figma’s home-confirmation language therefore needs a clear agreement on what “confirmed” means. [Android running preview][shot-running] · [Preview milestone fixture][preview] · [Milestone mapping][phases] · [Arm rendering][arm] · [Arm timing][motion] · [Timing change][motion-commit]

### A6 · The header presents connection and activity differently — Medium

Both Figma files show a green **Connected** pill while Auto is running, returning home, or awaiting stop confirmation. The body communicates the run phase. Android switches the header to a pulsing teal **In progress** pill during Auto and Manual commands. During normal Auto execution, the body also says **Pick and place in progress**, so two areas communicate activity while neither explicitly says the link is connected. Android uses **Robotic Arm Operator Console** across routes, while Candidate A shows a **WORKCELL** eyebrow and **Auto mode** title. The main Figma phone Auto frame has the global console title above a separate Auto mode row. Its split Auto frames put the mode title and pill inside the Auto pane. [Main Auto state group][fig-main-auto] · [Figma split Auto][fig-wide-stopped]

The shared header keeps its position across routes and exposes a polite accessibility announcement. Decide whether the pill’s primary purpose is connection status or overall robot activity, then align the design and copy. [Figma running frame][running] · [Android running preview][shot-running] · [Header layout][header] · [Pill and semantics][pill]

### A7 · Ready and active screens differ in visual hierarchy — Low

At the 412 × 915 comparison size, Figma places the Start button below the transfer card with a play icon. Android places its text-only Start directly below the map, leaving a larger gap above the bottom navigation. The Android map has larger station cards in the matched ready preview, omits **TOP VIEW**, and uses muted cube icons for empty destinations without the visible **Empty** label. Empty stations still expose occupancy through Android accessibility semantics. The Android bottom bar uses a tinted Material background and a cyan selected icon and label. The light Figma prototype uses a white bottom bar with a darker selected icon and label. The main Figma file uses a text-only Start like Android and includes its own adaptive layouts, covered below. Compare the app content separately from system status and gesture insets, which appear in Figma but are outside the checked-in preview.

The main information loss here is the explicit empty-state label. Android deliberately hid that label. If the visual target is still the prototype, update it to reflect the accepted removal or reconsider whether an empty station can be distinguished at a glance. [Figma ready frame][ready] · [Android ready preview][shot-ready] · [Map and semantics][map] · [Empty-label removal][empty-removal]

### A8 · Wide and short Android Auto stacks controls that Figma places side by side — Medium

The main Figma stopped layouts adapt the Auto pane. At 800 × 360, the map is above a row with transfer progress beside Start and Reset. At 1280 × 800, map and progress/actions sit side by side. At 960 × 400, map, progress and the actions are in one horizontal band with Reset immediately visible in both themes. Android changes the map's size but retains a single scrolling content column in every layout. The saved 960 × 400 stopped previews show Start clipped at the bottom of the content and Reset below the initial viewport, reachable by scrolling. Main Figma also leaves the idle Settings panel visible in the stopped split layouts, which matches Android's unlocking after confirmed stop.

A stopped operator can miss the next available action on short screens. The 960 × 400 light/dark pair is a direct size-matched comparison. The 800 × 360 and 1280 × 800 Android screenshots are Ready fixtures, so their Stopped layout is based on the shared Compose structure. [Figma 800 × 360][fig-landscape-stopped] · [Figma 1280 × 800][fig-wide-stopped] · [Figma 960 × 400 light][fig-short-stopped] · [Figma 960 × 400 dark][fig-short-stopped-dark] · [Android 960 × 400 light][shot-short-wide] · [Android 960 × 400 dark][shot-short-wide-dark] · [Android Auto layout][auto]

## Web dashboard on the main Figma page

Dashboard comparison baseline [`23195be`][web-baseline]. Reviewed the desktop, tablet and phone proposals for both tabs in light and dark. The sidebar/rail, Refresh, and table-to-cards layout are still recognizable.

| ID / priority | Figma and current web dashboard | Operator impact or verification |
| --- | --- | --- |
| **W1 · Medium** | **Command history became Events.** Figma presents Time, Command, Source and a Successful/Failed badge. The site presents occurredAt, event and params, with full ISO timestamps and visible key/value data. No dedicated Source column or outcome badge remains. Android currently records app and screen lifecycle, navigation, and Connect button events through its mobile instrumentation. Those records do not establish whether a robot command succeeded. [Figma desktop][fig-web-desktop] · [Figma tablet][fig-web-tablet] · [Web record schema][web-records] · [Web desktop snapshot][web-shot-events] · [Android event contract][event-contract] | Clarify whether the dashboard is an event log, a command-outcome history, or should expose both. |
| **W2 · Medium** | **Crash details displaced the compact summary.** Figma shows Time, Source and a short error. The site exposes timestamp, platform, app/build/device/OS fields, thread, and a stack-trace preview with Copy. On desktop/tablet the extra fields can require horizontal scrolling before the error is visible. On phone, the stack-trace line wraps into a narrow card column. [Figma desktop Crashes][fig-web-crashes] · [Figma phone Crashes][fig-web-phone-crashes] · [Web crash content][web-records] · [Responsive table rules][web-styles] · [Web phone crash snapshot][web-shot-crashes] | Current content provides more diagnostics. The most important error text is slower to find, especially on phone and tablet. |
| **W3 · Low** | **Header actions and dynamic states expanded.** Figma depicts Refresh and a static sample-data context line. The site adds a theme toggle and runtime loading, empty and failure states. The phone cards label each field, so timestamps and messages take more vertical space than the proposal. [Figma phone][fig-web-phone] · [Web controls and states][web-shell] · [Web phone Events snapshot][web-shot-phone] | Update the Figma flow to cover the actual header controls and data states. |

## Alignment and remaining verification

- Both Auto references show one Start action, 1 → 3 and 2 → 4, return home before completion, distinct pending and confirmed stop states, and Reset after a confirmed stop. Android locks Manual and Settings while it considers Auto active, in line with [issue #70][auto-issue]. See A1 and A2 for production state differences.
- The Figma files provide a disconnected startup and connection options, but do not specify a selected prompt, a failed Auto run, or a link-loss/reconnect sequence. Android has a distinct failed phase that can show the last confirmed layout and allow Start again. [Connection candidates][connection] · [Android phase mapping][phases]
- Device, mock-backend, and deployed web behavior were not exercised. Verify Stop pending → Stopped, HTTP errors and invalid reads on Connect, lost or invalid Auto polling feedback, Reset at short heights, and accessibility announcements in a running build. Controller behavior in this audit refers to the [checked-out MasterPi source][controller].

[issue]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/issues/69
[chat]: https://chatgpt.com/s/cx_6aef1ac32b708191915b22f10af825cc
[android]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/commit/43c4fc0e3df15a84613ca7178998443591525d62
[auto-issue]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/issues/70
[lifecycle]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=5-85
[ready]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=20-994
[running]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=20-2602
[carry]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=20-1597
[home]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=20-3406
[pending]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=21-7946
[stopped]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=21-8086
[connection]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/?node-id=90-1041
[app]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/WorkcellApp.kt#L63-L100
[auto]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/AutoControlScreen.kt#L34-L117
[auto-tests]: ../app/src/androidTest/java/sg/maksim/robot/workcell/AutoControlTest.kt#L200-L228
[preview]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/AutoControlPhasePreviewProvider.kt#L40-L77
[repo]: ../app/src/main/java/sg/maksim/robot/workcell/data/RobotControlRepositoryImpl.kt#L88-L118
[phases]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/AutoControlState.kt#L11-L119
[operations]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/RobotOperations.kt#L24-L55
[nav]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/WorkcellNavigation.kt#L6-L18
[vm]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/WorkcellViewModel.kt#L124-L156
[arm]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/AutoArm.kt#L41-L90
[motion]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/AutoArmMotion.kt#L28-L69
[header]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/components/ConsoleHeader.kt#L26-L65
[pill]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/components/LinkStatusPill.kt#L66-L117
[map]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/WorkcellMap.kt#L70-L167
[manual]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/ControlScreen.kt#L92-L129
[settings-validation]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/SettingsScreen.kt#L156-L285
[validator]: ../shared/src/commonMain/kotlin/sg/maksim/robot/workcell/domain/validation/DefaultConnectionSettingsValidator.kt#L6-L32
[connect-readback]: ../app/src/main/java/sg/maksim/robot/workcell/data/RobotControlRepositoryImpl.kt#L47-L51
[robot-response]: ../shared/src/commonMain/kotlin/sg/maksim/robot/workcell/data/RobotJointDataSourceImpl.kt#L125-L203
[command-gate]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/RobotUiState.kt#L6-L36
[layout]: ../app/src/main/java/sg/maksim/robot/workcell/nav/ScreenDisplayArea.kt#L16-L48
[settings]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/SettingsScreen.kt#L67-L147
[joints]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/JointAngleControls.kt#L89-L265
[step-request]: ../shared/src/commonMain/kotlin/sg/maksim/robot/workcell/data/RobotJointDataSourceImpl.kt#L90-L103
[progress-removal]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/commit/ae53365
[detail-removal]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/commit/5f8e7a8
[empty-removal]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/commit/cd1fdb6
[motion-commit]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/commit/0d73fb2
[controller]: https://github.com/MaksimDmitriev/MasterPi-Hiwonder-Robot-Arm-Workcell/tree/3d4f27a7a36dd1d44f3f990203b43118500bdeea
[controller-stop]: https://github.com/MaksimDmitriev/MasterPi-Hiwonder-Robot-Arm-Workcell/blob/3d4f27a7a36dd1d44f3f990203b43118500bdeea/command_server.py#L227-L254
[controller-steps]: https://github.com/MaksimDmitriev/MasterPi-Hiwonder-Robot-Arm-Workcell/blob/3d4f27a7a36dd1d44f3f990203b43118500bdeea/command_server.py#L33-L53
[controller-joints]: https://github.com/MaksimDmitriev/MasterPi-Hiwonder-Robot-Arm-Workcell/blob/3d4f27a7a36dd1d44f3f990203b43118500bdeea/command_server.py#L159-L183
[shot-ready]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/ScreenshotTests/ControlContentAuto_Control%20content%20-%20auto_0e740ab2_0.png
[shot-not-ready]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/NotReady_Auto%20not%20ready_876be0d3_0.png
[shot-running]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/PhoneRunning_Auto%20phone%20running_ac8bbe09_0.png
[shot-complete]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/JobComplete_Auto%20job%20complete_0e2eedac_0.png
[shot-pending]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/StopRequested_Auto%20stop%20requested_d6ac456b_0.png
[shot-stopped]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/Stopped_Auto%20stopped_a3a277b9_0.png
[shot-joints]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/ScreenshotTests/JointAnglesReady_Joint%20angles%20ready_50898a2f_0.png
[shot-short-wide]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/ShortWideStopped_Auto%20short%20wide%20stopped_f3463d3f_0.png
[shot-short-wide-dark]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/ShortWideStoppedDark_Auto%20short%20wide%20stopped%20%28dark%29_69318526_0.png
[shot-tablet]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/WideTablet_Auto%20wide%20tablet_4f936897_0.png
[candidate-proto]: https://www.figma.com/proto/gz8CTmTUFQs4MIF13LMWtJ/Project-1-Robot-Arm-Workcell-2---Auto-Mode-Candidates?node-id=5-84&starting-point-node-id=5%3A84
[candidate-page]: https://www.figma.com/design/gz8CTmTUFQs4MIF13LMWtJ/Project-1-Robot-Arm-Workcell-2---Auto-Mode-Candidates?node-id=0-1
[reconstruction]: https://github.com/MaksimDmitriev/Mobile-Robot-Arm-Workcell/commit/a657b05
[xyz]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/EndEffectorPositionCard.kt#L50-L124
[joint-sizing]: ../app/src/main/java/sg/maksim/robot/workcell/ui/view/main/screens/JointAngleControls.kt#L55-L63
[startup-upload]: ../app/src/main/java/sg/maksim/robot/workcell/util/MyApp.kt#L25-L49
[launcher]: ../app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
[splash-theme]: ../app/src/main/res/values/themes.xml#L4-L11
[splash-test]: ../app/src/androidTest/java/sg/maksim/robot/workcell/SplashScreenThemeTest.kt#L25-L45
[event-contract]: ../app/src/main/java/sg/maksim/robot/workcell/util/EventContract.kt#L5-L25
[main-light]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=0-1
[main-dark]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=5-2
[main-components]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=5-3
[fig-manual]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=12-901
[fig-settings]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=12-1109
[fig-startup]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=12-4591
[fig-landscape-manual]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=12-1523
[fig-joints]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=8-3037
[fig-xyz]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=8-3354
[fig-report]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=8-3128
[fig-connection-card]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=8-3099
[fig-breakpoints]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=12-3344
[fig-brand]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=162-5688
[fig-main-auto]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=58-3632
[fig-main-pending]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=58-4041
[fig-landscape-stopped]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=106-10840
[fig-wide-stopped]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=106-11543
[fig-short-stopped]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=106-11722
[fig-short-stopped-dark]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=106-10422
[fig-web-desktop]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=38-3404
[fig-web-tablet]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=38-3572
[fig-web-crashes]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=38-3501
[fig-web-phone]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=38-3737
[fig-web-phone-crashes]: https://www.figma.com/design/Mne87d8QD6NIKisntEWbsN/Project-1-Robot-Arm-Workcell-2?node-id=38-3820
[web-baseline]: https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/tree/23195be5386d0b88140456b46e3bf53396d516d2
[web-records]: https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/blob/23195be5386d0b88140456b46e3bf53396d516d2/client/src/App.tsx#L4-L105
[web-shell]: https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/blob/23195be5386d0b88140456b46e3bf53396d516d2/client/src/App.tsx#L120-L188
[web-styles]: https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/blob/23195be5386d0b88140456b46e3bf53396d516d2/client/src/styles.css#L88-L148
[web-shot-events]: https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/blob/23195be5386d0b88140456b46e3bf53396d516d2/e2e/screenshots/events-desktop-light.png
[web-shot-phone]: https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/blob/23195be5386d0b88140456b46e3bf53396d516d2/e2e/screenshots/events-phone-light.png
[web-shot-crashes]: https://github.com/MaksimDmitriev/Web-dashboard-Robot-Arm-Workcell/blob/23195be5386d0b88140456b46e3bf53396d516d2/e2e/screenshots/crashes-phone-light.png
[shot-narrow]: ../app/src/screenshotTestDebug/reference/sg/maksim/robot/workcell/ui/view/main/screens/AutoScreenshotTests/NarrowPhone_Auto%20narrow%20phone_b102989a_0.png
