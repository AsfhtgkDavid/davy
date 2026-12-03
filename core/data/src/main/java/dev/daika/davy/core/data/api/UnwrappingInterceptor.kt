package dev.daika.davy.core.data.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

internal class UnwrappingInterceptor(private val json: Json) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.isSuccessful) {
            val rawJson = response.peekBody(Long.MAX_VALUE).string()
            try {
                val jsonObject = json.parseToJsonElement(rawJson).jsonObject
                val unwrappedJson = jsonObject["response"]?.toString() ?: return response
                val contentType = response.body.contentType()
                return response.newBuilder().body(unwrappedJson.toResponseBody(contentType))
                    .build()
            } catch (e: Exception) {
                return response
            }
        }
        return response
    }
}