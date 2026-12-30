package com.bhoomireel.app.data

import kotlinx.serialization.json.Json
import java.io.File

/**
 * Keeps everything in one file on the phone.
 * To go live, replace this with calls to your server and keep the functions in Actions.kt.
 */
class Store(private val file: File) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): AppState? {
        if (!file.exists()) return null
        return try {
            json.decodeFromString(AppState.serializer(), file.readText())
        } catch (e: Exception) {
            // Keep the unreadable file so nothing is lost for good, and start again.
            file.copyTo(File(file.path + ".unreadable"), overwrite = true)
            null
        }
    }

    @Synchronized
    fun save(state: AppState) {
        val temp = File(file.path + ".tmp")
        temp.writeText(json.encodeToString(AppState.serializer(), state))
        if (!temp.renameTo(file)) temp.copyTo(file, overwrite = true)
    }
}
