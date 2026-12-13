package com.mirafuel.ledger.obd

enum class ObdPid(
    val code: String,
    val pidNumber: Int,
    val displayName: String,
    val unit: String,
    val isSupportBitmap: Boolean = false,
    val normalLower: Double? = null,
    val normalUpper: Double? = null
) {
    SUPPORTED_00("0100", 0x00, "Supported PIDs [01-20]", "bitmap", true),
    MONITOR_STATUS("0101", 0x01, "Monitor Status / DTC Count", "status"),
    FUEL_SYSTEM_STATUS("0103", 0x03, "Fuel System Status", "enum"),
    ENGINE_LOAD("0104", 0x04, "Calculated Engine Load", "%", false, 0.0, 100.0),
    COOLANT_TEMP("0105", 0x05, "Engine Coolant Temperature", "°C", false, 70.0, 105.0),
    STFT_B1("0106", 0x06, "Short Term Fuel Trim Bank 1", "%", false, -15.0, 15.0),
    LTFT_B1("0107", 0x07, "Long Term Fuel Trim Bank 1", "%", false, -15.0, 15.0),
    MAP("010B", 0x0B, "Intake Manifold Absolute Pressure", "kPa", false, 20.0, 105.0),
    RPM("010C", 0x0C, "Engine RPM", "RPM", false, 600.0, 6500.0),
    SPEED("010D", 0x0D, "Vehicle Speed", "km/h", false, 0.0, 140.0),
    TIMING_ADVANCE("010E", 0x0E, "Timing Advance", "°", false, -10.0, 45.0),
    IAT("010F", 0x0F, "Intake Air Temperature", "°C", false, 10.0, 65.0),
    MAF("0110", 0x10, "Mass Air Flow", "g/s", false, 0.5, 45.0),
    THROTTLE_POS("0111", 0x11, "Throttle Position", "%", false, 0.0, 100.0),
    O2_SENSORS_PRESENT("0113", 0x13, "Oxygen Sensors Present (2 banks)", "bitmap"),
    O2_B1S1_V("0114", 0x14, "O2 Sensor 1 (Upstream)", "V", false, 0.05, 0.95),
    O2_B1S2_V("0115", 0x15, "O2 Sensor 2 (Downstream)", "V", false, 0.05, 0.95),
    OBD_STANDARD("011C", 0x1C, "OBD Standards Conformance", "enum"),
    RUN_TIME_SINCE_START("011F", 0x1F, "Run Time Since Engine Start", "s", false, 0.0, 3600.0),
    SUPPORTED_20("0120", 0x20, "Supported PIDs [21-40]", "bitmap", true),
    DIST_WITH_MIL("0121", 0x21, "Distance Traveled with MIL On", "km", false, 0.0, 1000.0),
    COMMANDED_EGR("012C", 0x2C, "Commanded EGR", "%", false, 0.0, 100.0),
    EGR_ERROR("012D", 0x2D, "EGR Error", "%", false, -20.0, 20.0),
    EVAP_PURGE("012E", 0x2E, "Commanded Evap Purge", "%", false, 0.0, 100.0),
    FUEL_TANK_LEVEL("012F", 0x2F, "Fuel Tank Level Input", "%", false, 0.0, 100.0),
    DIST_SINCE_CLR("0131", 0x31, "Distance Since DTCs Cleared", "km", false, 0.0, 50000.0),
    BARO_PRESSURE("0133", 0x33, "Barometric Pressure", "kPa", false, 90.0, 105.0),
    O2_S1_EQ_V("0134", 0x34, "O2 Sensor 1 Wideband (λ / mA)", "λ", false, 0.7, 1.3),
    O2_S2_EQ_V("0135", 0x35, "O2 Sensor 2 Wideband (λ / mA)", "λ", false, 0.7, 1.3),
    O2_S3_EQ_V("0136", 0x36, "O2 Sensor 3 Wideband", "λ"),
    O2_S4_EQ_V("0137", 0x37, "O2 Sensor 4 Wideband", "λ"),
    O2_S5_EQ_V("0138", 0x38, "O2 Sensor 5 Wideband", "λ"),
    O2_S6_EQ_V("0139", 0x39, "O2 Sensor 6 Wideband", "λ"),
    O2_S7_EQ_V("013A", 0x3A, "O2 Sensor 7 Wideband", "λ"),
    O2_S8_EQ_V("013B", 0x3B, "O2 Sensor 8 Wideband", "λ"),
    SUPPORTED_40("0140", 0x40, "Supported PIDs [41-60]", "bitmap", true),
    CONTROL_MODULE_VOLTAGE("0142", 0x42, "Control Module Voltage", "V", false, 12.0, 14.9),
    COMMANDED_EQ_RATIO("0144", 0x44, "Commanded Equivalence Ratio (λ)", "λ", false, 0.8, 1.2),
    REL_THROTTLE_POS("0145", 0x45, "Relative Throttle Position", "%", false, 0.0, 100.0),
    AMBIENT_AIR_TEMP("0146", 0x46, "Ambient Air Temperature", "°C", false, 0.0, 55.0),
    ABS_THROTTLE_POS_B("0147", 0x47, "Absolute Throttle Position B", "%", false, 0.0, 100.0),
    ACCEL_PEDAL_D("0149", 0x49, "Accelerator Pedal Position D", "%", false, 0.0, 100.0),
    ACCEL_PEDAL_E("014A", 0x4A, "Accelerator Pedal Position E", "%", false, 0.0, 100.0),
    CMD_THROTTLE_ACTUATOR("014C", 0x4C, "Commanded Throttle Actuator", "%", false, 0.0, 100.0),
    TIME_RUN_WITH_MIL("014D", 0x4D, "Time Run with MIL On", "min", false, 0.0, 1000.0),
    TIME_SINCE_DTC_CLR("014E", 0x4E, "Time Since DTCs Cleared", "min", false, 0.0, 65535.0),
    MAX_VAL_EQ_O2_MAP("014F", 0x4F, "Max Scaling Values (Eq/O2/MAP)", "raw"),
    MAX_MAF_RATE("0150", 0x50, "Maximum MAF Rate", "g/s", false, 0.0, 2550.0),
    FUEL_TYPE("0151", 0x51, "Fuel Type", "enum"),
    ENGINE_FUEL_RATE("015E", 0x5E, "Engine Fuel Rate", "L/h", false, 0.0, 15.0),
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
