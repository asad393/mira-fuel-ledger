package com.mirafuel.ledger.obd
import com.mirafuel.ledger.bluetooth.Elm
class Session(private val elm: Elm,private val header: String="7DF",private val preferredEcu: String?=null) {
 var ecu: String?=null; private set
 val supported=mutableSetOf<Int>(); val tested=mutableSetOf<Int>()
 suspend fun initialize() { require(header.matches(Regex("[0-9A-Fa-f]{3}"))); for(c in listOf("ATZ","ATE0","ATL0","ATS1","ATH1","ATSP6","ATCAF1","ATSH$header","ATAT1","ATST64")) { val r=elm.command(c); if(c!="ATZ" && !r.contains("OK",true)) error("Adapter rejected $c: $r") }; for(base in 0..224 step 32) { val raw=elm.command("01%02X".format(base)); val f=Obd.response(raw,base,ecu ?: preferredEcu) ?: if(base==0 && preferredEcu==null) Obd.response(raw,base) else null; if(f==null || f.payload.size<6) { if(base==0) error("No supported PID response"); break }; ecu=f.ecu; tested.addAll(base+1..base+32); supported.addAll(Obd.supported(base,f.payload.drop(2))); if(base+32 !in supported) break } }
 suspend fun read(pid: Int): Pair<String,Obd.Value?> { require(pid in supported); val raw=elm.command("01%02X".format(pid)); return raw to Obd.response(raw,pid,ecu)?.let{Obd.decode(pid,it.payload.drop(2))} }
}
