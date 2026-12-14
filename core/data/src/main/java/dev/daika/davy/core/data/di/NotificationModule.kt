package dev.daika.davy.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.data.notification.WorkManagerEpisodeNotificationScheduler
import dev.daika.davy.core.data.preference.NotificationPreferences
import dev.daika.davy.core.domain.notification.EpisodeNotificationScheduler
import dev.daika.davy.core.domain.repository.NotificationPreferencesRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {

    @Binds
    @Singleton
    abstract fun bindNotificationPreferencesRepository(
        impl: NotificationPreferences
    ): NotificationPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindEpisodeNotificationScheduler(
        impl: WorkManagerEpisodeNotificationScheduler
    ): EpisodeNotificationScheduler
}
