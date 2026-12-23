package dev.daika.davy.core.data.local

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import dev.daika.davy.core.domain.model.BookmarkCategory

@Entity(tableName = "bookmark_categories")
data class BookmarkCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long,
    val sortOrder: Int,
)

data class BookmarkCategoryWithCount(
    @Embedded val category: BookmarkCategoryEntity,
    val bookmarkCount: Int,
) {
    fun toDomain() = BookmarkCategory(
        id = category.id,
        name = category.name,
        createdAt = category.createdAt,
        sortOrder = category.sortOrder,
        bookmarkCount = bookmarkCount,
    )
}
