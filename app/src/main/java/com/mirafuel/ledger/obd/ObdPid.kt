package com.mirafuel.ledger.obd

enum class ObdPid(
    val code: String,
    val pidNumber: Int,
    val displayName: String,
    val unit: String,
    val isSupportBitmap: Boolean = false
) {
    SUPPORTED_00("0100", 0x00, "Supported PIDs [01-20]", "bitmap", true),
    MONITOR_STATUS("0101", 0x01, "Monitor Status / DTC Count", "status"),
    FUEL_SYSTEM_STATUS("0103", 0x03, "Fuel System Status", "enum"),
    ENGINE_LOAD("0104", 0x04, "Calculated Engine Load", "%"),
    COOLANT_TEMP("0105", 0x05, "Engine Coolant Temperature", "°C"),
    STFT_B1("0106", 0x06, "Short Term Fuel Trim Bank 1", "%"),
    LTFT_B1("0107", 0x07, "Long Term Fuel Trim Bank 1", "%"),
    MAP("010B", 0x0B, "Intake Manifold Absolute Pressure", "kPa"),
    RPM("010C", 0x0C, "Engine RPM", "RPM"),
    SPEED("010D", 0x0D, "Vehicle Speed", "km/h"),
    TIMING_ADVANCE("010E", 0x0E, "Timing Advance", "°"),
    IAT("010F", 0x0F, "Intake Air Temperature", "°C"),
    MAF("0110", 0x10, "Mass Air Flow", "g/s"),
    THROTTLE_POS("0111", 0x11, "Throttle Position", "%"),
    O2_SENSORS_PRESENT("0113", 0x13, "Oxygen Sensors Present (2 banks)", "bitmap"),
    OBD_STANDARD("011C", 0x1C, "OBD Standards Conformance", "enum"),
    RUN_TIME_SINCE_START("011F", 0x1F, "Run Time Since Engine Start", "s"),
    SUPPORTED_20("0120", 0x20, "Supported PIDs [21-40]", "bitmap", true),
    DIST_WITH_MIL("0121", 0x21, "Distance Traveled with MIL On", "km"),
    FUEL_TANK_LEVEL("012F", 0x2F, "Fuel Tank Level Input", "%"),
    DIST_SINCE_CLR("0131", 0x31, "Distance Since DTCs Cleared", "km"),
    BARO_PRESSURE("0133", 0x33, "Barometric Pressure", "kPa"),
    O2_S1_EQ_V("0134", 0x34, "O2 Sensor 1 Wideband (λ / mA)", "λ"),
    O2_S2_EQ_V("0135", 0x35, "O2 Sensor 2 Wideband (λ / mA)", "λ"),
    O2_S3_EQ_V("0136", 0x36, "O2 Sensor 3 Wideband", "λ"),
    O2_S4_EQ_V("0137", 0x37, "O2 Sensor 4 Wideband", "λ"),
    O2_S5_EQ_V("0138", 0x38, "O2 Sensor 5 Wideband", "λ"),
    O2_S6_EQ_V("0139", 0x39, "O2 Sensor 6 Wideband", "λ"),
    O2_S7_EQ_V("013A", 0x3A, "O2 Sensor 7 Wideband", "λ"),
    O2_S8_EQ_V("013B", 0x3B, "O2 Sensor 8 Wideband", "λ"),
    SUPPORTED_40("0140", 0x40, "Supported PIDs [41-60]", "bitmap", true),
    CONTROL_MODULE_VOLTAGE("0142", 0x42, "Control Module Voltage", "V"),
    COMMANDED_EQ_RATIO("0144", 0x44, "Commanded Equivalence Ratio (λ)", "λ"),
    REL_THROTTLE_POS("0145", 0x45, "Relative Throttle Position", "%"),
    AMBIENT_AIR_TEMP("0146", 0x46, "Ambient Air Temperature", "°C"),
    FUEL_TYPE("0151", 0x51, "Fuel Type", "enum"),
    ENGINE_FUEL_RATE("015E", 0x5E, "Engine Fuel Rate", "L/h"),
    SUPPORTED_60("0160", 0x60, "Supported PIDs [61-80]", "bitmap", true),
    SUPPORTED_80("0180", 0x80, "Supported PIDs [81-A0]", "bitmap", true),
    SUPPORTED_A0("01A0", 0xA0, "Supported PIDs [A1-C0]", "bitmap", true),
    SUPPORTED_C0("01C0", 0xC0, "Supported PIDs [C1-E0]", "bitmap", true);

    companion object {
        private val byCode = entries.associateBy { it.code.uppercase() }
        private val byPidNum = entries.associateBy { it.pidNumber }

        fun fromCode(code: String): ObdPid? = byCode[code.uppercase()]
        fun fromPidNumber(pidNumber: Int): ObdPid? = byPidNum[pidNumber]
    }
}
