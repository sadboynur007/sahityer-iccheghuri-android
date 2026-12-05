package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MembershipPlan
import kotlinx.coroutines.flow.Flow

@Dao
interface MembershipPlanDao {
    @Query("SELECT * FROM membership_plans ORDER BY displayOrder ASC")
    fun getAllPlans(): Flow<List<MembershipPlan>>

    @Query("SELECT * FROM membership_plans WHERE isActive = 1 AND isAvailable = 1 ORDER BY displayOrder ASC")
    fun getAvailablePlans(): Flow<List<MembershipPlan>>

    @Query("SELECT * FROM membership_plans ORDER BY displayOrder ASC")
    suspend fun getAllPlansDirect(): List<MembershipPlan>

    @Query("SELECT * FROM membership_plans WHERE id = :id LIMIT 1")
    suspend fun getPlanByIdDirect(id: String): MembershipPlan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: MembershipPlan)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlans(plans: List<MembershipPlan>)

    @Update
    suspend fun updatePlan(plan: MembershipPlan)

    @Query("DELETE FROM membership_plans WHERE id = :id")
    suspend fun deletePlanById(id: String)
}
