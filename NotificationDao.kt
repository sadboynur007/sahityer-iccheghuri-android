package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.NotificationItem
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY date DESC")
    fun getNotificationsForUser(userId: String): Flow<List<NotificationItem>>

    @Query("SELECT * FROM notifications WHERE userId = :userId OR (:userEmail != '' AND userId = :userEmail) ORDER BY date DESC")
    fun getNotificationsForUserOrEmail(userId: String, userEmail: String): Flow<List<NotificationItem>>

    @Query("SELECT COUNT(*) FROM notifications WHERE (userId = :userId OR (:userEmail != '' AND userId = :userEmail)) AND isRead = 0")
    fun getUnreadCount(userId: String, userEmail: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationItem)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllAsRead(userId: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId OR (:userEmail != '' AND userId = :userEmail)")
    suspend fun markAllAsReadForUser(userId: String, userEmail: String)

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()
}
