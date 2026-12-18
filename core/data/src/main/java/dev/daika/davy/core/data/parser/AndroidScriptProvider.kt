package dev.daika.davy.core.data.parser

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.daika.davyparsers.ScriptProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidScriptProvider internal constructor(
    context: Context,
    private val client: OkHttpClient,
    private val ttlMillis: Long = DEFAULT_TTL_MILLIS,
    private val clock: () -> Long = System::currentTimeMillis,
) : ScriptProvider {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        client: OkHttpClient,
    ) : this(context, client, DEFAULT_TTL_MILLIS, System::currentTimeMillis)

    private val scriptsDir = File(context.cacheDir, "davy_parsers").apply { mkdirs() }
    private val mutexes = ConcurrentHashMap<String, Mutex>()

    override suspend fun getScript(parserId: String, forceRefresh: Boolean): String =
        mutexes.computeIfAbsent(parserId) { Mutex() }.withLock {
            val cachedFile = File(scriptsDir, "$parserId.min.js")

            if (!forceRefresh && isCacheValid(cachedFile)) {
                return@withLock withContext(Dispatchers.IO) { cachedFile.readText() }
            }

            val url =
                "https://cdn.jsdelivr.net/gh/AsfhtgkDavid/davy-parsers@main/scripts/$parserId.min.js"
            val downloaded = fetchFromCdn(url)

            if (downloaded != null) {
                withContext(Dispatchers.IO) { cachedFile.writeText(downloaded) }
                return@withLock downloaded
            }

            if (cachedFile.exists() && cachedFile.length() > 0L) {
                withContext(Dispatchers.IO) { cachedFile.readText() }
            } else {
                ScriptProvider.getBundledScript(parserId)
            }
        }

    private fun isCacheValid(file: File): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        val age = clock() - file.lastModified()
        return age in 0 until ttlMillis
    }

    private suspend fun fetchFromCdn(url: String): String? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body.string()
                        .takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    companion object {
        val DEFAULT_TTL_MILLIS: Long = TimeUnit.HOURS.toMillis(24)
    }
}
