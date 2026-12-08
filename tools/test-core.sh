#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
p=app/src/main/java/com/mirafuel/ledger
out=$(mktemp -d); trap 'rm -rf "$out"' EXIT
kotlinc "$p/obd/Obd.kt" "$p/fuel/Fuel.kt" "$p/gps/Geo.kt" "$p/accounting/Ledger.kt" "$p/calibration/Calibration.kt" "$p/trips/EngineState.kt" "$p/trips/DriveIQ.kt" "$p/accounting/PsoPrice.kt" tools/CoreChecks.kt -include-runtime -d "$out/checks.jar"
java -jar "$out/checks.jar"
