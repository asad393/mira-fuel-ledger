package com.mirafuel.ledger.trips
/** Monotonic time in milliseconds. Requires a recent reliable GPS speed observation. */
object DriveIQ {
 const val START_SPEED_MPS=2.8
 const val STATIONARY_SPEED_MPS=1.0
 const val START_CONFIRM_MS=5000L
 const val END_CONFIRM_MS=300000L
 fun fresh(now:Long,fix:Long)=fix>0 && now-fix in 0..5000
 fun moving(now:Long,fix:Long,start:Long)=fresh(now,fix)&&start>0&&now-start>=START_CONFIRM_MS
 fun canStart(enabled:Boolean,simulated:Boolean,rpm:Double?,moving:Boolean,now:Long,suppressedUntil:Long)=enabled&&!simulated&&moving&&(rpm ?: 0.0)>0&&now>=suppressedUntil
 fun canEnd(now:Long,stationarySince:Long,engineStoppedSince:Long,stationaryFix:Long)=stationarySince>0&&engineStoppedSince>0&&fresh(now,stationaryFix)&&now-maxOf(stationarySince,engineStoppedSince)>=END_CONFIRM_MS
}
