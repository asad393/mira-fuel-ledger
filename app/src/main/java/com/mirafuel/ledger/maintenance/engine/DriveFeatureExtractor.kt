package com.mirafuel.ledger.maintenance.engine

import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.fuel.FuelCalculationEngine
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Turns the raw sensor log of one trip into condition-normalised health features.
 *
 * Why condition-normalised: a raw "average LTFT" or "average voltage" over a trip mixes
 * cold start, traffic idle, cruise and full throttle, so two healthy trips can look very
 * different. Each feature here is measured in one well-defined operating state
 * (warm idle, warm cruise, high load, engine off, cold start), which makes trip-to-trip
 * trends meaningful — the basis of the cross-trip predictive models in [HealthTrendAnalyzer].
 */
class DriveFeatureExtractor(
    private val displacementCc: Int = 658,
    private val baseVolumetricEfficiency: Double = 0.82
) {
    private val fuelEngine = FuelCalculationEngine(displacementCc)
    private val displacementM3 = displacementCc / 1_000_000.0

    private object P {
        const val RPM = "010C"; const val SPEED = "010D"; const val MAP = "010B"; const val MAF = "0110"
        const val LOAD = "0104"; const val COOLANT = "0105"; const val STFT = "0106"; const val LTFT = "0107"
        const val TIMING = "010E"; const val IAT = "010F"; const val TPS = "0111"; const val O2UP = "0114"
        const val O2DOWN = "0115"; const val EGR_CMD = "012C"; const val EGR_ERR = "012D"; const val BARO = "0133"
        const val VOLT = "0142"; const val AMBIENT = "0146"; const val PEDAL = "0149"; const val FSS = "0103"
    }

    fun extract(
        tripId: Long,
        timestampMs: Long,
        readings: List<SensorReadingEntity>,
        distanceKm: Double,
        durationSec: Long,
        fuelLitres: Double,
        odometerKm: Double? = null
    ): DriveFeatureEntity {
        val ix = SeriesIndex(readings)
        val kmPerL = if (fuelLitres > 0.05 && distanceKm > 0.2) distanceKm / fuelLitres else null

        val baseKey = when {
            ix.has(P.RPM) -> P.RPM
            ix.has(P.SPEED) -> P.SPEED
            else -> null
        }
        if (baseKey == null) {
            return DriveFeatureEntity(
                tripId = tripId, timestampMs = timestampMs, odometerKm = odometerKm,
                distanceKm = distanceKm, durationSec = durationSec, fuelLitres = fuelLitres,
                kmPerL = kmPerL, sampleCount = readings.size, ecoScore = 0
            )
        }

        val baseTimes = ix.times(baseKey)
        val firstTs = baseTimes.first()

        // Barometric reference for the wide-open-throttle intake-restriction test.
        val baro = Stats.median(ix.all(P.BARO))
            ?: Stats.median(engineOffMap(ix))
            ?: 101.3

        // Engine (re)start instants: voltage right after a crank is a battery metric,
        // not a charging metric, so it is excluded from the charging features.
        val restarts = restartTimes(ix)
        fun afterRestart(t: Long) = restarts.any { t >= it && t - it <= 5_000L }

        // Accumulators
        val idleRpm = ArrayList<Double>(); val idleMap = ArrayList<Double>(); val idleTps = ArrayList<Double>()
        val idleLoad = ArrayList<Double>(); val idleStft = ArrayList<Double>(); val idleTrim = ArrayList<Double>()
        val idleTiming = ArrayList<Double>(); val idleVolt = ArrayList<Double>()
        val cruiseStft = ArrayList<Double>(); val cruiseTrim = ArrayList<Double>(); val cruiseTiming = ArrayList<Double>()
        val cruiseVolt = ArrayList<Double>(); val cruiseCoolant = ArrayList<Double>(); val cruiseIat = ArrayList<Double>()
        val highTrim = ArrayList<Double>(); val highTiming = ArrayList<Double>()
        val warmLtft = ArrayList<Double>(); val runningVolt = ArrayList<Double>(); val wotDeficit = ArrayList<Double>()
        val mafDiv = ArrayList<Double>(); val idleCoolant = ArrayList<Double>()
        var runningSec = 0.0; var idleSec = 0.0; var highLoadSec = 0.0; var warmSec = 0.0
        var overRevSec = 0.0; var above105Sec = 0.0; var maxRpm = 0.0

        for (i in baseTimes.indices) {
            val t = baseTimes[i]
            val dt = if (i + 1 < baseTimes.size) ((baseTimes[i + 1] - t) / 1000.0).coerceIn(0.0, 5.0) else 1.0
            val rpm = ix.at(P.RPM, t, 2500) ?: continue
            val running = rpm > 400.0
            if (!running) continue
            maxRpm = max(maxRpm, rpm)
            runningSec += dt

            val speed = ix.at(P.SPEED, t, 2500) ?: 0.0
            val coolant = ix.at(P.COOLANT, t, 15_000)
            val load = ix.at(P.LOAD, t, 2500)
            val tps = ix.at(P.TPS, t, 2500)
            val pedal = ix.at(P.PEDAL, t, 2500)
            val map = ix.at(P.MAP, t, 2500)
            val stft = ix.at(P.STFT, t, 2500)
            val ltft = ix.at(P.LTFT, t, 6000)
            val timing = ix.at(P.TIMING, t, 4000)
            val volt = ix.at(P.VOLT, t, 4000)?.takeIf { !afterRestart(t) }
            val fss = ix.at(P.FSS, t, 6000)?.toInt()
            val accel = speedDerivative(ix, t)

            val minutesRunning = (t - firstTs) / 60_000.0
            val warm = if (coolant != null) coolant >= 75.0 else minutesRunning >= 8.0
            if (warm) warmSec += dt
            if (coolant != null && coolant > 105.0) above105Sec += dt
            if (rpm > 4500.0) overRevSec += dt

            val idle = rpm < 1300.0 && speed <= 2.0
            val decel = (map != null && map < 25.0 && rpm > 1400.0) ||
                (pedal != null && pedal < 1.0 && speed > 20.0 && rpm > 1600.0)
            val highLoad = (load ?: 0.0) > 70.0 || (tps ?: 0.0) > 60.0 || (pedal ?: 0.0) > 60.0
            val cruise = speed in 25.0..95.0 && !highLoad && !decel && abs(accel ?: 0.0) < 4.0
            val closedLoop = if (fss != null) (fss == 2 || fss == 16) else (warm && !highLoad && !decel)
            val trim = if (stft != null) stft + (ltft ?: 0.0) else null

            if (idle) idleSec += dt
            if (highLoad) highLoadSec += dt
            if (volt != null) runningVolt.add(volt)
            if (idle && warm && coolant != null) idleCoolant.add(coolant)

            if (warm && closedLoop && ltft != null) warmLtft.add(ltft)

            if (idle && warm) {
                idleRpm.add(rpm)
                map?.let { idleMap.add(it) }
                tps?.let { idleTps.add(it) }
                load?.let { idleLoad.add(it) }
                timing?.let { idleTiming.add(it) }
                volt?.let { idleVolt.add(it) }
                if (closedLoop) {
                    stft?.let { idleStft.add(it) }
                    trim?.let { idleTrim.add(it) }
                }
            }
            if (cruise && warm) {
                timing?.let { cruiseTiming.add(it) }
                volt?.let { cruiseVolt.add(it) }
                if (minutesRunning > 10.0) coolant?.let { cruiseCoolant.add(it) }
                if (closedLoop) {
                    stft?.let { cruiseStft.add(it) }
                    trim?.let { cruiseTrim.add(it) }
                }
                val iat = ix.at(P.IAT, t, 6000)
                val amb = ix.at(P.AMBIENT, t, 30_000)
                if (iat != null && amb != null) cruiseIat.add(iat - amb)
            }
            if (highLoad && warm) {
                trim?.let { highTrim.add(it) }
                timing?.let { highTiming.add(it) }
            }
            val wot = (tps ?: 0.0) > 70.0 || (pedal ?: 0.0) > 70.0
            if (wot && rpm > 3000.0 && map != null) wotDeficit.add(baro - map)

            // MAF plausibility vs speed-density model (only when the ECU reports MAF).
            if (warm && (idle || cruise) && map != null) {
                val maf = ix.at(P.MAF, t, 2500)
                if (maf != null && maf > 0.3) {
                    val iat = ix.at(P.IAT, t, 10_000) ?: 36.0
                    val rho = (map * 1000.0) / (FuelCalculationEngine.R_SPECIFIC_AIR * (iat + 273.15))
                    val ve = fuelEngine.computeVolumetricEfficiency(baseVolumetricEfficiency, rpm, map)
                    val sd = rho * displacementM3 * (rpm / 60.0) / 2.0 * ve * 1000.0
                    if (sd > 0.3) mafDiv.add((maf - sd) / sd * 100.0)
                }
            }
        }

        // ---------- O2 sensors & catalyst ----------
        val (upActivity, upAmp) = o2Activity(ix, P.O2UP)
        val (downActivity, _) = o2Activity(ix, P.O2DOWN)
        val downMean = warmClosedLoopValues(ix, P.O2DOWN).let { Stats.mean(it) }
        val catIndex = if (upActivity != null && downActivity != null && upActivity > 0.05) {
            (downActivity / upActivity).coerceIn(0.0, 1.5)
        } else null

        // ---------- Cooling ----------
        val coolants = ix.all(P.COOLANT)
        val coolantTimes = ix.times(P.COOLANT)
        val coldStart = coolants.isNotEmpty() && coolants.first() < 55.0
        val warmupRate = if (coldStart) {
            val idx80 = coolants.indexOfFirst { it >= 80.0 }
            if (idx80 > 0) {
                val minutes = (coolantTimes[idx80] - coolantTimes[0]) / 60_000.0
                if (minutes > 0.5) (coolants[idx80] - coolants[0]) / minutes else null
            } else null
        } else null

        // ---------- Electrical ----------
        val engineOffVolts = engineOffVoltages(ix)
        val restartDip = restartDipVoltage(ix)

        // ---------- EGR ----------
        val egrErrs = ArrayList<Double>()
        val egrTimes = ix.times(P.EGR_ERR)
        val egrVals = ix.values(P.EGR_ERR)
        for (k in egrTimes.indices) {
            val cmd = ix.at(P.EGR_CMD, egrTimes[k], 4000)
            if (cmd == null || cmd > 2.0) egrErrs.add(abs(egrVals[k]))
        }

        // ---------- Driving behaviour ----------
        val drive = drivingEvents(ix)
        val idlePct = if (runningSec > 60.0) idleSec / runningSec else null
        val highLoadPct = if (runningSec > 60.0) highLoadSec / runningSec else null
        val eco = ecoScore(drive.harshAccel, drive.harshBrake, overRevSec, idlePct)

        return DriveFeatureEntity(
            tripId = tripId,
            timestampMs = timestampMs,
            odometerKm = odometerKm,
            distanceKm = distanceKm,
            durationSec = durationSec,
            fuelLitres = fuelLitres,
            kmPerL = kmPerL,
            sampleCount = readings.size,
            warmMinutes = warmSec / 60.0,
            coldStart = coldStart,
            idleRpmMean = minSamples(idleRpm, 10) { Stats.mean(it) },
            idleRpmStd = minSamples(idleRpm, 15) { Stats.std(it) },
            idleMapKpa = minSamples(idleMap, 10) { Stats.median(it) },
            idleThrottlePct = minSamples(idleTps, 10) { Stats.median(it) },
            idleLoadPct = minSamples(idleLoad, 10) { Stats.median(it) },
            ltftMean = minSamples(warmLtft, 5) { Stats.mean(it) },
            stftIdleMean = minSamples(idleStft, 10) { Stats.mean(it) },
            stftCruiseMean = minSamples(cruiseStft, 10) { Stats.mean(it) },
            trimIdleTotal = minSamples(idleTrim, 10) { Stats.mean(it) },
            trimCruiseTotal = minSamples(cruiseTrim, 10) { Stats.mean(it) },
            trimHighLoadTotal = minSamples(highTrim, 5) { Stats.mean(it) },
            mafSdDivergencePct = minSamples(mafDiv, 10) { Stats.median(it) },
            timingIdleDeg = minSamples(idleTiming, 5) { Stats.median(it) },
            timingCruiseDeg = minSamples(cruiseTiming, 5) { Stats.median(it) },
            timingHighLoadDeg = minSamples(highTiming, 3) { Stats.median(it) },
            o2UpActivity = upActivity,
            o2UpAmplitudeV = upAmp,
            o2DownActivity = downActivity,
            o2DownMeanV = downMean,
            catIndex = catIndex,
            coolantMaxC = coolants.maxOrNull(),
            coolantCruiseC = minSamples(cruiseCoolant, 3) { Stats.median(it) },
            coolantIdleMaxC = idleCoolant.maxOrNull(),
            warmupRateCPerMin = warmupRate,
            minutesAbove105 = above105Sec / 60.0,
            chargingIdleV = minSamples(idleVolt, 3) { Stats.median(it) },
            chargingCruiseV = minSamples(cruiseVolt, 3) { Stats.median(it) },
            voltageStdRunning = minSamples(runningVolt, 6) { Stats.std(it) },
            engineOffMinV = engineOffVolts.minOrNull(),
            restartDipMinV = restartDip,
            wotMapDeficitKpa = minSamples(wotDeficit, 2) { Stats.median(it) },
            iatRiseC = minSamples(cruiseIat, 3) { Stats.median(it) },
            egrErrAbsMean = minSamples(egrErrs, 3) { Stats.mean(it) },
            harshAccelCount = drive.harshAccel,
            harshBrakeCount = drive.harshBrake,
            overRevSeconds = overRevSec,
            idlePct = idlePct,
            highLoadPct = highLoadPct,
            avgMovingSpeedKmh = drive.avgMovingSpeed,
            maxSpeedKmh = drive.maxSpeed,
            maxRpm = if (maxRpm > 0) maxRpm else null,
            ecoScore = eco
        )
    }

    private inline fun minSamples(xs: List<Double>, n: Int, f: (List<Double>) -> Double?): Double? =
        if (xs.size >= n) f(xs) else null

    private fun speedDerivative(ix: SeriesIndex, t: Long): Double? {
        val ts = ix.times(P.SPEED)
        if (ts.size < 2) return null
        val v1 = ix.at(P.SPEED, t, 2500) ?: return null
        val v0 = ix.at(P.SPEED, t - 1500, 1500) ?: return null
        return v1 - v0
    }

    private fun engineOffMap(ix: SeriesIndex): List<Double> {
        val ts = ix.times(P.MAP); val vs = ix.values(P.MAP)
        val out = ArrayList<Double>()
        for (k in ts.indices) {
            val rpm = ix.at(P.RPM, ts[k], 2500) ?: continue
            if (rpm <= 0.0 && vs[k] > 85.0) out.add(vs[k])
        }
        return out
    }

    /** Values of [pid] sampled when the engine is warm and in closed-loop fuel control. */
    private fun warmClosedLoopValues(ix: SeriesIndex, pid: String): List<Double> {
        val ts = ix.times(pid); val vs = ix.values(pid)
        val out = ArrayList<Double>()
        for (k in ts.indices) {
            val t = ts[k]
            val rpm = ix.at(P.RPM, t, 2500) ?: continue
            if (rpm < 600.0) continue
            val coolant = ix.at(P.COOLANT, t, 20_000)
            if (coolant != null && coolant < 75.0) continue
            val fss = ix.at(P.FSS, t, 6000)?.toInt()
            if (fss != null && fss != 2 && fss != 16) continue
            val map = ix.at(P.MAP, t, 2500)
            if (map != null && map < 25.0 && rpm > 1400.0) continue // decel fuel cut
            out.add(vs[k])
        }
        return out
    }

    /**
     * Narrow-band O2 "activity": share of consecutive samples that cross 0.45 V, plus
     * the 5–95 % voltage swing. With ~1 Hz sampling this under-counts the true switch
     * rate, but the sampling rate is constant so the number is comparable between trips.
     */
    private fun o2Activity(ix: SeriesIndex, pid: String): Pair<Double?, Double?> {
        val v = warmClosedLoopValues(ix, pid)
        if (v.size < 12) return null to null
        var crossings = 0
        for (k in 1 until v.size) if ((v[k - 1] - 0.45) * (v[k] - 0.45) < 0) crossings++
        val activity = crossings.toDouble() / (v.size - 1)
        val amp = (Stats.percentile(v, 0.95) ?: 0.0) - (Stats.percentile(v, 0.05) ?: 0.0)
        return activity to amp
    }

    private fun engineOffVoltages(ix: SeriesIndex): List<Double> {
        val ts = ix.times(P.VOLT); val vs = ix.values(P.VOLT)
        val out = ArrayList<Double>()
        for (k in ts.indices) {
            val rpm = ix.at(P.RPM, ts[k], 2000) ?: continue
            if (rpm <= 0.0) out.add(vs[k])
        }
        return out
    }

    private fun restartTimes(ix: SeriesIndex): List<Long> {
        val rt = ix.times(P.RPM); val rv = ix.values(P.RPM)
        val out = ArrayList<Long>()
        for (k in 1 until rt.size) if (rv[k - 1] <= 0.0 && rv[k] > 300.0) out.add(rt[k - 1])
        return out
    }

    /** Lowest voltage seen within 4 s after each engine restart (Eco Idle restart or key start). */
    private fun restartDipVoltage(ix: SeriesIndex): Double? {
        val rt = ix.times(P.RPM); val rv = ix.values(P.RPM)
        val vt = ix.times(P.VOLT); val vv = ix.values(P.VOLT)
        if (rt.size < 2 || vt.isEmpty()) return null
        var best: Double? = null
        for (k in 1 until rt.size) {
            if (rv[k - 1] <= 0.0 && rv[k] > 300.0) {
                val start = rt[k - 1]
                val end = rt[k] + 4000
                for (j in vt.indices) {
                    if (vt[j] in start..end) best = min(best ?: vv[j], vv[j])
                }
            }
        }
        return best
    }

    private data class DriveEvents(val harshAccel: Int, val harshBrake: Int, val maxSpeed: Double?, val avgMovingSpeed: Double?)

    private fun drivingEvents(ix: SeriesIndex): DriveEvents {
        val ts = ix.times(P.SPEED); val vs = ix.values(P.SPEED)
        if (ts.isEmpty()) return DriveEvents(0, 0, null, null)
        var accel = 0; var brake = 0
        var lastAccelEvent = Long.MIN_VALUE / 2; var lastBrakeEvent = Long.MIN_VALUE / 2
        var movingSum = 0.0; var movingTime = 0.0
        for (k in 1 until ts.size) {
            val dt = (ts[k] - ts[k - 1]) / 1000.0
            if (dt < 0.4 || dt > 3.5) continue
            val a = ((vs[k] - vs[k - 1]) / 3.6) / dt // m/s²
            if (a > HARSH_ACCEL_MS2 && ts[k] - lastAccelEvent > 4000) { accel++; lastAccelEvent = ts[k] }
            if (a < -HARSH_BRAKE_MS2 && ts[k] - lastBrakeEvent > 4000) { brake++; lastBrakeEvent = ts[k] }
            if (vs[k] > 5.0) { movingSum += vs[k] * dt; movingTime += dt }
        }
        return DriveEvents(
            harshAccel = accel,
            harshBrake = brake,
            maxSpeed = vs.maxOrNull(),
            avgMovingSpeed = if (movingTime > 30) movingSum / movingTime else null
        )
    }

    companion object {
        /** Thresholds tuned for a 658 cc kei car (0–100 km/h in ~15 s ≈ 1.9 m/s² average). */
        const val HARSH_ACCEL_MS2 = 2.5
        const val HARSH_BRAKE_MS2 = 3.5

        fun ecoScore(harshAccel: Int, harshBrake: Int, overRevSec: Double, idlePct: Double?): Int {
            var s = 100.0
            s -= min(25.0, harshAccel * 3.0)
            s -= min(25.0, harshBrake * 4.0)
            s -= min(15.0, overRevSec / 10.0)
            if (idlePct != null && idlePct > 0.20) s -= min(20.0, (idlePct - 0.20) * 60.0)
            return s.toInt().coerceIn(0, 100)
        }
    }
}
