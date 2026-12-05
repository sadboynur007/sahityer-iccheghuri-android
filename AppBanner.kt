package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_banners")
data class AppBanner(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val imageUrl: String = "",
    val date: Long = System.currentTimeMillis(),
    val expiresAt: Long = 0L,
    val isActive: Boolean = true,
    val createdBy: String = "Admin"
)
