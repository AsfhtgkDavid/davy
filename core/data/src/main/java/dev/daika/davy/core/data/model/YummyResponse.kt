package dev.daika.davy.core.data.model

import kotlinx.serialization.Serializable

@Serializable
data class YummyResponse<T>(
    val response: T
)
