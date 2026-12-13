package com.mirafuel.ledger.maintenance.engine

import com.mirafuel.ledger.database.entity.HealthStatus
import kotlin.math.abs
import kotlin.math.roundToInt

/** Plain-language explanations and next steps for each component, built from the evidence. */
object Narratives {

    data class Text(val headline: String, val detail: String, val recommendation: String)

    fun fmt(v: Double?, decimals: Int): String = when {
        v == null -> "–"
        decimals <= 0 -> v.roundToInt().toString()
        else -> "%.${decimals}f".format(java.util.Locale.US, v)
    }

    fun valueWithUnit(m: MetricAssessment, v: Double?): String {
        val u = m.def.unit
        return if (u.isBlank()) fmt(v, m.def.decimals) else "${fmt(v, m.def.decimals)} $u"
    }

    fun distanceText(km: Double): String = when {
        km < 100 -> "~${(km / 10).roundToInt() * 10} km"
        km < 1000 -> "~${(km / 50).roundToInt() * 50} km"
        else -> "~${"%,d".format((km / 100).roundToInt() * 100)} km"
    }

    fun daysText(days: Double): String = when {
        days < 2 -> "a day or two"
        days < 14 -> "~${days.roundToInt()} days"
        days < 60 -> "~${(days / 7).roundToInt()} weeks"
        else -> "~${(days / 30).roundToInt()} months"
    }

    private fun evidence(m: MetricAssessment): String {
        val sb = StringBuilder()
        sb.append("${m.def.label}: ${valueWithUnit(m, m.current)}")
        if (m.baseline != null && m.def.mode != ThresholdMode.ABSOLUTE) {
            sb.append(" (your baseline ${valueWithUnit(m, m.baseline)})")
        } else if (m.baseline != null && m.points.size >= 6 && abs((m.current ?: 0.0) - m.baseline) > 1e-6) {
            sb.append(" (was ${valueWithUnit(m, m.baseline)})")
        }
        m.slopePer1000Km?.let { s ->
            val rate = fmt(abs(s), m.def.decimals.coerceAtLeast(1))
            val isZero = rate.all { it == '0' || it == '.' }
            if (abs(m.trendStrength ?: 0.0) >= HealthTrendAnalyzer.MIN_TAU && !isZero) {
                val dir = if (s > 0) "rising" else "falling"
                sb.append(", $dir $rate${if (m.def.unit.isBlank()) "" else " " + m.def.unit} per 1,000 km")
            }
        }
        return sb.toString()
    }

    private fun projection(m: MetricAssessment?): String {
        m?.kmToWarn ?: return ""
        val d = m.daysToWarn?.let { " (${daysText(it)} at your usual driving)" } ?: ""
        return " At this rate it reaches the warning limit in ${distanceText(m.kmToWarn)}$d."
    }

    fun describe(
        component: Component,
        status: HealthStatus,
        worst: MetricAssessment?,
        soonest: MetricAssessment?,
        monitorNote: String?
    ): Text {
        if (status == HealthStatus.INSUFFICIENT_DATA || worst == null && monitorNote == null) {
            return Text("Not enough data yet", "Needs a few warm drives with ${component.what.lowercase()}.", "Keep driving with the adapter connected.")
        }
        val ev = worst?.let { evidence(it) } ?: ""
        val proj = projection(soonest)
        val dir = worst?.direction ?: 0
        val mon = monitorNote?.let { if (ev.isBlank()) it else "$ev. $it" } ?: ev

        if (status == HealthStatus.HEALTHY) {
            val head = if (soonest?.kmToWarn != null) "OK now — drifting" else "Looks healthy"
            return Text(head, mon + if (proj.isNotBlank()) ".$proj" else "", healthyAdvice(component, soonest != null))
        }

        val warn = status == HealthStatus.WARNING
        val (headline, rec) = when (component) {
            Component.FUEL_SYSTEM -> when (worst?.def?.key) {
                "trimGap" -> "Lean at idle only — likely vacuum leak" to
                    "Check intake hoses, PCV hose and the intake manifold gasket for leaks (listen for hissing at idle, or do a smoke test)."
                "trimHigh" -> (if (dir > 0) "Lean under load — fuel delivery" else "Rich under load") to
                    (if (dir > 0) "Check fuel pressure / fuel filter and injector spray. Avoid running the tank very low." else "Check for a leaking injector or stuck purge valve.")
                "mafSd" -> "Airflow reading disagrees with model" to "Clean the airflow/MAP sensor and check for intake leaks after the sensor."
                else -> (if (dir > 0) "Engine running lean (positive trims)" else "Engine running rich (negative trims)") to
                    (if (dir > 0) "Most common causes: vacuum leak, weak fuel pump, dirty injectors. Inspect hoses first — it's the cheapest." else "Check purge valve, leaking injector, or a sticking O2 sensor.")
            }
            Component.THROTTLE_BODY -> "Throttle opening more to hold idle" to
                "Clean the electronic throttle body (carbon build-up is common on the KF-VE), then do an idle relearn. Log it in Garage → Service so the baseline resets."
            Component.IGNITION -> (if (worst?.def?.key == "timingHigh") "Knock retard under load" else "Rough idle / misfire risk") to
                (if (worst?.def?.key == "timingHigh") "Use the correct octane fuel; if it persists check spark plugs and carbon deposits." else "Inspect spark plugs and ignition coils (swap coils between cylinders to see if a misfire follows).")
            Component.O2_SENSOR -> "Upstream O2 sensor getting lazy" to
                "A slow O2 sensor wastes fuel. Check for exhaust leaks before the sensor; replace the sensor if the swing keeps shrinking."
            Component.CATALYST -> "Catalyst oxygen storage dropping" to
                "Fix any misfire or rich running first (they kill catalysts). If the index keeps rising a P0420 code is likely."
            Component.BATTERY -> "12V battery weakening" to
                "Have the battery load-tested. Eco Idle needs a stop-start rated battery; a weak one makes Eco Idle stop working before it fails to crank."
            Component.CHARGING -> (if (dir > 0) "Over-charging" else "Low charging voltage") to
                (if (dir > 0) "Over-voltage cooks the battery — check the alternator regulator." else "Check the alternator belt tension/condition and battery terminals, then the alternator output.")
            Component.COOLING -> when (worst?.def?.key) {
                "coolCruise" -> (if (dir < 0) "Thermostat may be stuck open" else "Running hot at cruise") to
                    (if (dir < 0) "A stuck-open thermostat raises fuel use and wear. Replace the thermostat." else "Check coolant level, radiator fins and water pump. Stop if the gauge climbs.")
                "coolIdle" -> "Heats up in traffic" to "Check the radiator fan runs when hot, coolant level and the radiator cap."
                else -> "Slow warm-up" to "Thermostat may be opening early; check it and the coolant level."
            }
            Component.AIR_INTAKE -> (if (worst?.def?.key == "iatRise") "Intake air heat soak" else "Intake restriction") to
                (if (worst?.def?.key == "iatRise") "Check the air intake duct is connected to the fresh-air inlet." else "Replace / clean the air filter (Karachi dust clogs them fast).")
            Component.ENGINE_BREATHING -> "Idle vacuum weaker than normal" to
                "Higher idle MAP suggests a vacuum leak or valve/compression wear. Check hoses; a compression test if trims are also high."
            Component.EGR -> "EGR valve not following command" to "Clean the EGR valve and passages of carbon."
            Component.FUEL_ECONOMY -> "Fuel economy below your baseline" to
                "Check tyre pressures, dragging brakes and air filter. Look at other cards for an engine cause."
            Component.ENGINE_CODES -> "Trouble codes present" to "See the Codes tab."
        }
        val severity = if (warn) "" else "Early sign: "
        return Text(severity + headline, mon + if (proj.isNotBlank()) ".$proj" else "", rec)
    }

    private fun healthyAdvice(component: Component, drifting: Boolean): String {
        if (drifting) return "No action needed yet — the app will warn you before it reaches the limit."
        return when (component) {
            Component.BATTERY -> "Eco Idle batteries typically last 2–3 years in Karachi heat."
            Component.THROTTLE_BODY -> "Cleaning every ~20,000 km keeps idle smooth."
            Component.AIR_INTAKE -> "Inspect the air filter every service in dusty conditions."
            else -> "No action needed."
        }
    }
}
