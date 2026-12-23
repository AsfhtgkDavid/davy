package dev.daika.davy.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.data.preference.BookmarkPreferences
import dev.daika.davy.core.data.repository.LocalBookmarkCategoryRepository
import dev.daika.davy.core.data.repository.LocalBookmarkRepository
import dev.daika.davy.core.domain.repository.BookmarkCategoryRepository
import dev.daika.davy.core.domain.repository.BookmarkPreferencesRepository
import dev.daika.davy.core.domain.repository.BookmarkRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BookmarkModule {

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
}
