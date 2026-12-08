package com.mirafuel.ledger.database
import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID
@Entity data class Vehicle(@PrimaryKey val id: String="mira",val description: String="2014 Daihatsu Mira e:S",val displacementCc: Int=658)
@Entity data class OBDAdapter(@PrimaryKey val address: String,val name: String,val transport: String,val ecu: String?=null)
@Entity(primaryKeys=["adapter","ecu","pid"]) data class SupportedSensor(val adapter: String,val ecu: String,val pid: Int,val status: String)
@Entity(indices=[Index("tripId")]) data class SensorReading(@PrimaryKey(autoGenerate=true) val id: Long=0,val tripId: String?,val time: Long,val pid: Int,val raw: String,val value: Double?,val unit: String?,val quality: String,val ecu: String?)
@Entity data class Trip(@PrimaryKey val id: String=UUID.randomUUID().toString(),val start: Long,val end: Long?=null,val category: String,val price: Double,val distanceM: Double=0.0,val litres: Double=0.0,val coveredSec: Double=0.0,val gapSec: Double=0.0,val method: String="NONE",val confidence: String="No readings",val calibrationVersion: Long=0,val approved: Boolean=false,val paused: Boolean=false,val simulated: Boolean=false,val adapterAddress: String="",val lastSampleTime: Long?=null)
@Entity(indices=[Index("tripId")]) data class TripSegment(@PrimaryKey(autoGenerate=true) val id: Long=0,val tripId: String,val time: Long,val kind: String,val detail: String,val lat: Double?=null,val lon: Double?=null,val accuracy: Double?=null,val speed: Double?=null,val distanceM: Double=0.0)
@Entity(indices=[Index("tripId"),Index(value=["tripId","session","elapsed"],unique=true)]) data class FuelCalculation(@PrimaryKey(autoGenerate=true) val id: Long=0,val tripId: String,val time: Long,val session: String,val elapsed: Long,val rate: Double?,val method: String,val baseMethod: String,val litres: Double?,val seconds: Double,val calibrationVersion: Long,val confidence: String)
@Entity data class FuelPrice(@PrimaryKey val time: Long,val price: Double)
@Entity data class MonthlySettlement(@PrimaryKey val month: String,val paid: Double)
@Entity data class CalibrationProfile(@PrimaryKey val version: Long,val density: Double=745.0,val afr: Double=14.7,val ve: Double=0.75,val factor: Double=1.0)
@Entity data class FillUp(@PrimaryKey val time: Long,val odometer: Double,val actual: Double,val estimated: Double,val complete: Boolean,val profileVersion: Long)
@Dao interface FuelLedgerDao {
 @Query("SELECT * FROM Trip ORDER BY start DESC") fun trips(): Flow<List<Trip>>
 @Query("SELECT * FROM Trip WHERE end IS NULL LIMIT 1") suspend fun active(): Trip?
 @Query("SELECT * FROM Trip WHERE id=:id") suspend fun trip(id: String): Trip?
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun put(t: Trip)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun adapter(a: OBDAdapter)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun vehicle(v: Vehicle)
 @Insert suspend fun reading(r: SensorReading)
 @Insert suspend fun segment(s: TripSegment)
 @Insert suspend fun calculation(c: FuelCalculation)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun sensor(s: SupportedSensor)
 @Query("SELECT * FROM SupportedSensor ORDER BY pid") fun sensors(): Flow<List<SupportedSensor>>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun price(p: FuelPrice)
 @Query("SELECT * FROM FuelPrice ORDER BY time DESC LIMIT 1") fun prices(): Flow<FuelPrice?>
 @Query("SELECT * FROM FuelPrice ORDER BY time DESC LIMIT 1") suspend fun price(): FuelPrice?
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun profile(p: CalibrationProfile)
 @Query("SELECT * FROM CalibrationProfile ORDER BY version DESC LIMIT 1") suspend fun profile(): CalibrationProfile?
 @Insert suspend fun fill(f: FillUp)
 @Query("SELECT * FROM FillUp ORDER BY time") suspend fun fills(): List<FillUp>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun settlement(s: MonthlySettlement)
 @Query("SELECT * FROM MonthlySettlement") fun settlements(): Flow<List<MonthlySettlement>>
 @Query("SELECT * FROM TripSegment WHERE tripId=:id ORDER BY time,id") fun segments(id:String): Flow<List<TripSegment>>
 @Query("SELECT * FROM TripSegment WHERE tripId=:id ORDER BY time,id") suspend fun segmentRows(id:String):List<TripSegment>
 @Query("SELECT * FROM SensorReading WHERE tripId=:id ORDER BY time") suspend fun readings(id: String): List<SensorReading>
 @Query("SELECT * FROM FuelCalculation WHERE tripId=:id ORDER BY time") suspend fun calculations(id: String): List<FuelCalculation>
}
@Database(entities=[Vehicle::class,OBDAdapter::class,SupportedSensor::class,SensorReading::class,Trip::class,TripSegment::class,FuelCalculation::class,FuelPrice::class,MonthlySettlement::class,CalibrationProfile::class,FillUp::class],version=1,exportSchema=true)
abstract class Db: RoomDatabase() {
 abstract fun dao(): FuelLedgerDao
 companion object { @Volatile private var instance: Db?=null; fun get(c: Context): Db=instance ?: synchronized(this){ instance ?: Room.databaseBuilder(c.applicationContext,Db::class.java,"mira.db").build().also{instance=it} } }
}
