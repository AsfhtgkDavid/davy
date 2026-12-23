package dev.daika.davy.core.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import dev.daika.davy.core.domain.model.AnimeStatus
import dev.daika.davy.core.domain.model.Bookmark

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val animeId: Int,
    val title: String,
    val poster: String,
    val statusId: Int,
    val addedAt: Long,
) {
    fun toDomain(categoryIds: Set<Long> = emptySet()) = Bookmark(
        animeId = animeId,
        title = title,
        poster = poster,
        status = AnimeStatus.map[statusId] ?: AnimeStatus.RELEASED,
        addedAt = addedAt,
        categoryIds = categoryIds,
    )

    companion object {
        fun fromDomain(bookmark: Bookmark) = BookmarkEntity(
            animeId = bookmark.animeId,
            title = bookmark.title,
            poster = bookmark.poster,
            statusId = bookmark.status.id,
            addedAt = bookmark.addedAt,
        )
    }
}
