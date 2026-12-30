package com.bhoomireel.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class NearbyPlace(val group: String, val name: String, val metres: Double)

private val groups = mapOf(
    "school" to "Schools and colleges", "college" to "Schools and colleges",
    "hospital" to "Hospitals and clinics", "clinic" to "Hospitals and clinics",
    "bus_station" to "Bus and train", "station" to "Bus and train",
    "bank" to "Banks", "marketplace" to "Markets", "fuel" to "Fuel",
)

/** Real places from OpenStreetMap. Only the property's position is sent, never the user's. */
suspend fun loadNearby(at: LatLng): List<NearbyPlace> = withContext(Dispatchers.IO) {
    val query = "[out:json][timeout:20];(" +
        "nwr(around:4000,${at.lat},${at.lng})[amenity~\"^(school|college|hospital|clinic|bus_station|bank|marketplace|fuel)$\"][name];" +
        "nwr(around:10000,${at.lat},${at.lng})[railway=station][name];);out center 200;"
    val connection = URL("https://overpass-api.de/api/interpreter").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 15_000
        connection.readTimeout = 25_000
        connection.doOutput = true
        connection.setRequestProperty("User-Agent", "BhoomiReel-Android/0.1")
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        connection.outputStream.use { it.write(("data=" + URLEncoder.encode(query, "UTF-8")).toByteArray()) }
        if (connection.responseCode != 200) error("Map service answered ${connection.responseCode}")
        parseNearby(connection.inputStream.bufferedReader().use { it.readText() }, at)
    } finally {
        connection.disconnect()
    }
}

fun parseNearby(body: String, from: LatLng): List<NearbyPlace> {
    val elements = Json.parseToJsonElement(body).jsonObject["elements"]?.jsonArray ?: return emptyList()
    return elements.mapNotNull { element ->
        val item = element.jsonObject
        val tags = item["tags"]?.jsonObject ?: return@mapNotNull null
        fun tag(key: String) = tags[key]?.jsonPrimitive?.contentOrNull
        val position: JsonObject = item["center"]?.jsonObject ?: item
        val lat = position["lat"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
        val lng = position["lon"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
        val name = tag("name") ?: return@mapNotNull null
        val group = groups[tag("amenity")] ?: groups[tag("railway")] ?: return@mapNotNull null
        NearbyPlace(group, name, distanceM(from, LatLng(lat, lng)))
    }
        .distinctBy { it.group to it.name }
        .sortedBy { it.metres }
        .groupBy { it.group }
        .flatMap { it.value.take(3) }
}
