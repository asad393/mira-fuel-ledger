package com.mirafuel.ledger.accounting
import android.content.Context
import androidx.work.*
import com.mirafuel.ledger.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
object PriceSync {
 private val lock=Mutex()
 suspend fun refresh(context:Context,force:Boolean=false):Unit=lock.withLock {
  val prefs=context.getSharedPreferences("mira_settings",0)
  val day=LocalDate.now(ZoneId.of("Asia/Karachi")).toString()
  if(force)prefs.edit().putBoolean("manualPrice",false).apply()
  if(prefs.getBoolean("manualPrice",false)||(!force&&prefs.getString("priceDay","")==day))return@withLock Unit
  val p=withContext(Dispatchers.IO){PsoPrice.fetch()}
  if(!prefs.getBoolean("manualPrice",false)){
   Db.get(context).dao().price(FuelPrice(System.currentTimeMillis(),p))
   prefs.edit().putString("priceDay",day).putString("priceSource","PSO • $day").apply()
  }
 }
 suspend fun saveManual(context:Context,p:Double)=lock.withLock {
  require(p.isFinite()&&p>0)
  context.getSharedPreferences("mira_settings",0).edit().putBoolean("manualPrice",true).putString("priceSource","Manual override").apply()
  Db.get(context).dao().price(FuelPrice(System.currentTimeMillis(),p))
 }
 fun schedule(context:Context){
  val connected=Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
  val request=PeriodicWorkRequestBuilder<PriceWorker>(15,TimeUnit.MINUTES).setConstraints(connected).build()
  WorkManager.getInstance(context).enqueueUniquePeriodicWork("pso-daily-price",ExistingPeriodicWorkPolicy.KEEP,request)
 }
}
class PriceWorker(context:Context,params:WorkerParameters):CoroutineWorker(context,params){
 override suspend fun doWork():Result=try{PriceSync.refresh(applicationContext);Result.success()}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){Result.retry()}
}
