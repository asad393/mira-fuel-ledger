package com.mirafuel.ledger.obd

data class Frame(val ecu: String, val payload: List<Int>)
object Obd {
    // ELM CAF1, headers on: accepts formatted single/multiline and raw ISO-TP frames.
    fun frames(raw: String): List<Frame> {
        val out = mutableListOf<Frame>()
        data class Pending(val size: Int, val data: MutableList<Int>, var seq: Int = 1)
        val pending = mutableMapOf<String, Pending>()
        for (line in raw.uppercase().split('\r','\n')) {
            val s = line.trim().replace(Regex("\\s+"), "")
            if (!s.matches(Regex("[0-9A-F]+")) || s.length < 7) continue
            val ecu = s.take(3); val body = s.drop(3)
            if (body.length % 2 != 0) continue
            val b = body.chunked(2).map { it.toInt(16) }
            when (b[0] shr 4) {
                0 -> { val n = b[0] and 15; if (n in 1..(b.size-1)) out += Frame(ecu,b.drop(1).take(n)) }
                1 -> if (b.size >= 2) { val n = ((b[0] and 15) shl 8) + b[1]; if(n > b.size-2) pending[ecu] = Pending(n,b.drop(2).toMutableList()) }
                2 -> { val p = pending[ecu] ?: continue; if ((b[0] and 15) != p.seq % 16) { pending.remove(ecu); continue }; p.seq++; p.data.addAll(b.drop(1)); if(p.data.size >= p.size) { out += Frame(ecu,p.data.take(p.size)); pending.remove(ecu) } }
                4 -> out += Frame(ecu,b)
            }
        }
        return out
    }
    fun response(raw: String,pid: Int,ecu: String? = null) = frames(raw).firstOrNull { (ecu == null || it.ecu == ecu) && it.payload.take(2)==listOf(0x41,pid) }
    fun supported(base: Int, bytes: List<Int>): Set<Int> { require(bytes.size >= 4); return (1..32).filter { i -> bytes[(i-1)/8] and (1 shl (7-(i-1)%8)) != 0 }.map { base+it }.toSet() }
    data class Value(val number: Double,val unit: String)
    fun decode(pid: Int,b: List<Int>): Value? {
        val a=b.getOrNull(0)?.toDouble() ?: return null; val c=b.getOrNull(1)?.toDouble(); val w=c?.let { a*256+it }
        return when(pid) {
            1 -> Value(a.toInt().and(127).toDouble(),"DTC count")
            3 -> Value(a,"status bits")
            4,17,47,69 -> Value(a*100/255,"%")
            5,15 -> Value(a-40,"°C")
            6,7 -> Value((a-128)*100/128,"%")
            11,51 -> Value(a,"kPa")
            12 -> w?.let { Value(it/4,"rpm") }
            13 -> Value(a,"km/h")
            14 -> Value(a/2-64,"°")
            16 -> w?.let { Value(it/100,"g/s") }
            49 -> w?.let { Value(it,"km since DTC clear") }
            66 -> w?.let { Value(it/1000,"V") }
            68 -> w?.let { Value(it/32768,"lambda") }
            94 -> w?.let { Value(it/20,"L/h") }
            in 52..59 -> w?.let { Value(it/32768,"lambda") }
            else -> null
        }
    }
}
