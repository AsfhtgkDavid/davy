package dev.daika.davy.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteIdsDto(
    @SerialName("myanimelist_id")
    val malId: Int? = null,
)
