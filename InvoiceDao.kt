package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.InvoiceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {

    @Query("SELECT * FROM invoices WHERE creatorUid = :creatorUid ORDER BY updatedAt DESC, createdAt DESC")
    fun observeInvoicesForCreator(creatorUid: String): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY updatedAt DESC, createdAt DESC")
    fun observeAllInvoicesForAdmin(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE invoiceId = :invoiceId LIMIT 1")
    fun observeInvoiceById(invoiceId: String): Flow<InvoiceEntity?>

    @Query("SELECT * FROM invoices WHERE invoiceId = :invoiceId LIMIT 1")
    suspend fun getInvoiceByIdDirect(invoiceId: String): InvoiceEntity?

    @Query("SELECT * FROM invoices WHERE creatorUid = :creatorUid ORDER BY updatedAt DESC, createdAt DESC")
    suspend fun getInvoicesForCreatorDirect(creatorUid: String): List<InvoiceEntity>

    @Query("SELECT * FROM invoices ORDER BY updatedAt DESC, createdAt DESC")
    suspend fun getAllInvoicesDirect(): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE invoiceNumber = :invoiceNumber")
    suspend fun getInvoicesByNumberDirect(invoiceNumber: String): List<InvoiceEntity>

    @Query(
        "SELECT * FROM invoices WHERE creatorUid = :creatorUid AND syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC', 'SYNC_FAILED') ORDER BY updatedAt ASC"
    )
    suspend fun getPendingSyncInvoicesForCreator(creatorUid: String): List<InvoiceEntity>

    @Query(
        "SELECT * FROM invoices WHERE syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC', 'SYNC_FAILED') ORDER BY updatedAt ASC"
    )
    suspend fun getAllPendingSyncInvoices(): List<InvoiceEntity>

    @Query("SELECT invoiceNumber FROM invoices WHERE invoiceNumber LIKE :prefixPattern")
    suspend fun getInvoiceNumbersMatching(prefixPattern: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoices(invoices: List<InvoiceEntity>)

    /**
     * Financial Safety Rule: Hard deletion is strictly allowed ONLY for DRAFT invoices.
     * ISSUED and CANCELLED records are permanently preserved in history.
     */
    @Query("DELETE FROM invoices WHERE invoiceId = :invoiceId AND creatorUid = :creatorUid AND status = 'DRAFT'")
    suspend fun deleteDraftForCreator(invoiceId: String, creatorUid: String): Int

    @Query("DELETE FROM invoices WHERE invoiceId = :invoiceId AND status = 'DRAFT'")
    suspend fun deleteDraftAsAdmin(invoiceId: String): Int

    /**
     * C02 Privacy Isolation: Removes only already-SYNCED remote cache invoices belonging
     * to other users on logout or account switch. All LOCAL_ONLY, PENDING_SYNC, SYNC_FAILED,
     * and CONFLICT invoices are strictly preserved to guarantee zero offline data loss.
     */
    @Query("DELETE FROM invoices WHERE syncStatus = 'SYNCED' AND creatorUid != :activeUid")
    suspend fun clearSyncedInvoicesForOtherUsers(activeUid: String)
}
