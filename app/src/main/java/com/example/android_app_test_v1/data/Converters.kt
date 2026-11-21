package com.example.android_app_test_v1.data

import androidx.room.TypeConverter
import org.json.JSONArray

/**
 * Room-TypeConverter zwischen `List<String>` (Optionen einer Frage) und JSON-String.
 * org.json übernimmt das korrekte Escaping – keine eigene Serialisierung nötig.
 */
class Converters {

    @TypeConverter
    fun fromOptions(options: List<String>): String = JSONArray(options).toString()

    @TypeConverter
    fun toOptions(json: String): List<String> {
        val arr = JSONArray(json)
        return List(arr.length()) { arr.getString(it) }
    }
}
