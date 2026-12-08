package com.mirafuel.ledger.accounting
import java.net.URL
import javax.net.ssl.HttpsURLConnection
object PsoPrice {
 const val URL_STRING="https://www.psopk.com/en/fuels/fuel-prices"
 fun parse(html:String):Double {
  val text=html.replace(Regex("<[^>]+>")," ").replace("&nbsp;"," ").replace(Regex("\\s+")," ")
  val matches=Regex("PREMIER\\s+EURO\\s*5\\s*(?:[|:]\\s*)?Rs\\.?\\s*([0-9]+(?:\\.[0-9]+)?)\\s*/\\s*Ltr",RegexOption.IGNORE_CASE).findAll(text).map{it.groupValues[1].toDouble()}.distinct().toList()
  require(matches.size==1 && matches[0] in 50.0..1500.0){"PSO petrol price could not be verified; retain previous price"};return matches[0]
 }
 fun fetch():Double {val c=URL(URL_STRING).openConnection() as HttpsURLConnection;c.connectTimeout=10000;c.readTimeout=10000;try{require(c.responseCode==200);return parse(c.inputStream.bufferedReader().use{it.readText()})}finally{c.disconnect()}}
}
