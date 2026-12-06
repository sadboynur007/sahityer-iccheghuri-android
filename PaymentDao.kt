package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Payment
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY date DESC")
    fun getAllPayments(): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE status = :status ORDER BY date DESC")
    fun getPaymentsByStatus(status: String): Flow<List<Payment>>

    @Query("SELECT COUNT(*) FROM payments WHERE status = 'pending'")
    fun getPendingPaymentsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM payments WHERE status = 'verified'")
    fun getVerifiedPaymentsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM payments WHERE status = 'rejected'")
    fun getRejectedPaymentsCount(): Flow<Int>

    @Query("SELECT * FROM payments WHERE userId = :userId ORDER BY date DESC")
    fun getPaymentsByUserId(userId: String): Flow<List<Payment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: Payment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<Payment>)

    @Query("SELECT * FROM payments WHERE utrRef = :utrRef LIMIT 1")
    suspend fun getPaymentByUtrDirect(utrRef: String): Payment?

    @Query("SELECT * FROM payments WHERE id = :paymentId LIMIT 1")
    suspend fun getPaymentByIdDirect(paymentId: String): Payment?

    @Query("SELECT * FROM payments")
    suspend fun getAllPaymentsDirect(): List<Payment>

    @Update
    suspend fun updatePayment(payment: Payment)

    @Query("DELETE FROM payments")
    suspend fun clearAllPayments()
}
