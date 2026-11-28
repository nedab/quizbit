package com.example.android_app_test_v1.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Zentrale Datenbank (SQLite via Room), aktuell Version 2.
 *
 * Es gibt nur **einen** Weg, die DB zu bekommen: Hilt (siehe [QuizModule.provideDatabase],
 * dort hängen auch die Migrationen aus [MigrationsKt]). Ein zweites manuelles Singleton
 * wäre ein doppelter Pfad – gewollt vermieden.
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
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class QuizDatabase : RoomDatabase() {

    abstract fun quizDao(): QuizDao
}
