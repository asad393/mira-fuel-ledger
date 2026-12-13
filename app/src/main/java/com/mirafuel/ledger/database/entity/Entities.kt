package com.mirafuel.ledger.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TripCategory(val displayName: String, val isShared5050: Boolean) {
    PERSONAL("Personal", false),
    OFFICE_SELF("Office Self", false),
    CAR_POOLING("Car Pooling", true)
}

enum class FuelCalculationMethod {
    DIRECT_ECU,
    MAF_ESTIMATED,
    MAP_ESTIMATED,
    CALIBRATED_MODEL
}

enum class ConfidenceLevel {
    HIGH,       // Direct ECU 015E or Calibrated MAF with full trims
    MEDIUM,     // Uncalibrated MAF or Calibrated Speed Density
    LOW,        // Uncalibrated Speed Density or partial sensor dropouts
    INCOMPLETE  // Significant OBD/GPS gaps or manual override
}

enum class SensorAvailabilityStatus {
    SUPPORTED,
    UNSUPPORTED,
    NOT_TESTED,
    COMMUNICATION_ERROR,
    CURRENTLY_UNAVAILABLE
}

enum class DataQuality {
    VALID,
    STALE,
    INTERPOLATED_SMALL_GAP,
    COMMUNICATION_ERROR,
    INVALID
}

enum class SegmentType {
    DRIVING,
    STATIONARY_IDLE,
    ECO_IDLE_STOP,
    OBD_INTERRUPTED,
    PARKED_WAIT
}

enum class BluetoothTransportType {
    CLASSIC_SPP,
    BLE_GATT,
    SIMULATED,
    UNKNOWN
}

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val manufacturer: String = "Daihatsu",
    val model: String = "Mira e:S",
    val modelYear: Int = 2014,
    val chassisCode: String = "LA300S (unconfirmed)",
    val displacementCc: Int = 658,
    val fuelType: String = "Petrol",
    val calibrationId: String = "7H41M10",
    val cvn: String = "1244FA0A00000000",
    val expectedProtocol: String = "ISO 15765-4 CAN (11-bit, 500 kbaud)",
    val preferredEcuAddress: String = "7E8",
    val isActive: Boolean = true
)

@Entity(tableName = "obd_adapters")
data class OBDAdapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val macAddress: String,
    val transportType: BluetoothTransportType,
    val detectedProtocol: String? = null,
    val ecuResponseAddress: String = "7E8",
    val timeoutMs: Int = 2000,
    val retryCount: Int = 3,
    val lastConnectedAtMs: Long? = null,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "supported_sensors",
    primaryKeys = ["vehicleId", "pid"],
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SupportedSensorEntity(
    val vehicleId: Long,
    val pid: String,
    val name: String,
    val unit: String,
    val status: SensorAvailabilityStatus,
    val lastTestedAtMs: Long,
    val ecuSourceAddress: String = "7E8"
)

@Entity(
    tableName = "sensor_readings",
    indices = [
        Index(value = ["tripId", "timestampMs"]),
        Index(value = ["pid", "timestampMs"])
    ]
)
data class SensorReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long? = null,
    val timestampMs: Long,
    val pid: String,
    val rawResponse: String,
    val parsedValue: Double?,
    val unit: String,
    val dataQuality: DataQuality,
    val sourceEcuAddress: String
)

@Entity(
    tableName = "trips",
    indices = [
        Index(value = ["startTimestampMs"]),
        Index(value = ["category", "startTimestampMs"])
    ]
)
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long = 1L,
    val startTimestampMs: Long,
    val endTimestampMs: Long? = null,
    val category: TripCategory,
    val classificationConfirmed: Boolean = true,
    val distanceKm: Double = 0.0,
    val durationSeconds: Long = 0L,
    val ecoIdleStoppedSeconds: Long = 0L,
    val stationaryIdleSeconds: Long = 0L,
    val estimatedFuelLitres: Double = 0.0,
    val calculationMethod: FuelCalculationMethod = FuelCalculationMethod.MAP_ESTIMATED,
    val fuelPricePerLitre: Double,
    val fuelExpensePkr: Double = 0.0,
    val confidenceLevel: ConfidenceLevel = ConfidenceLevel.LOW,
    val calibrationVersion: Int = 1,
    val isCompleted: Boolean = false,
    val hasIncompleteData: Boolean = false,
    val incompleteReason: String? = null,
    val manualCorrectionNote: String? = null,
    val correctedAtMs: Long? = null,
    val parentMergedFromIds: String? = null,
    val notes: String? = null
)

@Entity(
    tableName = "trip_segments",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId", "startTimestampMs"])]
)
data class TripSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val startTimestampMs: Long,
    val endTimestampMs: Long? = null,
    val segmentType: SegmentType,
    val distanceKm: Double = 0.0,
    val fuelLitres: Double = 0.0,
    val avgRpm: Double? = null,
    val avgSpeedKmh: Double? = null,
    val startLat: Double? = null,
    val startLon: Double? = null,
    val endLat: Double? = null,
    val endLon: Double? = null
)

@Entity(
    tableName = "fuel_calculations",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId", "timestampMs"])]
)
data class FuelCalculationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val timestampMs: Long,
    val deltaSeconds: Double,
    val methodUsed: FuelCalculationMethod,
    val instantaneousFuelRateLph: Double,
    val fuelConsumedLitres: Double,
    val calibrationFactorApplied: Double,
    val confidenceLevel: ConfidenceLevel,
    val detailsJson: String? = null
)

@Entity(
    tableName = "fuel_prices",
    indices = [Index(value = ["effectiveFromMs"])]
)
data class FuelPriceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pricePerLitrePkr: Double,
    val effectiveFromMs: Long,
    val note: String? = null
)

@Entity(
    tableName = "monthly_settlements",
    indices = [Index(value = ["year", "month"], unique = true)]
)
data class MonthlySettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int,
    val month: Int, // 1-12
    val totalCarPoolingLitres: Double,
    val totalCarPoolingExpensePkr: Double,
    val friendSharePkr: Double,
    val ownerSharePkr: Double,
    val totalOfficeSelfLitres: Double,
    val totalOfficeSelfExpensePkr: Double,
    val totalPersonalLitres: Double,
    val totalPersonalExpensePkr: Double,
    val amountPaidByFriendPkr: Double = 0.0,
    val isSettled: Boolean = false,
    val settledAtMs: Long? = null,
    val notes: String? = null
)

@Entity(tableName = "calibration_profiles")
data class CalibrationProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val version: Int,
    val vehicleId: Long = 1L,
    val createdAtMs: Long,
    val volumetricEfficiencyBase: Double = 0.82,
    val petrolDensityGPerL: Double = 745.0,
    val stoichiometricAfr: Double = 14.7,
    val calibrationFactor: Double = 1.0,
    val totalActualLitresSampled: Double = 0.0,
    val totalEstimatedLitresSampled: Double = 0.0,
    val fillUpCount: Int = 0,
    val isCalibrated: Boolean = false,
    val notes: String? = null
)

@Entity(tableName = "fill_up_records")
data class FillUpRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long = 1L,
    val timestampMs: Long,
    val odometerKm: Double,
    val isFullTank: Boolean = true,
    val actualLitresPurchased: Double,
    val obdEstimatedLitresSinceLastFull: Double,
    val pricePerLitrePkr: Double,
    val ratioActualToEstimated: Double,
    val includedInCalibration: Boolean = false,
    val notes: String? = null
)


enum class HealthStatus {
    HEALTHY,
    WATCH,
    WARNING,
    INSUFFICIENT_DATA
}

@Entity(
    tableName = "maintenance_snapshots",
    indices = [Index(value = ["timestampMs"]), Index(value = ["tripId"])]
)
data class MaintenanceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long? = null,
    val timestampMs: Long,
    val overallHealthScore: Int,
    val overallStatus: HealthStatus,
    // 1. Vacuum Leak & Dirty MAF
    val mafVsSdDivergencePct: Double?,
    val avgLtftPct: Double?,
    val mafVacuumStatus: HealthStatus,
    // 2. Catalytic Converter & O2
    val o2UpstreamAmpV: Double?,
    val o2DownstreamAmpV: Double?,
    val catEfficiencyRatio: Double?,
    val catO2Status: HealthStatus,
    // 3. EGR Sticking
    val avgEgrErrorPct: Double?,
    val peakEgrErrorPct: Double?,
    val egrStatus: HealthStatus,
    // 4. Eco Idle Battery & Alternator
    val minRestartVoltageV: Double?,
    val avgChargingVoltageV: Double?,
    val batteryAlternatorStatus: HealthStatus,
    // 5. Karachi Eco-Driving & Rupee Savings
    val ecoDrivingScore: Int,
    val ecoIdleSavedPkr: Double,
    val stationaryIdleBurnedPkr: Double,
    val hardPedalEvents: Int,
    val activeWarnings: String,
    val summaryNote: String
)
