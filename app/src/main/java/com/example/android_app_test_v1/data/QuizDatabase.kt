package com.example.android_app_test_v1.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Zentrale Datenbank (SQLite via Room), Version 1.
 *
 * Das Schema wird nach `app/schemas/` exportiert (KSP-Argument `room.schemaLocation`),
 * damit künftige Migrationen getestet werden können.
 */
@Database(
    entities = [
        QuestionSetEntity::class,
        QuestionEntity::class,
        LevelStateEntity::class,
        CollectionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class QuizDatabase : RoomDatabase() {

    abstract fun quizDao(): QuizDao

    companion object {
        @Volatile
        private var instance: QuizDatabase? = null

        /** Singleton-Zugriff; legt die DB beim ersten Aufruf an. */
        fun get(context: Context): QuizDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuizDatabase::class.java,
                    "quiz.db",
                ).build().also { instance = it }
            }
    }
}
