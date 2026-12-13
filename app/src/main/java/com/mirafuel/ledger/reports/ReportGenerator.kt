package com.mirafuel.ledger.reports

import android.content.Context
import com.mirafuel.ledger.accounting.AccountingEngine
import com.mirafuel.ledger.accounting.LedgerSummary
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.MaintenanceSnapshotEntity
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.database.entity.TripEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

enum class ReportPeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
    ALL_TIME
}

data class GeneratedReport(
    val period: ReportPeriod,
    val summary: LedgerSummary,
    val trips: List<TripEntity>,
    val averageFuelEconomyKmPerL: Double
)

@Singleton
class ReportGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US)

    fun buildReport(period: ReportPeriod, allTrips: List<TripEntity>, nowMs: Long = System.currentTimeMillis()): GeneratedReport {
        val cutoffMs = when (period) {
            ReportPeriod.DAILY -> nowMs - 24L * 3600_000L
            ReportPeriod.WEEKLY -> nowMs - 7L * 24L * 3600_000L
            ReportPeriod.MONTHLY -> nowMs - 30L * 24L * 3600_000L
            ReportPeriod.ALL_TIME -> 0L
        }
        val filtered = allTrips.filter { it.isCompleted && it.startTimestampMs >= cutoffMs }
        val summary = AccountingEngine.calculateSummary(filtered)
        val avgKmPerL = if (summary.totalLitres > 0.0) summary.totalDistanceKm / summary.totalLitres else 0.0
        return GeneratedReport(period, summary, filtered, avgKmPerL)
    }

    fun exportMaintenanceCsv(snapshots: List<MaintenanceSnapshotEntity>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "mira_predictive_maintenance_log.csv")
        val sb = StringBuilder()
        sb.appendLine("Snapshot ID,ISO Timestamp,Trip ID,Health Score,Overall Status,MAF vs SD (%),Avg LTFT (%),MAF/Vacuum Status,O2 Up Amp (V),O2 Down Amp (V),Cat Eff Ratio,Cat/O2 Status,EGR Avg Err (%),EGR Peak Err (%),EGR Status,Min Restart (V),Avg Charging (V),Battery/Alt Status,Eco Score,Eco Idle Saved (PKR),Idle Burned (PKR),Hard Pedal Events,Warnings")
        for (s in snapshots) {
            sb.appendLine(
                listOf(
                    s.id,
                    isoFmt.format(Date(s.timestampMs)),
                    s.tripId ?: "ON_DEMAND",
                    s.overallHealthScore,
                    s.overallStatus.name,
                    s.mafVsSdDivergencePct?.let { "%.2f".format(Locale.US, it) } ?: "",
                    s.avgLtftPct?.let { "%.2f".format(Locale.US, it) } ?: "",
                    s.mafVacuumStatus.name,
                    s.o2UpstreamAmpV?.let { "%.3f".format(Locale.US, it) } ?: "",
                    s.o2DownstreamAmpV?.let { "%.3f".format(Locale.US, it) } ?: "",
                    s.catEfficiencyRatio?.let { "%.2f".format(Locale.US, it) } ?: "",
                    s.catO2Status.name,
                    s.avgEgrErrorPct?.let { "%.2f".format(Locale.US, it) } ?: "",
                    s.peakEgrErrorPct?.let { "%.2f".format(Locale.US, it) } ?: "",
                    s.egrStatus.name,
                    s.minRestartVoltageV?.let { "%.2f".format(Locale.US, it) } ?: "",
                    s.avgChargingVoltageV?.let { "%.2f".format(Locale.US, it) } ?: "",
                    s.batteryAlternatorStatus.name,
                    s.ecoDrivingScore,
                    "%.2f".format(Locale.US, s.ecoIdleSavedPkr),
                    "%.2f".format(Locale.US, s.stationaryIdleBurnedPkr),
                    s.hardPedalEvents,
                    csvEscape(s.activeWarnings.replace("\n", " | "))
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    /** Per-trip health features (one row per trip) for research / spreadsheets. */
    fun exportDriveFeaturesCsv(features: List<DriveFeatureEntity>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "mira_trip_health_features.csv")
        fun v(x: Any?): String = when (x) {
            null -> ""
            is Double -> "%.4f".format(Locale.US, x)
            else -> x.toString()
        }
        val sb = StringBuilder()
        sb.appendLine("id,tripId,timestampMs,odometerKm,distanceKm,durationSec,fuelLitres,kmPerL,sampleCount,warmMinutes,coldStart,idleRpmMean,idleRpmStd,idleMapKpa,idleThrottlePct,idleLoadPct,ltftMean,stftIdleMean,stftCruiseMean,trimIdleTotal,trimCruiseTotal,trimHighLoadTotal,mafSdDivergencePct,timingIdleDeg,timingCruiseDeg,timingHighLoadDeg,o2UpActivity,o2UpAmplitudeV,o2DownActivity,o2DownMeanV,catIndex,coolantMaxC,coolantCruiseC,coolantIdleMaxC,warmupRateCPerMin,minutesAbove105,chargingIdleV,chargingCruiseV,voltageStdRunning,engineOffMinV,restartDipMinV,wotMapDeficitKpa,iatRiseC,egrErrAbsMean,harshAccelCount,harshBrakeCount,overRevSeconds,idlePct,highLoadPct,avgMovingSpeedKmh,maxSpeedKmh,maxRpm,ecoScore")
        for (f in features) {
            sb.appendLine(
                listOf(
                    v(f.id),
                    v(f.tripId),
                    v(f.timestampMs),
                    v(f.odometerKm),
                    v(f.distanceKm),
                    v(f.durationSec),
                    v(f.fuelLitres),
                    v(f.kmPerL),
                    v(f.sampleCount),
                    v(f.warmMinutes),
                    v(f.coldStart),
                    v(f.idleRpmMean),
                    v(f.idleRpmStd),
                    v(f.idleMapKpa),
                    v(f.idleThrottlePct),
                    v(f.idleLoadPct),
                    v(f.ltftMean),
                    v(f.stftIdleMean),
                    v(f.stftCruiseMean),
                    v(f.trimIdleTotal),
                    v(f.trimCruiseTotal),
                    v(f.trimHighLoadTotal),
                    v(f.mafSdDivergencePct),
                    v(f.timingIdleDeg),
                    v(f.timingCruiseDeg),
                    v(f.timingHighLoadDeg),
                    v(f.o2UpActivity),
                    v(f.o2UpAmplitudeV),
                    v(f.o2DownActivity),
                    v(f.o2DownMeanV),
                    v(f.catIndex),
                    v(f.coolantMaxC),
                    v(f.coolantCruiseC),
                    v(f.coolantIdleMaxC),
                    v(f.warmupRateCPerMin),
                    v(f.minutesAbove105),
                    v(f.chargingIdleV),
                    v(f.chargingCruiseV),
                    v(f.voltageStdRunning),
                    v(f.engineOffMinV),
                    v(f.restartDipMinV),
                    v(f.wotMapDeficitKpa),
                    v(f.iatRiseC),
                    v(f.egrErrAbsMean),
                    v(f.harshAccelCount),
                    v(f.harshBrakeCount),
                    v(f.overRevSeconds),
                    v(f.idlePct),
                    v(f.highLoadPct),
                    v(f.avgMovingSpeedKmh),
                    v(f.maxSpeedKmh),
                    v(f.maxRpm),
                    v(f.ecoScore)
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun exportRawSensorLogCsv(
        readings: List<SensorReadingEntity>,
        supportedSensors: List<SupportedSensorEntity>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "mira_elm327_sensor_research_log.csv")
        val sb = StringBuilder()

        sb.appendLine("# DISCOVERED ECU SENSORS")
        sb.appendLine("PID,Name,Unit,Status,ECU Address,Last Tested EpochMs")
        for (s in supportedSensors) {
            sb.appendLine(
                listOf(
                    s.pid,
                    csvEscape(s.name),
                    csvEscape(s.unit),
                    s.status.name,
                    s.ecuSourceAddress,
                    s.lastTestedAtMs
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("# RAW ELM327 TRANSMITTED SENSOR LOG")
        sb.appendLine("Reading ID,ISO Timestamp,EpochMs,Trip ID,PID,Raw ELM327 Response,Parsed Value,Unit,Quality,ECU Address")
        for (r in readings) {
            sb.appendLine(
                listOf(
                    r.id,
                    isoFmt.format(Date(r.timestampMs)),
                    r.timestampMs,
                    r.tripId ?: "DISCOVERY",
                    r.pid,
                    csvEscape(r.rawResponse.replace("\r", " ").replace("\n", " | ")),
                    r.parsedValue?.toString() ?: "",
                    csvEscape(r.unit),
                    r.dataQuality.name,
                    r.sourceEcuAddress
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun exportCsv(report: GeneratedReport, fileNamePrefix: String = "mira_fuel_report"): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "${fileNamePrefix}_${report.period.name.lowercase()}.csv")

        val sb = StringBuilder()
        sb.appendLine("Trip ID,Date,Start Time,End Time,Category,Distance (km),Duration (s),Eco Idle (s),Fuel (L),Economy (km/L),Price (PKR/L),Expense (PKR),Method,Confidence,Incomplete,Correction Note")
        for (t in report.trips) {
            val econ = if (t.estimatedFuelLitres > 0) t.distanceKm / t.estimatedFuelLitres else 0.0
            val startD = Date(t.startTimestampMs)
            val endStr = t.endTimestampMs?.let { timeFmt.format(Date(it)) } ?: ""
            sb.appendLine(
                listOf(
                    t.id,
                    dateFmt.format(startD),
                    timeFmt.format(startD),
                    endStr,
                    t.category.displayName,
                    "%.2f".format(Locale.US, t.distanceKm),
                    t.durationSeconds,
                    t.ecoIdleStoppedSeconds,
                    "%.3f".format(Locale.US, t.estimatedFuelLitres),
                    "%.2f".format(Locale.US, econ),
                    "%.2f".format(Locale.US, t.fuelPricePerLitre),
                    "%.2f".format(Locale.US, t.fuelExpensePkr),
                    t.calculationMethod.name,
                    t.confidenceLevel.name,
                    t.hasIncompleteData,
                    csvEscape(t.manualCorrectionNote ?: "")
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("SUMMARY,Car Pooling Litres,Office Self Litres,Personal Litres,Car Pooling Expense (PKR),Friend 50% Share (PKR),Owner Total (PKR)")
        sb.appendLine(
            "TOTAL,${"%.3f".format(Locale.US, report.summary.carPoolingLitres)}," +
                "${"%.3f".format(Locale.US, report.summary.officeSelfLitres)}," +
                "${"%.3f".format(Locale.US, report.summary.personalLitres)}," +
                "${"%.2f".format(Locale.US, report.summary.carPoolingExpensePkr)}," +
                "${"%.2f".format(Locale.US, report.summary.friendSharePkr)}," +
                "${"%.2f".format(Locale.US, report.summary.ownerTotalExpensePkr)}"
        )

        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun exportXlsx(report: GeneratedReport, fileNamePrefix: String = "mira_fuel_report"): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "${fileNamePrefix}_${report.period.name.lowercase()}.xlsx")

        val tripRows = mutableListOf<List<Any>>()
        tripRows.add(
            listOf(
                "Trip ID", "Date", "Start", "End", "Category", "Distance (km)",
                "Duration (s)", "Eco Idle (s)", "Fuel (L)", "Economy (km/L)",
                "Price (PKR/L)", "Expense (PKR)", "Method", "Confidence", "Incomplete"
            )
        )
        for (t in report.trips) {
            val econ = if (t.estimatedFuelLitres > 0) t.distanceKm / t.estimatedFuelLitres else 0.0
            tripRows.add(
                listOf(
                    t.id,
                    dateFmt.format(Date(t.startTimestampMs)),
                    timeFmt.format(Date(t.startTimestampMs)),
                    t.endTimestampMs?.let { timeFmt.format(Date(it)) } ?: "",
                    t.category.displayName,
                    t.distanceKm,
                    t.durationSeconds,
                    t.ecoIdleStoppedSeconds,
                    t.estimatedFuelLitres,
                    econ,
                    t.fuelPricePerLitre,
                    t.fuelExpensePkr,
                    t.calculationMethod.name,
                    t.confidenceLevel.name,
                    t.hasIncompleteData.toString()
                )
            )
        }

        val summaryRows = listOf(
            listOf("Metric", "Value"),
            listOf("Report Period", report.period.name),
            listOf("Car Pooling Trips (50/50)", report.summary.carPoolingTripsCount),
            listOf("Car Pooling Fuel (L)", report.summary.carPoolingLitres),
            listOf("Car Pooling Expense (PKR)", report.summary.carPoolingExpensePkr),
            listOf("Friend 50% Share (PKR)", report.summary.friendSharePkr),
            listOf("Owner Car Pooling Share (PKR)", report.summary.ownerShareOfCarPoolingPkr),
            listOf("Office Self Trips (100% Owner)", report.summary.officeSelfTripsCount),
            listOf("Office Self Fuel (L)", report.summary.officeSelfLitres),
            listOf("Office Self Expense (PKR)", report.summary.officeSelfExpensePkr),
            listOf("Personal Trips (100% Owner)", report.summary.personalTripsCount),
            listOf("Personal Fuel (L)", report.summary.personalLitres),
            listOf("Personal Expense (PKR)", report.summary.personalExpensePkr),
            listOf("Owner Grand Total (PKR)", report.summary.ownerTotalExpensePkr)
        )

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildSheetXml(tripRows))
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", buildSheetXml(summaryRows))
        }
        return file
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildSheetXml(rows: List<List<Any>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cell ->
                val colRef = colLetter(cIdx) + rNum
                when (cell) {
                    is Number -> sb.append("""<c r="$colRef"><v>$cell</v></c>""")
                    else -> {
                        val escaped = xmlEscape(cell.toString())
                        sb.append("""<c r="$colRef" t="inlineStr"><is><t>$escaped</t></is></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.append(('A' + (i % 26)))
            i = i / 26 - 1
        }
        return sb.reverse().toString()
    }

    private fun xmlEscape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun csvEscape(s: String): String {
        return if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            "\"" + s.replace("\"", "\"\"") + "\""
        } else s
    }

    companion object {
        private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Trips" sheetId="1" r:id="rId1"/>
    <sheet name="Settlement_50_50" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

        private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
</Relationships>"""
    }
}
