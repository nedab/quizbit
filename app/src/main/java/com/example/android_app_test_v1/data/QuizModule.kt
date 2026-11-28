package com.example.android_app_test_v1.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import android.os.SystemClock
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Qualifier für den IO-Dispatcher (DB/Datei), injizierbar und in Tests austauschbar. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/**
 * Hilt-Modul: stellt die Room-Datenbank (inkl. Migrationen), das DAO, den IO-Dispatcher
 * und die Uhr als Singletons bereit. Das Repository hängt per `@Inject constructor` daran.
 */
@Module
@InstallIn(SingletonComponent::class)
object QuizModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): QuizDatabase =
        Room.databaseBuilder(context, QuizDatabase::class.java, "quiz.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides
    fun provideQuizDao(database: QuizDatabase): QuizDao = database.quizDao()

    /** DataStore für die App-Einstellungen (Dark Mode …) – siehe [SettingsRepository]. */
    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.settingsDataStore

    @IoDispatcher
    @Provides
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    /**
     * Uhr als injizierbare Funktion (ms seit Gerätestart, monotonic) – in Tests durch
     * eine feste Uhr ersetzbar, damit Antwortzeiten deterministisch prüfbar sind.
     */
    @Provides
    fun provideClock(): () -> Long = SystemClock::elapsedRealtime
}
