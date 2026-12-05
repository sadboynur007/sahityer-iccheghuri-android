package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "featured_authors")
data class FeaturedAuthor(
    @PrimaryKey val id: String,
    val name: String,
    val photoUrl: String = "",
    val shortBio: String = "",
    val isActive: Boolean = true,
    val displayOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
