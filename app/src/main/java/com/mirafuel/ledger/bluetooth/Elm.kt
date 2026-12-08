package com.mirafuel.ledger.bluetooth
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.*
import java.util.UUID
import java.io.IOException
interface Elm: AutoCloseable { suspend fun command(s: String): String }
class ClassicElm(private val device: BluetoothDevice,private val timeoutMs: Long=2500): Elm {
 private var socket: BluetoothSocket?=null
 suspend fun connect() = withContext(Dispatchers.IO) { val s=device.createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")); socket=s; s.connect() }
 override suspend fun command(s: String): String = withContext(Dispatchers.IO) {
   val sock=socket ?: throw IOException("Not connected"); val input=sock.inputStream; sock.outputStream.write((s+"\r").toByteArray()); sock.outputStream.flush(); val result=StringBuilder(); val deadline=android.os.SystemClock.elapsedRealtime()+timeoutMs
   while(android.os.SystemClock.elapsedRealtime()<deadline) { ensureActive(); if(input.available()==0) { delay(10); continue }; val c=input.read(); if(c<0) throw IOException("Disconnected"); if(c==62) return@withContext result.toString(); result.append(c.toChar()); if(result.length>65536) throw IOException("Oversized response") }; throw IOException("ELM timeout")
 }
 override fun close(){ runCatching{socket?.close()}; socket=null }
}
// Fixture adapter: deliberately does not advertise unknown vehicle PIDs.
class SimElm(private val fixture: Int=0): Elm {
 private val a=mapOf(1 to "00000000",3 to "0200",4 to "32",5 to "87",6 to "84",7 to "83",11 to "24",12 to "11C8",66 to "3520")
 private val b=a+mapOf(4 to "38",5 to "7D",6 to "8A",7 to "8F",12 to "0C68",66 to "3A34")
 override suspend fun command(s: String): String { if(s.startsWith("AT")) return "OK"; val p=s.takeLast(2).toInt(16); val values=if(fixture==0)a else b; val data=if(p%32==0) { val bits=(1..32).fold(0L){ acc,i -> if(values.containsKey(p+i) || (i==32 && values.keys.any{it>p+32})) acc or (1L shl (32-i)) else acc }; "%08X".format(bits) } else values[p] ?: return "NO DATA"; return "7E8 %02X 41 %02X %s".format(2+data.length/2,p,data.chunked(2).joinToString(" ")) }
 override fun close(){}
}
