package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationItem(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val date: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val writingId: String? = null
)
