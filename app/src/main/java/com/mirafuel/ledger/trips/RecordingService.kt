package com.mirafuel.ledger.trips
import android.app.*
import android.content.Intent
import android.bluetooth.BluetoothManager
import android.location.*
import android.os.*
import androidx.room.withTransaction
import com.mirafuel.ledger.database.*
import com.mirafuel.ledger.bluetooth.*
import com.mirafuel.ledger.obd.*
import com.mirafuel.ledger.fuel.*
import com.mirafuel.ledger.gps.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID
class RecordingService: Service(), LocationListener {
 companion object { val status=MutableStateFlow("Disconnected"); val live=MutableStateFlow<Map<Int,Double>>(emptyMap()); val rate=MutableStateFlow<Rate?>(null); val gpsSpeed=MutableStateFlow<Double?>(null); val monitoring=MutableStateFlow(false) }
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate); private val db by lazy{Db.get(this)}; private val dao get()=db.dao(); private var job: Job?=null; private var disconnectedSince:Long=0; private var stationaryFix:Long=0; private var movingFix: Long=0; private var motionStart: Long=0; private var suppressUntil: Long=0; private var monitorAddress=""; private var lastRunning: Long=0; private var stoppedSince: Long=0; private var stationarySince: Long=0; private var elm: Elm?=null; private var lastFix: Fix?=null; private var lastTrip: String?=null; private var gps: LocationManager?=null; private var wake: PowerManager.WakeLock?=null
 override fun onBind(i: Intent?)=null
 override fun onStartCommand(i: Intent?,flags: Int,startId: Int): Int {
  if(i?.action=="STOP_MONITOR") { scope.launch{finishTrip();stopSelf()}; return START_NOT_STICKY }
  if(i?.action=="END") { scope.launch { finishTrip(); suppressUntil=SystemClock.elapsedRealtime()+120000;if(job?.isActive!=true)stopSelf() }; return START_STICKY }
  val requestedAddress=i?.getStringExtra("address") ?: getSharedPreferences("mira_settings",0).getString("adapter","").orEmpty()
  val requestedCategory=i?.getStringExtra("category")
  val requestedPrice=i?.getDoubleExtra("price",0.0) ?: 0.0
  if(requestedCategory in listOf("OFFICE","PERSONAL")&&requestedAddress.isNotBlank()&&requestedPrice.isFinite()&&requestedPrice>0){scope.launch{db.withTransaction{if(dao.active()==null){val t=Trip(start=System.currentTimeMillis(),category=requestedCategory!!,price=requestedPrice,simulated=requestedAddress=="SIM",adapterAddress=requestedAddress);dao.put(t);dao.segment(TripSegment(tripId=t.id,time=t.start,kind="MANUAL",detail="Manual start"))}}}}
  val channel=NotificationChannel("record","Trip recording",NotificationManager.IMPORTANCE_LOW); getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
  val end=PendingIntent.getService(this,1,Intent(this,RecordingService::class.java).setAction("END"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val open=PendingIntent.getActivity(this,2,Intent(this,com.mirafuel.ledger.ui.MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val stop=PendingIntent.getService(this,3,Intent(this,RecordingService::class.java).setAction("STOP_MONITOR"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  startForeground(1,Notification.Builder(this,"record").setContentIntent(open).setOngoing(true).setContentTitle("Mira Fuel Ledger").setContentText("DriveIQ monitoring • open app to inspect data").setSmallIcon(android.R.drawable.ic_menu_mylocation).addAction(Notification.Action.Builder(null,"End trip",end).build()).addAction(Notification.Action.Builder(null,"Stop monitor",stop).build()).build()); monitoring.value=true
  if(job?.isActive==true && (i?.getStringExtra("address")==null || i.getStringExtra("address")==monitorAddress)) return START_STICKY
  val oldJob=job; oldJob?.cancel(); elm?.close(); gps?.removeUpdates(this); wake?.let{if(it.isHeld)it.release()}
  wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"mira:record").apply{acquire(12*60*60*1000L)}
  gps=getSystemService(LocationManager::class.java); runCatching{gps?.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this)}.onFailure{status.value="GPS unavailable: ${it.message}"}
  val address=requestedAddress; val timeout=i?.getLongExtra("timeout",2500) ?: 2500; val poll=i?.getLongExtra("poll",1000) ?: 1000
  if(address.isBlank()){stopSelf();return START_NOT_STICKY}; monitorAddress=address
  job=scope.launch { oldJob?.join(); dao.vehicle(Vehicle()); dao.active()?.takeIf{it.lastSampleTime!=null}?.let { t -> dao.segment(TripSegment(tripId=t.id,time=System.currentTimeMillis(),kind="RECOVERY",detail="Recording resumed; intervening time unknown"));dao.put(t.copy(gapSec=t.gapSec+(System.currentTimeMillis()-(t.lastSampleTime ?: t.start)).coerceAtLeast(0)/1000.0,approved=false,lastSampleTime=System.currentTimeMillis())) }; record(address,timeout,poll) }
  return START_STICKY
 }
 private suspend fun finishTrip(reason:String="Manual end"){db.withTransaction { dao.active()?.let { t -> val now=System.currentTimeMillis();dao.put(t.copy(end=now,gapSec=t.gapSec+(now-(t.lastSampleTime ?: t.start)).coerceAtLeast(0)/1000.0));dao.segment(TripSegment(tripId=t.id,time=now,kind="END",detail=reason)) } };lastFix=null;motionStart=0;stationarySince=0;stoppedSince=0 }
 private suspend fun record(address: String,timeout: Long,poll: Long) {
  val sessionId=UUID.randomUUID().toString(); var previous: Rate?=null; var previousTime=SystemClock.elapsedRealtime(); var oldEngine=EngineState.UNKNOWN; var oldId:String?=null
  while(currentCoroutineContext().isActive) {
   try {
    status.value="Connecting"; val adapter=if(address=="SIM") SimElm() else { val d=getSystemService(BluetoothManager::class.java).adapter.getRemoteDevice(address); if(d.type==android.bluetooth.BluetoothDevice.DEVICE_TYPE_LE) error("BLE adapter requires a vendor GATT profile; unsupported"); ClassicElm(d,timeout).also{elm=it;it.connect()} }; elm=adapter
    val session=Session(adapter); session.initialize(); dao.adapter(OBDAdapter(address,address,if(address=="SIM") "SIM" else "SPP",session.ecu)); status.value="ECU ${session.ecu} • ${if(address=="SIM") "SIMULATION" else "CAN 11-bit/500k"}"
    val wanted=listOf(1,3,4,5,6,7,11,12,13,14,15,16,17,47,49,51,52,53,54,55,56,57,58,59,66,68,69,94)
    for(pid in wanted) dao.sensor(SupportedSensor(address,session.ecu.orEmpty(),pid,if(pid in session.supported) "Supported" else if(pid in session.tested) "Unsupported" else "Not tested"))
    while(currentCoroutineContext().isActive) {
     val values=mutableMapOf<Int,Double>(); val rawRows=mutableListOf<SensorReading>(); val begin=SystemClock.elapsedRealtime(); val priority=listOf(12,94,16,11,15,68,3,13); val slow=wanted.filterNot{it in priority}; val selected=(priority+slow.filterIndexed{index,_-> index%5==(begin/1000%5).toInt()}).distinct().filter{it in session.supported}
     for(pid in selected) { val (raw,v)=session.read(pid); rawRows.add(SensorReading(tripId=null,time=System.currentTimeMillis(),pid=pid,raw=raw,value=v?.number,unit=v?.unit,quality=if(v==null) "Currently unavailable" else "OK",ecu=session.ecu)); if(v!=null) values[pid]=v.number }
     if(values.isEmpty())throw java.io.IOException("No valid ECU readings")
     live.value=values; val profile=dao.profile() ?: CalibrationProfile(0); val state=engineState(values[12],values[13]); val clock=SystemClock.elapsedRealtime(); val wall=System.currentTimeMillis(); val prefs=getSharedPreferences("mira_settings",0)
     val moving=DriveIQ.moving(clock,movingFix,motionStart)
     disconnectedSince=0
     var t0=dao.active(); val auto=DriveIQ.canStart(prefs.getBoolean("driveiq",false),address=="SIM",values[12],moving,clock,suppressUntil)
     if(t0==null && auto){val price=dao.price()?.price ?: 0.0;val t=Trip(start=wall,category="PERSONAL",price=price,adapterAddress=address);db.withTransaction{if(dao.active()==null){dao.put(t);dao.segment(TripSegment(tripId=t.id,time=wall,kind="DRIVEIQ",detail="Automatic; personal pending classification"))}};t0=dao.active()}
     if(t0==null){previous=null;oldId=null;previousTime=clock;delay(poll);continue}; val id=t0.id
     if(oldId!=id){oldId=id;previous=null;previousTime=clock-(wall-(t0.lastSampleTime ?: t0.start)).coerceAtLeast(0);oldEngine=EngineState.UNKNOWN;stoppedSince=0;stationarySince=0}
     rawRows.forEach{dao.reading(it.copy(tripId=id))}
     if(state!=oldEngine){dao.segment(TripSegment(tripId=id,time=wall,kind="ENGINE",detail=state.name));oldEngine=state}
     if((values[12] ?: 0.0)>0){lastRunning=clock;stoppedSince=0}else if(values[12]==0.0 && stoppedSince==0L)stoppedSince=clock
     if(moving || (values[13] ?: 0.0)>2 || stationaryFix==0L || clock-stationaryFix>5000)stationarySince=0 else if(stationarySince==0L)stationarySince=clock
     if(prefs.getBoolean("driveiq",false) && stoppedSince>0 && stationarySince>0 && DriveIQ.canEnd(clock,stationarySince,stoppedSince,stationaryFix)){finishTrip("DriveIQ: stationary and RPM zero for five minutes; parking inferred");previous=null;oldId=null;continue}
     val now=SystemClock.elapsedRealtime(); val current=if(now-begin>5000) null else Fuel.rate(Input(values[12],values[94],values[16],values[11],values[15],values[68],values[3]?.toInt()==2),Profile(profile.density,profile.afr,ve=profile.ve,factor=profile.factor,version=profile.version)); rate.value=current
     val dt=(now-previousTime)/1000.0; db.withTransaction { val t=dao.trip(id) ?: error("Trip missing"); if(t.end!=null)return@withTransaction; val amount=if(t.paused) null else Fuel.integrate(previous,current,dt); dao.calculation(FuelCalculation(tripId=id,time=System.currentTimeMillis(),session=sessionId,elapsed=now,rate=current?.lph,method=current?.method?.name ?: "NONE",baseMethod=current?.base?.name ?: "NONE",litres=amount,seconds=dt,calibrationVersion=current?.version ?: 0,confidence=current?.confidence ?: "Missing")); val method=if(current==null) t.method else if(t.method=="NONE"||t.method==current.method.name) current.method.name else "MIXED"; dao.put(t.copy(litres=t.litres+(amount ?: 0.0),coveredSec=t.coveredSec+if(amount!=null)dt else 0.0,gapSec=t.gapSec+if(amount==null)dt else 0.0,method=method,confidence=if(method=="MIXED") "Mixed methods" else current?.confidence ?: "Missing",calibrationVersion=current?.version ?: t.calibrationVersion,approved=false,lastSampleTime=System.currentTimeMillis())); if(t.paused) previous=null else previous=current }; previousTime=now; delay(poll.coerceIn(250,10000))
    }
   } catch(e: CancellationException){throw e} catch(e: Exception){status.value="Disconnected: ${e.message}"; live.value=emptyMap(); rate.value=null; previous=null; if(oldId!=null && oldEngine!=EngineState.UNKNOWN && dao.active()?.id==oldId){dao.segment(TripSegment(tripId=oldId!!,time=System.currentTimeMillis(),kind="ENGINE",detail="UNKNOWN"));oldEngine=EngineState.UNKNOWN}; stoppedSince=0; val tick=SystemClock.elapsedRealtime();if(disconnectedSince==0L)disconnectedSince=tick;if(getSharedPreferences("mira_settings",0).getBoolean("driveiq",false)&&DriveIQ.canEnd(tick,stationarySince,disconnectedSince,stationaryFix)){finishTrip("DriveIQ: prolonged ECU loss while stationary; parking inferred");oldId=null}; delay(5000)} finally {elm?.close();elm=null}
  }
 }
 override fun onLocationChanged(l: Location) { val tick=SystemClock.elapsedRealtime();gpsSpeed.value=if(l.accuracy<=25&&l.hasSpeed())l.speed.toDouble()*3.6 else null;if(l.accuracy<=25 && l.hasSpeed() && l.speed>=DriveIQ.START_SPEED_MPS){if(motionStart==0L || tick-movingFix>5000)motionStart=tick;movingFix=tick;stationarySince=0;stationaryFix=0}else {motionStart=0;if(l.accuracy<=25 && l.hasSpeed() && l.speed<DriveIQ.STATIONARY_SPEED_MPS){stationaryFix=tick;if(stationarySince==0L)stationarySince=tick}else{stationarySince=0;stationaryFix=0}}; scope.launch { db.withTransaction { val t=dao.active() ?: return@withTransaction; val fix=Fix(l.latitude,l.longitude,l.accuracy.toDouble(),l.elapsedRealtimeNanos/1e9,if(l.hasSpeed()) l.speed.toDouble() else null); if(lastTrip!=t.id){lastFix=null;lastTrip=t.id}; val dist=if(t.paused) null else lastFix?.let{Geo.accepted(it,fix)}; if(t.paused || fix.accuracy>25) lastFix=null else if(lastFix==null || dist==null || dist>0) lastFix=fix; dao.segment(TripSegment(tripId=t.id,time=l.time,kind="GPS",detail=if(dist==null) "No accepted interval" else "Accepted",lat=fix.lat,lon=fix.lon,accuracy=fix.accuracy,speed=fix.speed,distanceM=dist ?: 0.0)); dao.put(t.copy(distanceM=t.distanceM+(dist ?: 0.0))) } } }
 override fun onDestroy(){ job?.cancel(); elm?.close(); gps?.removeUpdates(this); wake?.let{if(it.isHeld)it.release()}; scope.cancel();status.value="Disconnected";monitoring.value=false;gpsSpeed.value=null;live.value=emptyMap();rate.value=null;super.onDestroy() }
}
