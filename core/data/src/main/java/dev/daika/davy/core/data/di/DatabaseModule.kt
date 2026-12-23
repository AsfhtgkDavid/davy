package dev.daika.davy.core.data.di

import android.content.Context
import androidx.room3.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import dev.daika.davy.core.data.local.BookmarkCategoryDao
import dev.daika.davy.core.data.local.BookmarkDao
import dev.daika.davy.core.data.local.DavyDatabase
import dev.daika.davy.core.data.local.WatchHistoryDao
import dev.daika.davy.core.data.preference.BookmarkPreferences
import dev.daika.davy.core.data.repository.LocalBookmarkCategoryRepository
import dev.daika.davy.core.data.repository.LocalBookmarkRepository
import dev.daika.davy.core.data.repository.LocalHistoryRepository
import dev.daika.davy.core.domain.repository.BookmarkCategoryRepository
import dev.daika.davy.core.domain.repository.BookmarkPreferencesRepository
import dev.daika.davy.core.domain.repository.BookmarkRepository
import dev.daika.davy.core.domain.repository.HistoryRepository
import dev.daika.davy.core.domain.tracker.TrackingProvider
import dev.daika.davy.core.domain.usecase.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class HistoryBindModule {
    @Binds
    @Singleton
    abstract fun bindHistoryRepository(impl: LocalHistoryRepository): HistoryRepository

    @Binds
    @Singleton
    abstract fun bindBookmarkRepository(impl: LocalBookmarkRepository): BookmarkRepository

    @Binds
    @Singleton
    abstract fun bindBookmarkCategoryRepository(
        impl: LocalBookmarkCategoryRepository,
    ): BookmarkCategoryRepository

    @Binds
    @Singleton
    abstract fun bindBookmarkPreferencesRepository(
        impl: BookmarkPreferences,
    ): BookmarkPreferencesRepository

    @Multibinds
    abstract fun bindTrackingProviders(): Set<TrackingProvider>
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DavyDatabase =
        Room.databaseBuilder(context, DavyDatabase::class.java, "davy.db").build()

    @Provides
    fun provideWatchHistoryDao(db: DavyDatabase): WatchHistoryDao = db.watchHistoryDao()

    @Provides
    fun provideBookmarkDao(db: DavyDatabase): BookmarkDao = db.bookmarkDao()

    @Provides
    fun provideBookmarkCategoryDao(db: DavyDatabase): BookmarkCategoryDao = db.bookmarkCategoryDao()

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
