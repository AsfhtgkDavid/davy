package dev.daika.davy.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.daika.davy.core.data.parser.AndroidScriptProvider
import dev.daika.davyparsers.Parser
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ParserModule {
    @Provides
    @Singleton
    fun provideParsers(
        client: OkHttpClient,
        scriptProvider: AndroidScriptProvider,
    ): List<Parser> = Parser.getAllParsers(client, scriptProvider)
}