package dev.daika.davy.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.data.preference.OnboardingPreferences
import dev.daika.davy.core.domain.repository.OnboardingPreferencesRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class OnboardingModule {

    @Binds
    @Singleton
    abstract fun bindOnboardingPreferencesRepository(
        impl: OnboardingPreferences,
    ): OnboardingPreferencesRepository
}
