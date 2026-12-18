package dev.daika.davy.core.data.parser

import android.content.Context
import dev.daika.davyparsers.ScriptProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class AndroidScriptProviderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var client: OkHttpClient
    private lateinit var provider: AndroidScriptProvider

    @Before
    fun setUp() {
        context = mockk {
            every { cacheDir } returns tempFolder.root
        }
        client = mockk()
        provider = AndroidScriptProvider(context, client)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    private fun mockHttpResponse(code: Int, body: String): Call {
        val call = mockk<Call>()
        every { call.execute() } returns Response.Builder()
            .request(Request.Builder().url("https://cdn.jsdelivr.net/test.js").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Status $code")
            .body(body.toResponseBody())
            .build()
        return call
    }

    @Test
    fun `fetches from CDN and caches script when cache is empty`() = runTest {
        val call = mockHttpResponse(200, "console.log('from-cdn');")
        every { client.newCall(any()) } returns call

        val result = provider.getScript("kodik", forceRefresh = false)

        assertEquals("console.log('from-cdn');", result)
        val cachedFile = File(tempFolder.root, "davy_parsers/kodik.min.js")
        assertEquals("console.log('from-cdn');", cachedFile.readText())
        verify(exactly = 1) { client.newCall(any()) }
    }

    @Test
    fun `returns cached script without network call when forceRefresh is false`() = runTest {
        val cacheDir = File(tempFolder.root, "davy_parsers").apply { mkdirs() }
        File(cacheDir, "kodik.min.js").writeText("console.log('cached');")

        val result = provider.getScript("kodik", forceRefresh = false)

        assertEquals("console.log('cached');", result)
        verify(exactly = 0) { client.newCall(any()) }
    }

    @Test
    fun `overwrites cache from CDN when forceRefresh is true`() = runTest {
        val cacheDir = File(tempFolder.root, "davy_parsers").apply { mkdirs() }
        File(cacheDir, "kodik.min.js").writeText("console.log('old');")

        val call = mockHttpResponse(200, "console.log('new');")
        every { client.newCall(any()) } returns call

        val result = provider.getScript("kodik", forceRefresh = true)

        assertEquals("console.log('new');", result)
        assertEquals("console.log('new');", File(cacheDir, "kodik.min.js").readText())
    }

    @Test
    fun `falls back to stale cache when CDN fails on forceRefresh`() = runTest {
        val cacheDir = File(tempFolder.root, "davy_parsers").apply { mkdirs() }
        File(cacheDir, "kodik.min.js").writeText("console.log('stale-backup');")

        val failingCall = mockk<Call>()
        every { failingCall.execute() } throws IOException("Network error")
        every { client.newCall(any()) } returns failingCall

        val result = provider.getScript("kodik", forceRefresh = true)

        assertEquals("console.log('stale-backup');", result)
    }

    @Test
    fun `falls back to bundled script when CDN fails and cache is empty`() = runTest {
        val call = mockHttpResponse(404, "")
        every { client.newCall(any()) } returns call

        mockkObject(ScriptProvider)
        every { ScriptProvider.getBundledScript("kodik") } returns "console.log('bundled');"

        val result = provider.getScript("kodik", forceRefresh = false)

        assertEquals("console.log('bundled');", result)
        verify(exactly = 1) { ScriptProvider.getBundledScript("kodik") }
    }

    @Test
    fun `fetches from CDN and updates cache when cached script is expired`() = runTest {
        val cacheDir = File(tempFolder.root, "davy_parsers").apply { mkdirs() }
        val cachedFile = File(cacheDir, "kodik.min.js").apply {
            writeText("console.log('expired');")
            setLastModified(System.currentTimeMillis() - AndroidScriptProvider.DEFAULT_TTL_MILLIS - 1_000L)
        }

        val call = mockHttpResponse(200, "console.log('fresh');")
        every { client.newCall(any()) } returns call

        val result = provider.getScript("kodik", forceRefresh = false)

        assertEquals("console.log('fresh');", result)
        assertEquals("console.log('fresh');", cachedFile.readText())
        verify(exactly = 1) { client.newCall(any()) }
    }

    @Test
    fun `falls back to expired cache when CDN fails`() = runTest {
        val cacheDir = File(tempFolder.root, "davy_parsers").apply { mkdirs() }
        File(cacheDir, "kodik.min.js").apply {
            writeText("console.log('expired-backup');")
            setLastModified(System.currentTimeMillis() - AndroidScriptProvider.DEFAULT_TTL_MILLIS - 1_000L)
        }

        val failingCall = mockk<Call>()
        every { failingCall.execute() } throws IOException("Network error")
        every { client.newCall(any()) } returns failingCall

        val result = provider.getScript("kodik", forceRefresh = false)

        assertEquals("console.log('expired-backup');", result)
        verify(exactly = 1) { client.newCall(any()) }
    }
}
