package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AdminAction
import kotlinx.coroutines.flow.Flow

@Dao
interface AdminActionDao {
    @Query("SELECT * FROM admin_actions ORDER BY createdAt DESC")
    fun getAllActions(): Flow<List<AdminAction>>

    @Query("SELECT * FROM admin_actions WHERE targetId = :targetId AND targetType = :targetType ORDER BY createdAt DESC")
    fun observeActionsForTarget(targetId: String, targetType: String = "invoice"): Flow<List<AdminAction>>

    @Query("SELECT * FROM admin_actions WHERE targetId = :targetId AND targetType = :targetType ORDER BY createdAt DESC")
    suspend fun getActionsForTargetDirect(targetId: String, targetType: String = "invoice"): List<AdminAction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAction(action: AdminAction)

    @Query("DELETE FROM admin_actions")
    suspend fun clearAllActions()
}
