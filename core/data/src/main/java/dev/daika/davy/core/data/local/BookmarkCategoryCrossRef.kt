package dev.daika.davy.core.data.local

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index

@Entity(
    tableName = "bookmark_category_cross_ref",
    primaryKeys = ["animeId", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = BookmarkEntity::class,
            parentColumns = ["animeId"],
            childColumns = ["animeId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = BookmarkCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["categoryId"])],
)
data class BookmarkCategoryCrossRef(
    val animeId: Int,
    val categoryId: Long,
)
