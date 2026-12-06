package com.example.data.model

data class WritingComment(
    val commentId: String = "",
    val writingId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhotoUrl: String = "",
    val commentText: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
