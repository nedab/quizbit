package com.example.android_app_test_v1.data

import androidx.room.TypeConverter

/**
 * Room-TypeConverter zwischen `List<String>` (Optionen einer Frage) und JSON-String.
 * Nutzt den eigenen [SimpleJson] (korrektes Escaping, kein externes Paket nötig).
 */
class Converters {

    @TypeConverter
    fun fromOptions(options: List<String>): String = SimpleJson.listToJson(options)

    @TypeConverter
    fun toOptions(json: String): List<String> = SimpleJson.jsonToList(json)
}
