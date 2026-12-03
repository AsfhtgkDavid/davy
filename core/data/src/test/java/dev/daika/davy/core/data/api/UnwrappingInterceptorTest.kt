package dev.daika.davy.core.data.api

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnwrappingInterceptorTest {

    private fun createClient(
        responseCode: Int = 200,
        responseBody: String?,
        contentType: String? = "application/json; charset=utf-8",
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(UnwrappingInterceptor(Json { ignoreUnknownKeys = true }))
            .addInterceptor { chain ->
                val mediaType = contentType?.toMediaType()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(responseCode)
                    .message("OK")
                    .body((responseBody ?: "").toResponseBody(mediaType))
                    .build()
            }
            .build()
    }

    private fun executeGet(client: OkHttpClient): Response {
        val request = Request.Builder()
            .url("https://api.yani.tv/test")
            .build()
        return client.newCall(request).execute()
    }

    @Test
    fun `unwraps response object when response key is present`() {
        val raw = """{"response": {"id": 42, "title": "Elaina"}}"""
        val client = createClient(responseBody = raw)

        executeGet(client).use { response ->
            assertEquals("""{"id":42,"title":"Elaina"}""", response.body.string())
        }
    }

    @Test
    fun `keeps original body when response key is absent`() {
        val raw = """{"data": {"id": 1}}"""
        val client = createClient(responseBody = raw)

        executeGet(client).use { response ->
            assertEquals(raw, response.body.string())
        }
    }

    @Test
    fun `keeps original body when response is not successful`() {
        val raw = """{"response": {"error": "not found"}}"""
        val client = createClient(responseCode = 404, responseBody = raw)

        executeGet(client).use { response ->
            assertEquals(404, response.code)
            assertEquals(raw, response.body.string())
        }
    }

    @Test
    fun `keeps original body when json is malformed`() {
        val raw = "not a valid json"
        val client = createClient(responseBody = raw)

        executeGet(client).use { response ->
            assertEquals(raw, response.body.string())
        }
    }

    @Test
    fun `preserves original content type header`() {
        val raw = """{"response": {"ok": true}}"""
        val client = createClient(
            responseBody = raw,
            contentType = "application/json; charset=utf-8"
        )

        executeGet(client).use { response ->
            assertEquals(
                "application/json; charset=utf-8",
                response.body.contentType()?.toString()
            )
        }
    }

    @Test
    fun `handles null content type without crashing`() {
        val raw = """{"response": {"ok": true}}"""
        val client = createClient(responseBody = raw, contentType = null)

        executeGet(client).use { response ->
            assertNull(response.body.contentType())
            assertEquals("""{"ok":true}""", response.body.string())
        }
    }
}