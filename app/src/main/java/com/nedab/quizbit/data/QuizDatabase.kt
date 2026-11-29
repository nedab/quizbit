package com.nedab.quizbit.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Central database (SQLite via Room), currently version 3.
 *
 * There is only **one** way to get the DB: Hilt (see [QuizModule.provideDatabase];
 * the migrations live in [MigrationsKt]). A second manual singleton
 * would be a duplicate path – deliberately avoided.
 *
 * The schema is exported to `app/schemas/` (KSP arg `room.schemaLocation`),
 * so future migrations can be tested.
 */
@Database(
    entities = [
        QuestionSetEntity::class,
        QuestionEntity::class,
        LevelStateEntity::class,
        CollectionEntity::class,
        ProfileEntity::class,
        RoundScoreEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class QuizDatabase : RoomDatabase() {

    abstract fun quizDao(): QuizDao
}
