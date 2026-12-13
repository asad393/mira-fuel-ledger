package com.mirafuel.ledger.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One row per completed trip: condition-normalised features distilled from every raw
 * sensor reading of that trip (warm idle, cruise, high load, cold start...).
 * Raw readings may be pruned after N days; these rows are kept forever and are what the
 * cross-trip trend / remaining-life models run on.
 */
@Entity(
    tableName = "drive_features",
    indices = [
        Index(value = ["tripId"], unique = true),
        Index(value = ["timestampMs"])
    ]
)
data class DriveFeatureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val timestampMs: Long,
    val odometerKm: Double? = null,
    val distanceKm: Double = 0.0,
    val durationSec: Long = 0L,
    val fuelLitres: Double = 0.0,
    val kmPerL: Double? = null,
    val sampleCount: Int = 0,
    val warmMinutes: Double = 0.0,
    val coldStart: Boolean = false,
    // Warm idle
    val idleRpmMean: Double? = null,
    val idleRpmStd: Double? = null,
    val idleMapKpa: Double? = null,
    val idleThrottlePct: Double? = null,
    val idleLoadPct: Double? = null,
    // Fuel trims (warm, closed loop)
    val ltftMean: Double? = null,
    val stftIdleMean: Double? = null,
    val stftCruiseMean: Double? = null,
    val trimIdleTotal: Double? = null,
    val trimCruiseTotal: Double? = null,
    val trimHighLoadTotal: Double? = null,
    val mafSdDivergencePct: Double? = null,
    // Ignition
    val timingIdleDeg: Double? = null,
    val timingCruiseDeg: Double? = null,
    val timingHighLoadDeg: Double? = null,
    // O2 & catalyst
    val o2UpActivity: Double? = null,
    val o2UpAmplitudeV: Double? = null,
    val o2DownActivity: Double? = null,
    val o2DownMeanV: Double? = null,
    val catIndex: Double? = null,
    // Cooling
    val coolantMaxC: Double? = null,
    val coolantCruiseC: Double? = null,
    val coolantIdleMaxC: Double? = null,
    val warmupRateCPerMin: Double? = null,
    val minutesAbove105: Double? = null,
    // Electrical
    val chargingIdleV: Double? = null,
    val chargingCruiseV: Double? = null,
    val voltageStdRunning: Double? = null,
    val engineOffMinV: Double? = null,
    val restartDipMinV: Double? = null,
    // Intake / EGR
    val wotMapDeficitKpa: Double? = null,
    val iatRiseC: Double? = null,
    val egrErrAbsMean: Double? = null,
    // Driving behaviour
    val harshAccelCount: Int = 0,
    val harshBrakeCount: Int = 0,
    val overRevSeconds: Double = 0.0,
    val idlePct: Double? = null,
    val highLoadPct: Double? = null,
    val avgMovingSpeedKmh: Double? = null,
    val maxSpeedKmh: Double? = null,
    val maxRpm: Double? = null,
    val ecoScore: Int = 0
)

/** A maintenance job the owner actually did (oil change, air filter, plugs...). */
@Entity(
    tableName = "service_records",
    indices = [Index(value = ["itemKey", "timestampMs"])]
)
data class ServiceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemKey: String,
    val timestampMs: Long,
    val odometerKm: Double? = null,
    val costPkr: Double? = null,
    val notes: String? = null
)

/**
 * OBD Mode 06 on-board monitor test result. The ECU's own catalyst / O2 / misfire tests
 * with their pass-fail limits; storing them over time shows how close each test is
 * creeping towards its limit long before a DTC is set.
 */
@Entity(
    tableName = "mode06_results",
    indices = [Index(value = ["mid", "tid", "timestampMs"])]
)
data class Mode06ResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val odometerKm: Double? = null,
    val mid: Int,
    val tid: Int,
    val uasid: Int,
    val testValue: Double,
    val minLimit: Double,
    val maxLimit: Double,
    val unit: String,
    val passed: Boolean,
    val limitUsage: Double? = null,
    val ecuAddress: String = "7E8"
)
