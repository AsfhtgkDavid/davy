package dev.daika.davy.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.domain.notification.EpisodeNotifier
import dev.daika.davy.notification.AndroidEpisodeNotifier
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppNotificationModule {

    @Binds
    @Singleton
    abstract fun bindEpisodeNotifier(impl: AndroidEpisodeNotifier): EpisodeNotifier
}
