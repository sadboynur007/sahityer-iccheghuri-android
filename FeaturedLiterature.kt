package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "featured_literature")
data class FeaturedLiterature(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val title: String,
    val type: String, // e.g., "কবিতা", "গল্প"
    val content: String,
    val excerpt: String = "",
    val coverImageUrl: String = "",
    val isActive: Boolean = true,
    val displayOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
