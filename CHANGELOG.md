# Changelog

## 1.4.0 — Predictive maintenance v2, redesign

### Fixed
- **Build error in v1.3.0**: `TripManager.onSensorSnapshot` used `ecuFallbackDistKm` outside the block where it was declared, so the project did not compile.
- **Sensor mapping bug**: barometric pressure, accelerator pedal, upstream O2, timing advance and commanded EGR were all written into the barometric-pressure field. Pedal and O2 values never reached the fuel and health engines.
- Trip polling never requested downstream O2 (0115), EGR error (012D), throttle (0111), etc., so the catalyst and EGR checks almost never had data.
- Stationary-idle seconds were not saved during a trip or after recovering from a restart.
- The trip service kept polling and holding a wake lock after a trip auto-ended.
- O(n²) nearest-sample lookups in the maintenance engine (now binary search).
- CSV/XLSX exports ran on the main thread.
- White flash on launch (light window theme behind a dark UI); the system compass icon was used as the app icon.

### Predictive maintenance v2
- **Tiered polling** of every supported PID: fuel-critical PIDs every second, trims/O2/timing/EGR every 3 s, temperatures/voltage/fuel level every 10 s. Voltage is promoted to every second during Eco Idle stops to catch the restart dip. Unknown PIDs are logged raw for research.
- **Per-trip health features** (`drive_features` table, kept forever): warm-idle RPM/roughness/MAP/throttle/load, fuel trims at idle, cruise and high load, timing under load, O2 activity and swing, catalyst index, coolant cruise/traffic peak/warm-up rate, charging voltage at idle and cruise, engine-off (Eco Idle) and restart-dip voltage, full-throttle MAP deficit (air filter), intake heat soak, EGR error, harsh accel/brake, over-rev, idle share, eco score.
- **Cross-trip trend model**: learns this car's own baseline, smooths with EWMA, scores 13 components against Mira e:S limits, and fits robust Theil–Sen trends with Kendall's τ to project **km and days until a warning limit**.
- **Mode 06** ECU self-tests (catalyst, O2, per-cylinder misfire) read after every trip and stored, with "% of fail limit" margins; **readiness monitors**; **clear codes** (Mode 04) with safeguards.
- **Service log & schedule** (oil, filters, plugs, CVT fluid, coolant, battery…) by km and months, editable intervals; logging a job resets the learned baseline of the parts it affects.
- Maintenance notifications only when something gets worse.
- Simulator trips are tagged and kept out of the real car's baseline.

### New features
- Odometer tracking (set once, trips added automatically).
- Month-by-month ledger, friend payments, **WhatsApp-ready settlement message**, 6-month spend chart, petrol-price history.
- Trip detail screen with speed/RPM/fuel-rate/coolant/voltage traces, time split, health snapshot, split/merge/delete/re-analyse.
- Fill-ups auto-fill the litres the app measured and show real km/L between fill-ups.
- Auto-reconnect to the last adapter; End-trip action and live distance/fuel/cost in the notification; accidental sub-30-second trips are discarded.
- Full database backup and restore; CSV export of trip health features.
- Simulator v2: realistic Karachi stop-go cycle with warm-up, Eco Idle, full-throttle merges, all health PIDs, Mode 06, and a **Worn car** scenario.

### UI / UX
- 5 tabs instead of 6: Drive · Trips · Health · Ledger · Garage.
- Drive: speed gauge, instant and average km/L, live Rs cost, Eco Idle banner, one-tap trip start, this-month money and health summary.
- Health: score ring, predicted issues, expandable component cards with evidence, trend charts and plain-language next steps; live sensor charts; codes and self-tests.
- Consistent design system (cards, KPI tiles, status pills, charts), confirmations for destructive actions, empty states with guidance, permission and battery-optimisation setup card.

### Tests
- 34 unit tests (16 before), including an end-to-end simulator → ELM327 → parser → features → health-model test.
