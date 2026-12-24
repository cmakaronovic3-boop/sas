package com.ipdot

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Info(val ip: String, val city: String, val region: String, val country: String,
                val isp: String, val tz: String, val time: String)

object Ip {
    private fun prefs(c: Context) = c.getSharedPreferences("ip", 0)

    fun cached(c: Context): Info {
        val j = JSONObject(prefs(c).getString("json", "{}")!!)
        return Info(j.optString("ip", "---"), j.optString("city", "---"), j.optString("region"),
            j.optString("country"), j.optJSONObject("connection")?.optString("isp") ?: "",
            j.optJSONObject("timezone")?.optString("id") ?: "", prefs(c).getString("time", "--:--")!!)
    }

    /** Вызывать только из фонового потока */
    fun refresh(c: Context): Boolean {
        repeat(2) {
            try {
                val con = URL("https://ipwho.is/?lang=ru").openConnection() as HttpURLConnection
                con.connectTimeout = 2000; con.readTimeout = 2000; con.useCaches = false
                val body = con.inputStream.bufferedReader().use { r -> r.readText() }
                if (JSONObject(body).optBoolean("success")) {
                    val t = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
                    prefs(c).edit().putString("json", body).putString("time", t).apply()
                    return true
                }
            } catch (_: Exception) { Thread.sleep(700) }
        }
        return false
    }
}
