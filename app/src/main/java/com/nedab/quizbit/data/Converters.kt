package com.nedab.quizbit.data

import androidx.room.TypeConverter

/** Room type converter between `List<String>` (options of a question) and a JSON string. Uses our own [SimpleJson] (correct escaping, no external package needed). */
class Converters {

    @TypeConverter
    fun fromOptions(options: List<String>): String = SimpleJson.listToJson(options)

    @TypeConverter
    fun toOptions(json: String): List<String> = SimpleJson.jsonToList(json)
}
