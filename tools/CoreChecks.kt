import com.mirafuel.ledger.obd.Obd
import com.mirafuel.ledger.fuel.*
import com.mirafuel.ledger.gps.*
import com.mirafuel.ledger.accounting.*
import com.mirafuel.ledger.calibration.Calibration
import com.mirafuel.ledger.trips.*
import kotlin.math.abs
fun checks(){
 fun near(a:Double,b:Double){check(abs(a-b)<0.015){"$a != $b"}}
 fun value(pid:Int,hex:String):Double {val raw="7E8 %02X 41 %02X %s".format(2+hex.length/2,pid,hex.chunked(2).joinToString(" "));return Obd.decode(pid,Obd.response(raw,pid)!!.payload.drop(2))!!.number}
 near(value(12,"11C8"),1138.0);near(value(12,"0C68"),794.0);near(value(11,"24"),36.0);near(value(5,"87"),95.0);near(value(5,"7D"),85.0);near(value(4,"32"),19.61);near(value(4,"38"),21.96);near(value(6,"84"),3.13);near(value(7,"83"),2.34);near(value(6,"8A"),7.81);near(value(7,"8F"),11.72);near(value(66,"3520"),13.6);near(value(66,"3A34"),14.9)
 check(Obd.supported(0,listOf(128,0,0,1))==setOf(1,32));check(Obd.response("7E9 04 41 0C 11 C8\r7E8 04 41 0C 0C 68",12,"7E8")!!.payload.last()==104)
 check(Obd.frames("7E8 10 09 49 04 01 41 42 43\r7E8 21 44 45 46 00 00 00 00").single().payload.size==9)
 check(Obd.frames("7E8 10 09 49 04 01 41 42 43\r7E8 22 44 45 46 00 00 00 00").isEmpty())
 val p=Profile();val direct=Fuel.rate(Input(800.0,1.0,null,null,null,null,false),p)!!;check(direct.method==Method.DIRECT_ECU);near(Fuel.integrate(direct,direct,3.6)!!,0.001);check(Fuel.integrate(direct,direct,20.0)==null);check(Fuel.integrate(null,direct,1.0)==null)
 val maf=Fuel.rate(Input(800.0,null,3.0,null,null,1.0,true),p)!!;near(maf.lph,3*3600/(14.7*745));check(Fuel.integrate(maf,direct,1.0)==null);check(Fuel.rate(Input(800.0,null,3.0,null,null,null,false),p)==null)
 val map=Input(794.0,null,null,36.0,30.0,1.0,true);near(Fuel.rate(map,p)!!.lph,36e3/(287.05*303.15)*0.000658*794/120*0.75*1000*3600/(14.7*745));check(Fuel.rate(map.copy(iat=null),p)==null);check(Fuel.rate(map.copy(rpm=0.0),p)!!.lph==0.0)
 val a=Fix(24.0,67.0,5.0,0.0,0.0);check(Geo.accepted(a,a.copy(seconds=1.0))==0.0);check(Geo.accepted(a,a.copy(lat=25.0,seconds=1.0))==null);check(Geo.accepted(a,a.copy(lat=24.0001,seconds=5.0,speed=3.0))!!>10)
 check(engineState(0.0,0.0)==EngineState.STOPPED_POSSIBLE_ECO);check(engineState(null,0.0)==EngineState.UNKNOWN);check(engineState(800.0,0.0)==EngineState.IDLING)
 val totals=Ledger.total(listOf(Entry(Category.OFFICE,.85,300.0,true),Entry(Category.OFFICE,1.1,300.0,true),Entry(Category.PERSONAL,.4,300.0,true),Entry(Category.OFFICE,5.0,300.0,false)));near(totals.friend.toDouble(),292.5);near(totals.personalCost.toDouble(),120.0);check(totals.excluded==1)
 check(PsoPrice.parse("<td>PREMIER EURO 5</td><td>Rs.315.25/Ltr</td>")==315.25);check(runCatching{PsoPrice.parse("Diesel Rs.350/Ltr")}.isFailure);check(runCatching{PsoPrice.parse("PREMIER EURO 5 Rs.315/Ltr PREMIER EURO 5 Rs.313/Ltr")}.isFailure)
 check(DriveIQ.moving(10000,9500,4000));check(!DriveIQ.moving(10000,4000,1000));check(DriveIQ.canStart(true,false,794.0,true,10000,0));check(!DriveIQ.canStart(true,true,794.0,true,10000,0));check(!DriveIQ.canStart(true,false,0.0,true,10000,0));check(!DriveIQ.canStart(true,false,794.0,true,10000,11000));check(DriveIQ.canEnd(310000,1000,10000,309000));check(!DriveIQ.canEnd(310000,1000,10000,290000));check(!DriveIQ.canEnd(20000,1000,10000,19000))
 val interval=Calibration.Interval(6.0,5.0,110.0,true);check(Calibration.factor(listOf(interval))==null);near(Calibration.factor(listOf(interval,interval))!!,1.2)
}
fun main(){checks();println("Core checks passed: both fixtures, PID bitmaps, ISO-TP, fuel priority and gaps, MAF, MAP, GPS, engine states, accounting, calibration, PSO parser, DriveIQ policy.")}
