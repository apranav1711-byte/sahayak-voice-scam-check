package com.sahayak.scamguard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Explicit sync only. No number lookup or audio upload happens when the phone rings. */
object Community {
    fun sync(c:Context, base:String, report:String?=null) {
        val url=URL(base.trimEnd('/') + if(report==null) "/api/reputation" else "/api/reports")
        require(url.protocol == "https" && url.userInfo==null && url.query==null && url.ref==null)
        val conn=url.openConnection() as HttpURLConnection
        try {
            conn.instanceFollowRedirects=false
            conn.connectTimeout=4000
            conn.readTimeout=5000
            if(report!=null) {
                conn.requestMethod="POST"
                conn.doOutput=true
                conn.setRequestProperty("Content-Type","application/json")
                conn.outputStream.use { it.write(JSONObject().put("key",report).toString().toByteArray()) }
            }
            require(conn.responseCode in 200..299)
            if(report!=null) return
            val text=conn.inputStream.bufferedReader().use { reader ->
                val chunk=CharArray(4096)
                val data=StringBuilder()
                while(true) {
                    val n=reader.read(chunk)
                    if(n<0) break
                    data.append(chunk,0,n)
                    require(data.length<=750000)
                }
                data.toString()
            }
            val list=JSONArray(text)
            val valid=Regex("[0-9a-f]{64}")
            val set=(0 until list.length()).map { list.getString(it).also { k -> require(valid.matches(k)) } }.toSet()
            Reputation.prefs(c).edit().putStringSet("approved",set).putString("server",base)
                .putLong("syncTime",System.currentTimeMillis()).apply()
        } finally { conn.disconnect() }
    }
}
