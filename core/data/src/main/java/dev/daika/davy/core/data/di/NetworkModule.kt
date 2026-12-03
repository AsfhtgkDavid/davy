package dev.daika.davy.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.data.api.UnwrappingInterceptor
import dev.daika.davy.core.data.api.YummyApi
import dev.daika.davy.core.data.repository.YummyRepository
import dev.daika.davy.core.domain.repository.AnimeRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
    }
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideYummyApi(okHttpClient: OkHttpClient, json: Json): YummyApi =
        Retrofit.Builder().baseUrl("https://api.yani.tv/").client(
            okHttpClient.newBuilder().addInterceptor(
                UnwrappingInterceptor(json)
            ).build()
        )
            .addConverterFactory(json.asConverterFactory("application/json; charset=utf-8".toMediaType()))
            .build().create(YummyApi::class.java)

    @Provides
    @Singleton
    fun provideAnimeRepository(repository: YummyRepository): AnimeRepository = repository
}
