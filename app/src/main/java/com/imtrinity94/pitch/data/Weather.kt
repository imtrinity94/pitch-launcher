package com.imtrinity94.pitch.data

import com.imtrinity94.pitch.core.Sky
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** A place chosen by name. Pitch never asks the phone where it is. */
data class Town(val name: String, val region: String, val lat: Double, val lon: Double) {
    fun line() = "$name|$region|$lat|$lon"

    companion object {
        fun of(line: String): Town? {
            val p = line.split('|')
            if (p.size != 4) return null
            return Town(p[0], p[1], p[2].toDoubleOrNull() ?: return null, p[3].toDoubleOrNull() ?: return null)
        }
    }
}

/** What it is like outside, in Celsius, and when that was learned. */
data class Air(val celsius: Float, val sky: Sky?, val at: Long)

/** The weather outside, from Open-Meteo. It needs no account, and is sent only the town's position. */
object Weather {
    /** Towns called [name], or null when there is no connection. */
    fun towns(name: String, language: String): List<Town>? = read("https://geocoding-api.open-meteo.com/v1/search?count=8&name=${URLEncoder.encode(name, "UTF-8")}&language=${URLEncoder.encode(language, "UTF-8")}")?.let(::towns)

    fun towns(json: String): List<Town>? = runCatching {
        val all = JSONObject(json).optJSONArray("results") ?: return emptyList()
        (0 until all.length()).map { i ->
            val o = all.getJSONObject(i)
            fun word(k: String) = o.optString(k).replace('|', ' ')
            Town(word("name"), listOf(word("admin1"), word("country")).filter { it.isNotEmpty() }.distinct().joinToString(", "), o.getDouble("latitude"), o.getDouble("longitude"))
        }
    }.getOrNull()

    fun now(t: Town): Air? = read(String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code,is_day", t.lat, t.lon))?.let(::now)

    fun now(json: String): Air? = runCatching {
        val o = JSONObject(json).getJSONObject("current")
        Air(o.getDouble("temperature_2m").toFloat(), Sky.of(o.optInt("weather_code", -1), o.optInt("is_day", 1) == 1), System.currentTimeMillis())
    }.getOrNull()

    private fun read(address: String): String? = runCatching {
        val c = URL(address).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 8000
            // Without this, Android would add the phone's model.
            c.setRequestProperty("User-Agent", "Pitch")
            if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
        } finally { c.disconnect() }
    }.getOrNull()
}
