package dev.daika.davy.core.domain.model

data class BookmarkCategory(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val sortOrder: Int,
    val bookmarkCount: Int = 0,
)
