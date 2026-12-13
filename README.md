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

## 2. Package Architecture (`com.mirafuel.ledger`)

- `bluetooth`: Classic SPP (`00001101-...`) and BLE GATT (`FFE0`/`FFF0`/`E7810A71-...`) transports with automatic transport detection and dual-mode fallback.
- `obd`: `Elm327Client` AT initialization (`ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATH1`, `ATSP6` with `ATSP0` fallback), `CanFrameParser` (single-frame + ISO-TP multi-frame), `ObdPidDecoder` (Mode 01 `0100`/`0120`/`0140`/`0160` bitmaps + 20+ PIDs), and `SimulatedElm327Transport` (Dataset A, Dataset B, and Karachi Eco Idle commute).
- `ecu`: `EcuSessionManager` persisting discovered `SupportedSensorEntity` statuses (`SUPPORTED`, `UNSUPPORTED`, `NOT_TESTED`, `COMMUNICATION_ERROR`, `CURRENTLY_UNAVAILABLE`).
- `sensors`: `SensorRepository` polling only supported PIDs and persisting raw `SensorReadingEntity` rows.
- `fuel`: `FuelCalculationEngine` with strict priority:
  1. `DIRECT_ECU` (PID `015E`) timestamp-based trapezoidal integration
  2. `MAF_ESTIMATED` (PID `0110`) with `0144` equivalence ratio / open-loop handling & non-double-counted trims
  3. `MAP_ESTIMATED` (Speed Density for 658 cc 4-stroke using `010B` MAP + `010C` RPM + configurable VE)
  4. `CALIBRATED_MODEL` applying multi-fill-up calibration factor
- `gps`: `GpsTracker` + `GpsDistanceFilter` (Haversine distance, accuracy <= 35 m, stationary drift suppression, jump rejection).
- `trips`: `EcoIdleStateMachine` (distinguishes stationary idle, Eco Idle `RPM=0` auto-stop, signal restart, OBD dropout, and parked engine-off), `TripManager` (crash recovery, edit, split, merge, audit trail), and `TripTrackingService` (Android Foreground Service).
- `accounting`: `AccountingEngine` & `AccountingRepository` (50/50 Office split, Personal exclusion, historical petrol price per trip, monthly settlement).
- `calibration`: `CalibrationManager` (full-tank fill-up workflow with minimum sample guard).
- `reports`: `ReportGenerator` (Daily/Weekly/Monthly summaries, CSV export, and offline OpenXML `.xlsx` export).
- `database`: `MiraFuelDatabase` (Room SQLite with 11 entities + migration scaffolding).
- `ui`: Jetpack Compose Material 3 screens (`DashboardScreen`, `TripsScreen`, `FinancialsScreen`, `DiagnosticsScreen`).

---

## 3. Build & APK Generation Instructions

> **Note on Sandbox Environment:** This project was authored in an offline Linux environment without the Android SDK, Gradle distribution, or internet access to Maven/Google repositories, so Gradle compilation and APK packaging must be run on a machine with Android Studio / Android SDK installed.

### Prerequisites
- **Android Studio Ladybug (2024.2+)** or newer with **JDK 17**
- **Android SDK Platform 35** (`compileSdk = 35`, `minSdk = 26`)

### Build Steps
1. Open `MiraFuelLedger/` in Android Studio (it will download Gradle 8.9 and dependencies automatically).
2. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
3. Build Debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`
   The GitHub Actions APK is also a debug build. Android only allows an in-place update when the signing certificate matches the installed app; debug signing keys are not guaranteed to persist across hosted runners. For reliable upgrades, sign every build with the same private release keystore. If the original signing key is unavailable, Android requires uninstalling the old app before installing a differently signed APK.
4. Build Release APK (configure your keystore in `app/build.gradle.kts` `signingConfigs` first):
   ```bash
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`

---

## 4. Connecting to Your 2014 Daihatsu Mira e:S

1. **Plug in the ELM327 Adapter**: Locate the 16-pin OBD-II port under the driver-side dashboard of your Mira e:S and seat the Bluetooth ELM327 adapter firmly.
2. **Turn Ignition to ON (or Start Engine)**: Ensure the instrument cluster is powered so the `7E8` ECU responds on the 500 kbaud CAN bus.
3. **Pair in Android Settings**: Pair the adapter (usually named `OBDII`, `ELM327`, or `Vgate`, PIN `1234` or `0000`).
4. **Launch Mira Fuel Ledger**:
   - Grant **Bluetooth**, **Precise Location**, and **Notifications** permissions.
   - Disable battery optimization for **Mira Fuel Ledger** so background GPS + OBD recording is not killed during Karachi commutes.
   - Open the **OBD/Cal** tab, tap your paired adapter, and wait for `ECU: ISO 15765-4 CAN (11-bit, 500 kbaud) @ 7E8`.
   - Review the **ECU Sensor Availability** list to see whether your ECU supports `015E` (Direct Fuel Rate) or `0110` (MAF), or falls back to `010B` + `010C` Speed Density.
5. **Track a Journey**:
   - On the **Drive** tab, tap **OFFICE TRIP (50/50 Split)** or **PERSONAL TRIP (100% Mine)**.
   - During **Eco Idle** stops at traffic signals, the app will display the `ECO IDLE STOP` badge and pause fuel accumulation without ending your trip.
   - Tap **End Trip** when parked (or let the configurable 5-minute parked timeout close the trip automatically).
6. **Calibrate with Real Fill-Ups**:
   - Fill your tank to full, record the odometer in **OBD/Cal -> Full-Tank Calibration**, drive normally, and refill to full again. After 2+ full-tank fill-ups, the app applies a weighted calibration factor to improve Speed Density / MAF accuracy.

---

## 5. Hardware Testing Limitations

- Physical Bluetooth RFCOMM / BLE GATT communication with your specific ELM327 dongle and live 2014 Daihatsu Mira e:S ECU (`7H41M10`) requires on-vehicle testing.
- Use **Connect Mira e:S Simulator** in the **OBD/Cal** tab to test the full UI, Eco Idle transitions, and Dataset A/B sensor parsing before connecting to the car.
