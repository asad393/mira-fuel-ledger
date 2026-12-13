# Mira Fuel Ledger

Production-quality native Android application (Kotlin + Jetpack Compose + Room + Hilt) built specifically for a **2014 Daihatsu Mira e:S (658 cc petrol, likely LA300S)** to measure journey-by-journey fuel consumption via a **Bluetooth ELM327 OBD-II adapter** and **GPS**, and split **Office** commuting expenses **50/50** while keeping **Personal** journeys strictly separate.

---

## 1. Confirmed Vehicle & ECU Profile

| Parameter | Value |
|---|---|
| Vehicle | 2014 Daihatsu Mira e:S (JDM, 658 cc petrol, ~LA300S) |
| Protocol | ISO 15765-4 CAN (11-bit ID, 500 kbaud) |
| Functional Request ID | `7DF` |
| Observed ECU Address | `7E8` (detected dynamically via `ATH1`) |
| Calibration ID / CVN | `7H41M10` / `1244FA0A00000000` |

---

## 2. What's new in 1.4.0

See [CHANGELOG.md](CHANGELOG.md). In short: a build fix and a sensor-mapping fix, **predictive maintenance v2** (per-trip health features from all sensors, cross-trip trends with km/days-to-limit projections, Mode 06 ECU self-tests, service schedule), a 5-tab redesign, a month-by-month ledger with a WhatsApp settlement message, trip details, backup/restore and a much richer simulator.

### How predictive maintenance works

1. **Collect.** During a trip every PID the ECU supports is polled in tiers (1 s / 3 s / 10 s), and every raw response is stored.
2. **Distil.** When the trip ends, `DriveFeatureExtractor` turns the raw log into ~50 condition-normalised features, each measured in one operating state: warm idle, warm cruise, high load, engine off (Eco Idle), cold start. Raw logs can then be pruned; features are kept forever.
3. **Learn & project.** `HealthTrendAnalyzer` learns *this car's* baseline, smooths with an EWMA, scores 13 components against Mira e:S limits, and fits a robust Theil–Sen trend (Kendall τ for consistency) against km driven to project **km and days until a warning limit**. Logging a service (e.g. throttle-body clean, new battery) resets that part's baseline.
4. **Fuse.** Mode 06 self-test margins (catalyst, O2, per-cylinder misfire), readiness monitors and DTCs are folded in.
5. **Explain.** Each component card shows the evidence, a trend chart with limits, and a plain-language next step.

| Component | Main signals |
|---|---|
| Alternator & charging | Charging V at warm idle / cruise, voltage instability |
| 12 V battery (Eco Idle) | Engine-off V during Eco Idle stops, restart dip |
| Cooling | Coolant at cruise (thermostat), peak in traffic (fan), warm-up rate |
| Spark plugs & ignition | Warm-idle RPM roughness, timing retard under load, Mode 06 misfire counts |
| Fuel trims & vacuum | LTFT, idle-vs-cruise trim gap (vacuum leak), trim under load (fuel delivery) |
| Throttle body | Idle throttle opening and load vs baseline (carbon build-up) |
| O2 sensor / catalyst | Upstream activity and swing, downstream/upstream activity ratio, Mode 06 |
| Air filter & intake | Full-throttle MAP deficit vs baro, intake heat soak |
| Engine vacuum, EGR, fuel economy | Warm-idle MAP, EGR error, km/L vs baseline |

## 3. Package Architecture (`com.mirafuel.ledger`)

- `bluetooth`: Classic SPP and BLE GATT transports, `BluetoothAdapterManager`, **`ObdConnectionManager`** (connect, remember adapter, auto-reconnect).
- `obd`: `Elm327Client` (AT init, PID discovery, Mode 01/03/04/06/07/09/0A), `CanFrameParser` (ISO-TP), `ObdPidDecoder`, **`Mode06Decoder`** (+ readiness), `DtcDecoder`, `SimulatedElm327Transport` (4 scenarios).
- `ecu`: `EcuSessionManager`.
- `sensors`: `SensorRepository` (tiered polling, live history buffer, dropout detection), **`PollScheduler`**, `SnapshotMapper`, `LiveSensorSnapshot`.
- `fuel`: `FuelCalculationEngine` (015E → MAF → speed-density → calibrated).
- `trips`: `EcoIdleStateMachine`, `TripManager`, `TripTrackingService`.
- `maintenance`: **`engine/`** (pure, unit-tested: `DriveFeatureExtractor`, `HealthTrendAnalyzer`, `Narratives`, `ServiceSchedule`, `Stats`), `PostTripAnalyzer`, `HealthRepository`, legacy per-trip `PredictiveMaintenanceEngine`.
- `garage`: odometer + service log. `settings`: `AppSettings`. `backup`: `BackupManager`. `notifications`: `MaintenanceNotifier`.
- `accounting` / `ledger`: 50/50 engine, monthly settlement, `SettlementText`.
- `calibration`, `reports`, `database` (Room v3, migration 2→3 keeps all data).
- `ui`: Compose Material 3 — `DriveScreen`, `TripsScreen`, `TripDetailScreen`, `HealthScreen` (+ `SensorsPanel`), `LedgerScreen`, `GarageScreen`, shared `components`.

## 4. Building

### GitHub Actions (recommended)
Push the contents of this folder as the repository root. `.github/workflows/build-apk.yml` runs the unit tests, builds the debug APK, and attaches it as the **MiraFuelLedger-v1.4.0-debug-apk** artifact on the run page. If tests fail, a **unit-test-report** artifact is uploaded instead.

### Locally
- Android Studio Ladybug (2024.2+) with JDK 17 and SDK Platform 35: open this folder; Studio uses Gradle 8.9 from `gradle/wrapper/gradle-wrapper.properties`.
- Command line with Gradle 8.9 installed: `gradle testDebugUnitTest assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
- Release: configure a signing config in `app/build.gradle.kts`, then `gradle assembleRelease`.

Upgrading from 1.3.0 keeps all trips, payments and calibration (Room migration 2→3). On first launch the app builds health features from any raw sensor logs you already have.

## 5. Connecting to Your 2014 Daihatsu Mira e:S

1. **Plug in the ELM327 Adapter**: Locate the 16-pin OBD-II port under the driver-side dashboard of your Mira e:S and seat the Bluetooth ELM327 adapter firmly.
2. **Turn Ignition to ON (or Start Engine)**: Ensure the instrument cluster is powered so the `7E8` ECU responds on the 500 kbaud CAN bus.
3. **Pair in Android Settings**: Pair the adapter (usually named `OBDII`, `ELM327`, or `Vgate`, PIN `1234` or `0000`).
4. **Launch Mira Fuel Ledger**:
   - Grant **Bluetooth**, **Precise Location**, and **Notifications** permissions.
   - Disable battery optimization for **Mira Fuel Ledger** so background GPS + OBD recording is not killed during Karachi commutes.
   - Open **Garage → Connect**, tap your paired adapter, and wait for **OBD connected** (protocol ISO 15765-4 CAN @ 7E8). The app remembers it and reconnects automatically next time.
   - Tap **Show sensor list** to see whether your ECU supports `015E` (Direct Fuel Rate) or `0110` (MAF), or falls back to `010B` + `010C` Speed Density.
   - In **Garage → Service**, set the odometer once and log your last oil change, air filter etc.
5. **Track a Journey**:
   - On the **Drive** tab, tap **Car pooling** (50/50), **Office (solo)** or **Personal**.
   - During **Eco Idle** stops at traffic signals, the app will display the `ECO IDLE STOP` badge and pause fuel accumulation without ending your trip.
   - Tap **End trip** (or use the notification action), or let the parked timeout (Garage → Settings, default 5 min) close it automatically.
6. **Calibrate with Real Fill-Ups**:
   - Fill to the auto-cut-off and record it in **Garage → Fuel** (the app fills in the litres it measured since the last full tank). After 2+ full-tank fill-ups the app applies a weighted calibration factor.

---

## 6. Hardware Testing Limitations

- Physical Bluetooth RFCOMM / BLE GATT communication with your specific ELM327 dongle and live 2014 Daihatsu Mira e:S ECU (`7H41M10`) requires on-vehicle testing.
- Use **Garage → Connect → Simulator** to test everything without the car. **Healthy Karachi commute** drives a realistic stop-go cycle; **Worn car (demo warnings)** shows every predictive-maintenance card in action. Simulator trips are tagged SIM, never mix into your real car's health baseline, and can be deleted in one tap (Garage → Settings).
- Health scores are early-warning hints derived from OBD-II data, not a mechanic's diagnosis. Thresholds are tuned for the KF-VE engine and may need adjustment after real-world use.
