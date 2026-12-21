# SimDashboard

**A live racing dashboard for Assetto Corsa Competizione (ACC) and Assetto Corsa EVO. Open it in a browser on your phone, tablet, or second monitor.**

Start SimDash on your gaming PC, scan the QR code, and head out on track. The dashboard shows your gear, speed, engine RPM, and lap time. When you leave the session, the standby video resumes. All you need on your phone is a browser.

| Gear | Speed | Engine speed | Lap time | Delta |
|:----:|:-----:|:------------:|:--------:|:-----:|
| **4** | **155 km/h** | **6,847 RPM** | **1:28.778** | **−0.312 s** |

*Sample readings from a single telemetry frame.*

[Quick start](#quick-start) · [Telemetry](#telemetry) · [Architecture](#architecture) · [Build](#build) · [Troubleshooting](#troubleshooting)

## Quick start

Run SimDash on the same **Windows PC** as your simulator. To run from source, install **JDK 25**. The project includes the Maven Wrapper.

If you already have a packaged build, launch `SimDash.exe` and skip to step 2.

1. Open PowerShell in the directory containing `pom.xml` and run the following command.

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

2. Wait for the console to print the dashboard URL. On the gaming PC, open [localhost:8080/dashboard.html](http://localhost:8080/dashboard.html).
3. To use a phone or tablet, connect it to the same local network as your PC. Scan the QR code in the console or enter the URL next to `Дашборд для телефона` (mobile dashboard).
4. Start a session in ACC or AC EVO and drive onto the track. SimDash automatically detects the active simulator. The first readings may take a few seconds to appear.

Keep the console open while you drive.

> On a phone, `localhost` points to the phone itself. Use the PC address in the QR code. SimDash serves the dashboard without authentication, so use it on a trusted local network.

## Telemetry

| Dashboard reading | ACC | AC EVO |
| --- | :---: | :---: |
| Speed, RPM, and gear | ✓ | ✓ |
| TC, TCC, and ABS levels, plus engine map (MAP) | ✓ | ✓ |
| Current lap time and delta | ✓ | ✓ |
| Fuel per lap and total fuel used | ✓ | ✓ |
| Coolant temperature | ✓ | ✓ |
| Oil temperature | — | ✓ |

The table shows which fields each adapter reads. Availability varies by car and simulator version. Neither adapter currently supplies APS, S12, or gearbox temperature.

During a session, **0** means the simulator reported zero. A dash (**—**) means a reading is missing or failed validation. The gear indicator shows **N** for neutral and **R** for reverse.

## Architecture

```mermaid
flowchart TD
    ACC["Assetto Corsa Competizione"] -->|Shared Memory| A["AccSharedMemorySource"]
    EVO["Assetto Corsa EVO"] -->|Shared Memory| B["AcEvoSharedMemorySource"]
    A -->|GameSource| L["TelemetryLoop"]
    B -->|GameSource| L
    L -->|TelemetryDashBoard| W["TelemetryWebSocketHandler"]
    W -->|JSON over WebSocket| D["Desktop or mobile browser"]
```

Each simulator uses a different Windows shared memory layout. SimDash reads these layouts through Java Native Access (JNA) and maps the readings to a common Java record, `TelemetryDashBoard`. For example, the ACC adapter reads four bytes for the traction control level, while the EVO adapter reads one. The browser receives the same `tc` field either way.

- **Waiting.** Every 2.5 seconds, `TelemetryLoop` checks the available sources and sends `WAITING` to connected clients.
- **On track.** The loop requests a frame from the active source every 33 ms, or about 30 times per second. The WebSocket handler broadcasts each frame to connected browsers.
- **Leaving the track.** The loop calls `disconnect()` to release the shared memory mappings and resumes checking for an active session.

### From shared memory to the speed display

Both adapters read four bytes at offset 28 in the `physics` block. The `readSpeedKmh()` method interprets those bytes as a `float`, checks that the speed falls within 0–600 km/h, and rounds it to the nearest integer. A reading of `154.7` becomes `155` before it reaches the browser.

The `/ws/telemetry` WebSocket endpoint sends JSON text messages. This abbreviated frame corresponds to the sample readings above.

```json
{
  "state": "RACING",
  "gear": 4,
  "speedKmh": 155,
  "rpm": 6847.0,
  "lapTime": 88778,
  "diff": -312
}
```

The JavaScript client converts milliseconds into a lap time of `1:28.778` and a delta of `-0.312` seconds. If the connection drops, the client tries to reconnect automatically.

### Adding a simulator

1. Create a class that implements `GameSource` and annotate it with `@Component`.
2. Use `isAvailable()` to check whether the source is accessible and `isInRace()` to detect an active session.
3. In `record()`, return a `TelemetryDashBoard` using the existing units and gear numbering. Use `null` for unavailable readings where the field allows it.
4. Release any resources held by the adapter in `disconnect()`.

Spring injects the list of `GameSource` implementations into the `TelemetryLoop` constructor. If the existing fields cover the new simulator, the polling loop and browser UI can stay unchanged.

## Build

To run the Spring context test and build the JAR, use PowerShell in the project directory.

```powershell
.\mvnw.cmd clean package
```

To package the Windows application, close any running instance of SimDash and make sure the JDK's `jpackage` command is on your `PATH`.

```powershell
.\build-exe.bat
```

The script recreates the `build-tmp` and `release` directories, builds the JAR with tests skipped, and creates `release\SimDash\SimDash.exe`. To move the application to another PC, copy the entire `release\SimDash` directory, including the `app` and `runtime` subdirectories.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| The dashboard opens on the PC but not on the phone | Check that both devices are on the same network and that Windows Firewall allows inbound connections on port 8080 for the private network. |
| The camera cannot scan the QR code | Open the PNG file at the path printed in the console or enter the mobile URL manually. |
| The standby video keeps playing | Drive onto the track. After a few seconds, check the console for `ЗАЕЗД` (session started). |
| The browser still shows the previous dashboard | Stop the old process, launch the new build, and scan the new QR code. |
| Maven cannot delete the EXE | Close the running instance of SimDash and retry the build. |

### If the QR code points to the wrong address

When your PC has multiple network adapters, SimDash may select an address your phone cannot reach. Run `ipconfig` to find the IPv4 address of the active adapter. In `src/main/resources/application.yaml`, add the following top-level section alongside `spring`, replacing the example address with your PC's address.

```yaml
simdash:
  host: "192.168.1.42"
```

This setting controls the address in the mobile URL and QR code. Restart the application if you run it from source, or rebuild the Windows package if you use the EXE.
