package com.nedab.quizbit.data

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

/** Qualifier for the IO dispatcher (DB/file), injectable and replaceable in tests. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/**
 * Hilt module: provides the Room database (incl. migrations), the DAO, the IO dispatcher
 * and the clock as singletons. The repository depends on it via `@Inject constructor`.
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

    /** DataStore for app settings (dark mode …) – see [SettingsRepository]. */
    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.settingsDataStore

    @IoDispatcher
    @Provides
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    /**
     * Clock as an injectable function (ms since device boot, monotonic) – replaceable with
     * a fixed clock in tests so answer times are deterministic.
     */
    @Provides
    fun provideClock(): () -> Long = SystemClock::elapsedRealtime
}
