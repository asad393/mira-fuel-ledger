package com.mirafuel.ledger.gps
import kotlin.math.*
data class Fix(val lat: Double,val lon: Double,val accuracy: Double,val seconds: Double,val speed: Double?)
object Geo {
 fun meters(a: Fix,b: Fix): Double { val dlat=Math.toRadians(b.lat-a.lat); val dlon=Math.toRadians(b.lon-a.lon); val h=sin(dlat/2).pow(2)+cos(Math.toRadians(a.lat))*cos(Math.toRadians(b.lat))*sin(dlon/2).pow(2); return 6371000*2*asin(sqrt(h.coerceIn(0.0,1.0))) }
 fun accepted(a: Fix,b: Fix): Double? { val dt=b.seconds-a.seconds; if(dt<=0 || dt>30 || a.accuracy>25 || b.accuracy>25) return null; val d=meters(a,b); if(d/dt>55) return null; if(d<max(5.0,(a.accuracy+b.accuracy)/2) || (a.speed!=null && b.speed!=null && a.speed<0.8 && b.speed<0.8)) return 0.0; return d }
}
