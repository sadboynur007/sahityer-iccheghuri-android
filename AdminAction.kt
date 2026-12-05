package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "admin_actions")
data class AdminAction(
    @PrimaryKey val id: String,
    val adminUid: String,
    val adminEmail: String,
    val actionType: String, // "delete_writing", "approve_writing", "reject_writing", "create_notice", "edit_notice", "delete_notice", "verify_payment"
    val targetId: String,
    val targetType: String, // "writing", "notice", "payment"
    val details: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
