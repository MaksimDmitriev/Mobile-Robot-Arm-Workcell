# Mobile app backend API test plan

Manual testing of the Android app against the HTTP server on the physical
MasterPi robot. Use Android controls where possible and curl for requests that
the app cannot generate. No fake controller is required for this walkthrough.

All checklist items start unchecked. This document records procedures and
expected results; it does not claim that any test passed.

## 1. Setup and observations

1. Deploy the updated robot server, including the `Connection: close` fix.
2. Stop the existing server, then run this on the robot from its project folder:

   ```sh
   python3 -u command_server.py --log-level DEBUG 2>&1 | tee readback-debug.log
   ```

3. Connect the Android device to the robot's Wi-Fi.
4. In the app, open **Settings → Connection**, enter IP **192.168.149.1** and
   port **8000**, and tap **Connect**.
5. Open **Manual** to see the connection status and reported readings.

If startup reports `Address already in use`, identify the previous listener with
`sudo ss -ltnp 'sport = :8000'` and stop that server before restarting. Do not
assume a failed startup replaced the old process.

Keep the robot's logs visible. The app shows readings, status, and snackbars;
the server logs show actual HTTP response codes. A normal command sequence is:

```text
POST /joints/J6/step → 204
GET /state → 200
```

This is an example of the expected sequence, not a recorded test result.
Record the request, response code, UI result, and relevant request IDs for each
test. Ordinary API errors contain `{"error":"..."}`; successful movement
responses are empty **204** responses, followed by a separate state read.

Movement tests operate the real arm. Use a clear work area, small changes, and
previously verified reachable XYZ targets. Reserve full-travel J6 limit tests
for a setup with clear travel. The current app's Emergency Stop only selects
Manual mode; it does not call a robot stop endpoint.

## 2. Successful responses from Android

### S1. Connect and read state — 200

Tap **Connect** in Settings, then open Manual.

Expected:

- Server logs `GET /state` with **200**.
- Status reads **Connected**.
- All five joint angles and all three XYZ values are populated.
- Reading state does not move the arm.

### S2. Send one joint angle — 204, then 200

In Manual, enter a valid nearby J6 angle within -90..90 degrees and press the
keyboard's **Done/Enter**. For example, if J6 is near 0 degrees and the movement
is clear, enter **4.5**.

Expected:

- `POST /joints/angles` returns **204**, then `GET /state` returns **200**.
- Status shows **In progress…** during the operation, then **Connected**.
- Movement controls are disabled until readback finishes.
- Fields show reported readings after success. PWM rounding can make a reported
  angle differ slightly from the requested decimal.

### S3. Send all five joint angles — 204, then 200

Keep the reported values or enter small, clear changes in the five fields. Tap
**Send all angles to robot** rather than submitting individual fields with Done.

Expected: one angle-batch POST returns **204**, followed by one state GET with
**200**. All fields refresh from the resulting readback.

The normal UI submits one joint or all five; it has no separate action for a
two-to-four-joint subset. A curl example for a partial batch is provided below.

### S4. Joint increase and decrease — 204, then 200

Tap J6 **+**, wait for completion, then tap **−**. Repeat for other joints only
where their movement is clear.

Expected: each tap sends one step POST (**204**) and one state GET (**200**).
A full step changes controller PWM by 50, equivalent to about **4.5 degrees**.
Near a boundary a shorter step may reach the boundary and still return 204.

### S5. Set reachable XYZ — 204, then 200

Enter a previously verified reachable target in the vertically stacked
**X (cm), Y (cm), Z (cm)** fields. Tap **Send position to robot**.

Expected:

- XYZ POST returns **204** after the movement operation.
- The shared client waits an additional **six seconds after acknowledgment**,
  then sends `GET /state`, expecting **200**.
- Controls remain disabled through the movement, delay, and readback.
- All joint and XYZ drafts refresh together after successful readback.

Record the verified target used: X: ______ cm, Y: ______ cm, Z: ______ cm.
Do not treat illustrative coordinates from documentation as a verified pose for
the physical setup.

### S6. Unchanged target — 204, then 200

Submit a joint's currently reported angle unchanged.

Expected: **204** followed by state **200**, even when no movement is necessary.
An unchanged PWM target skips the server's movement-duration wait. Successful
readback still refreshes the drafts, including identical-value readbacks.

## 3. Failures reproducible through Android

### F1. Joint limit — 409

With J6's full travel clear:

1. Set J6 to **90** and wait for readback showing **90**.
2. Tap J6 **+**.
3. Repeat with **-90**, then tap **−**.

Expected for each outward step:

- Server returns **409** with `{"error":"Joint angle limit reached"}`.
- Snackbar reads **Joint angle limit reached**.
- Status stays **Connected** and previous readings remain available.
- No movement, automatic retry, or subsequent state GET occurs.
- An inward step from the boundary succeeds normally.

### F2. Unreachable XYZ — 422

Enter **X = 1000, Y = 0, Z = 0** and tap **Send position to robot**.
The values are finite, so the app sends them; the robot's IK SDK determines
reachability.

Expected: **422** with `{"error":"End effector coordinate is unreachable"}`.
The same message appears in a snackbar, status stays Connected, previous readings
remain, and no movement or subsequent readback occurs.

### F3. Connection failure — no HTTP response

1. In Settings, change the port to **8001**, provided nothing is listening there.
2. Tap Connect, then open Manual.
3. Restore **8000** and reconnect afterward.

Expected: connection-error snackbar and **Not connected**. Exact transport error
wording depends on the device/network. This is not HTTP 404 or 503: the request
received no HTTP response.

### F4. Successful command, failed readback

1. Send a previously verified reachable XYZ target.
2. Watch the robot log until the XYZ POST returns **204**.
3. During the client's additional six-second delay, turn off Android Wi-Fi.
4. Wait for the subsequent state request to fail.

Expected snackbar:

> Command sent, but readback failed. Check robot state before retrying.

For this transport failure, status becomes **Not connected**. Stored readings
are cleared, but the editable drafts are preserved. The command already received
its acknowledgment; a failed readback does not mean the movement failed.

Restore Wi-Fi and reconnect to obtain fresh state before deciding whether to
send another movement. Turning Wi-Fi off by itself does not immediately change
the app's status; the failed request establishes the connection failure.

### F5. Local validation — no HTTP request

Try these separately and check that no corresponding request reaches the server:

| Android action | Expected local behavior |
| --- | --- |
| Clear one joint-angle field | **Send all angles to robot** is disabled; Done on the empty field sends nothing. |
| Try entering 91 or -91 degrees | The field rejects the out-of-range edit. |
| Clear an XYZ field or enter nonnumeric text | **Send position to robot** is disabled. |
| Enter an invalid IP address or a port outside 1..65535 | **Connect** is disabled. |

These are client-validation tests, not HTTP 400 responses. Restore valid values
before continuing.

## 4. Curl requests the Android UI cannot generate

Run these from a terminal on a computer connected to the robot's Wi-Fi. They
contact the same physical robot server; they do not test Android's UI handling
of those responses. Keep the Android app idle during these requests.

`-w` prints the HTTP status. Without `--fail`, curl may exit with code 0 even
when the server returns an HTTP error. HTTP `000` means no HTTP response was
received; it is not a server status code.

### Reference: successful J6 step — 204

This is the terminal equivalent of tapping J6 **+**. It moves the real arm if
J6 is below its upper limit; at the upper limit it returns **409** instead.

```sh
curl --max-time 10 -X POST http://192.168.149.1:8000/joints/J6/step \
  -H 'Content-Type: application/json' \
  -d '{"direction":"increase"}' \
  -w "%{http_code}\n"
```

Curl does not automatically read state after a command as the Android client
does. Request it separately:

```sh
curl --max-time 10 http://192.168.149.1:8000/state \
  -w "\nHTTP %{http_code}\n"
```

### Partial angle batch — 204

The API accepts two-to-four-joint subsets, although the app has only single-joint
and all-joint submission actions. This example commands J1 and J3 to zero; use
it only when those targets are clear for the physical setup, or substitute
their currently reported angles for an unchanged-target test.

```sh
curl --max-time 10 -X POST http://192.168.149.1:8000/joints/angles \
  -H 'Content-Type: application/json' \
  -d '{"J1":0,"J3":0}' \
  -w "\nHTTP %{http_code}\n"
```

### Invalid angle — 400

The app prevents this out-of-range value. Curl can send it directly:

```sh
curl --max-time 10 -X POST http://192.168.149.1:8000/joints/angles \
  -H 'Content-Type: application/json' \
  -d '{"J6":91}' \
  -w "\nHTTP %{http_code}\n"
```

Expected: **400**, `{"error":"J6 angle must be a finite number from -90 to 90"}`,
without movement. Also try `{"J6":"12.5"}`, `{"J6":null}`, `{}`, and
`{"J2":0}` to cover wrong types, missing targets, and an unsupported batch key.
For whole-batch rejection, send `{"J6":0,"J3":91}`: neither joint should move.

### Malformed JSON — 400

```sh
curl --max-time 10 -X POST http://192.168.149.1:8000/joints/angles \
  -H 'Content-Type: application/json' \
  -d '{"J6":' \
  -w "\nHTTP %{http_code}\n"
```

Expected: **400** with an `error` string, without movement. The app normally
constructs valid JSON and does not expose a raw request editor.

### Unknown joint or route — 404

```sh
curl --max-time 10 -X POST http://192.168.149.1:8000/joints/J2/step \
  -H 'Content-Type: application/json' \
  -d '{"direction":"increase"}' \
  -w "\nHTTP %{http_code}\n"
```

Expected: **404**, `{"error":"Unknown endpoint or joint"}`, without movement.
An unknown joint in the angle-batch body produces 400 instead; this request
tests an unknown joint in the URL.

Check the removed routes too; both should return **404**:

```sh
curl --max-time 10 http://192.168.149.1:8000/end-effector/position \
  -w "\nHTTP %{http_code}\n"

curl --max-time 10 -X POST http://192.168.149.1:8000/joints/J6/angle \
  -H 'Content-Type: application/json' \
  -d '{"angle_degrees":0}' \
  -w "\nHTTP %{http_code}\n"
```

### Request-body reception timeout — 408

With the app idle, declare a two-byte body but pause for seven seconds between
bytes. Run this in a macOS/Linux shell; the delayed upload briefly occupies
the server while it waits for the missing byte.

```sh
{ printf '{'; sleep 7; printf '}'; } |
  curl --max-time 15 -X POST --upload-file - \
    http://192.168.149.1:8000/joints/angles \
    -H 'Content-Type: application/json' \
    -H 'Content-Length: 2' \
    -H 'Transfer-Encoding:' \
    -H 'Expect:' \
    -w "\nHTTP %{http_code}\n"
```

Expected: **408**, `{"error":"Could not read request body in time"}`, after
about five seconds. Confirm the status in server logs if the interrupted upload
also causes a curl error. No movement should occur. This is a body-reception
timeout, not a controller-operation timeout (503).

### Unsupported HTTP method — 501

```sh
curl --max-time 10 -X PUT http://192.168.149.1:8000/state \
  -w "\nHTTP %{http_code}\n"
```

Expected: **501** with Python's HTML error body, not the usual JSON API error.
The current server does not return 405 for this case. The app sends only its
implemented GET/POST requests.

### Explicitly not tested

- **503 — unavailable/busy/timed-out controller: not tested.** This requires
  that controller condition or controlled fault injection. A wrong port or a
  stopped server does not generate an HTTP 503 response.
- **500 — unexpected SDK/server failure: not tested.** Invalid form values do
  not generate this response. Do not disconnect hardware during movement to
  manufacture a failure.

No fault-injection commands for 500 or 503 are included in this physical-robot
walkthrough. If either occurs naturally, save the response and server traceback.
During a failed Connect, the app displays the API error. If the failure is in
readback after an acknowledged command, the app displays the generic readback
failure message instead. An HTTP API error keeps the connection status Connected;
a transport failure sets it to Not connected.

## 5. Additional behavior checks

- **B1. Repeated readback:** perform 20 sequential J6 step commands, alternating
  + and −. Wait for each to finish. Each command should produce one POST 204
  followed by one state GET 200, without EOF failures or duplicate movements.
- **B2. Draft refresh:** edit two joint fields without submitting, then press
  Done on one. After successful readback, all joint and XYZ drafts should show
  reported values, including replacement of the unsent edit.
- **B3. Identical-value refresh:** edit another joint or XYZ field without
  submitting it, then submit a joint whose target already matches the reported
  angle. Even unchanged readings must replace the unsent drafts.
- **B4. Operation exclusion:** verify movement buttons, angle inputs, XYZ inputs,
  and submission remain disabled until the active command/readback finishes.
- **B5. Recovery after rejection:** after a 409 or 422, send a valid command.
  It should succeed without reconnecting.
- **B6. Recovery after transport loss:** restore the correct port/Wi-Fi and tap
  Connect. State should load again; reconnecting does not retry a past movement.

## 6. Execution record

Record each actual result and attach relevant logs before checking its box.
An unchecked item means execution has not been recorded, not that it passed.
For a conditional movement test that cannot be performed, record the reason
and leave its checkbox unchecked.

- Test date/device/app version: ______________________________
- Robot server version: ______________________________________
- Initial pose / verified XYZ target: _________________________
- Server log location: _______________________________________

- [ ] S1: Connect / state 200 — actual result: __________________
- [ ] S2: Single angle 204 → 200 — actual result: ________________
- [ ] S3: All angles 204 → 200 — actual result: __________________
- [ ] S4: Increase/decrease 204 → 200 — actual result: ____________
- [ ] S5: Reachable XYZ 204 → delay → 200 — actual result: ________
- [ ] S6: Unchanged target 204 → 200 — actual result: _____________
- [ ] F1: Upper/lower limit 409 — actual result: _________________
- [ ] F2: Unreachable XYZ 422 — actual result: ___________________
- [ ] F3: Connection failure, no HTTP response — actual: _________
- [ ] F4: Acknowledged command / failed readback — actual: ________
- [ ] F5: Local validation, no request — actual result: __________
- [ ] Curl: Reference step and state — actual result: ___________
- [ ] Curl: Partial angle batch 204 — actual result: _____________
- [ ] Curl: Invalid values / whole-batch rejection 400 — actual: _
- [ ] Curl: Malformed JSON 400 — actual result: _________________
- [ ] Curl: Unknown joint / removed routes 404 — actual: _________
- [ ] Curl: Body-reception timeout 408 — actual result: __________
- [ ] Curl: Unsupported method 501 — actual result: ______________
- [ ] B1: Twenty alternating command/readback cycles — actual: ___
- [ ] B2: Successful readback replaces all drafts — actual: ______
- [ ] B3: Identical-value readback refreshes drafts — actual: _____
- [ ] B4: Active operation excludes other movements — actual: ____
- [ ] B5: Recovery after rejection — actual result: _____________
- [ ] B6: Recovery after transport loss — actual result: _________
- [ ] 503 unavailable/busy/timed-out controller — **not tested**.
- [ ] 500 unexpected SDK/server failure — **not tested**.
