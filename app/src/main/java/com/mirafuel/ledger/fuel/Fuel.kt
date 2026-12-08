package com.mirafuel.ledger.fuel

enum class Method { DIRECT_ECU, MAF_ESTIMATED, MAP_ESTIMATED, CALIBRATED_MODEL }
data class Profile(val density: Double=745.0,val afr: Double=14.7,val displacementM3: Double=0.000658,val ve: Double=0.75,val factor: Double=1.0,val version: Long=0) { init { require(density>0 && afr>0 && displacementM3>0 && ve in 0.1..1.5 && factor>0) } }
data class Input(val rpm: Double?,val direct: Double?,val maf: Double?,val map: Double?,val iat: Double?,val lambda: Double?,val closedLoop: Boolean)
data class Rate(val lph: Double,val method: Method,val confidence: String,val base: Method=method,val version: Long=0)
object Fuel {
    fun rate(i: Input,p: Profile): Rate? {
        if(i.direct != null && i.direct.isFinite() && i.direct>=0) return Rate(if(i.rpm==0.0) 0.0 else i.direct,Method.DIRECT_ECU,"ECU reported")
        if(i.rpm == null || i.rpm<0) return null
        val lambda=i.lambda?.takeIf { it in 0.5..2.0 } ?: if(i.closedLoop) 1.0 else return null
        val maf=i.maf?.takeIf { it>=0 && it.isFinite() }
        val base=if(maf!=null) Method.MAF_ESTIMATED else Method.MAP_ESTIMATED
        val air=maf ?: run { val map=i.map?.takeIf { it>0 } ?: return null; val t=i.iat?.takeIf { it in -50.0..150.0 } ?: return null; map*1000/(287.05*(t+273.15))*p.displacementM3*i.rpm/120*p.ve*1000 }
        val liters=if(i.rpm==0.0) 0.0 else air*3600/(p.afr*lambda*p.density)
        if(!liters.isFinite()) return null
        return Rate(liters*p.factor,if(p.version>0) Method.CALIBRATED_MODEL else base,if(p.version>0) "Calibrated estimate; accuracy unverified" else "Uncalibrated estimate",base,p.version)
    }
    // No trim multiplier: measured/modelled air divided by target AFR. Trim data retained separately.
    fun integrate(previous: Rate?,current: Rate?,seconds: Double,maxGap: Double=5.0): Double? {
        if(previous==null || current==null || seconds<=0 || seconds>maxGap || previous.method!=current.method || previous.base!=current.base || previous.version!=current.version) return null
        return (previous.lph+current.lph)*0.5*seconds/3600
    }
}
