package com.mirafuel.ledger.database

import androidx.room.TypeConverter
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import com.mirafuel.ledger.database.entity.ConfidenceLevel
import com.mirafuel.ledger.database.entity.DataQuality
import com.mirafuel.ledger.database.entity.FuelCalculationMethod
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.SegmentType
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus
import com.mirafuel.ledger.database.entity.TripCategory

class MiraConverters {
    @TypeConverter fun fromTripCategory(v: TripCategory): String = v.name
    @TypeConverter fun toTripCategory(v: String): TripCategory = when (v) {
        "OFFICE" -> TripCategory.CAR_POOLING
        else -> TripCategory.valueOf(v)
    }

    @TypeConverter fun fromCalcMethod(v: FuelCalculationMethod): String = v.name
    @TypeConverter fun toCalcMethod(v: String): FuelCalculationMethod = FuelCalculationMethod.valueOf(v)

    @TypeConverter fun fromConfidence(v: ConfidenceLevel): String = v.name
    @TypeConverter fun toConfidence(v: String): ConfidenceLevel = ConfidenceLevel.valueOf(v)

    @TypeConverter fun fromSensorStatus(v: SensorAvailabilityStatus): String = v.name
    @TypeConverter fun toSensorStatus(v: String): SensorAvailabilityStatus = SensorAvailabilityStatus.valueOf(v)

    @TypeConverter fun fromDataQuality(v: DataQuality): String = v.name
    @TypeConverter fun toDataQuality(v: String): DataQuality = DataQuality.valueOf(v)

    @TypeConverter fun fromSegmentType(v: SegmentType): String = v.name
    @TypeConverter fun toSegmentType(v: String): SegmentType = SegmentType.valueOf(v)

    @TypeConverter fun fromTransportType(v: BluetoothTransportType): String = v.name
    @TypeConverter fun toTransportType(v: String): BluetoothTransportType = BluetoothTransportType.valueOf(v)

    @TypeConverter fun fromHealthStatus(v: HealthStatus): String = v.name
    @TypeConverter fun toHealthStatus(v: String): HealthStatus = HealthStatus.valueOf(v)
}
