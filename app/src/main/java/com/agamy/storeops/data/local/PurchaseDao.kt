package com.agamy.storeops.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierDao {

    @Query(
        """
        SELECT * FROM suppliers
        WHERE isArchived = 0
        ORDER BY name ASC
        """
    )
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE id = :supplierId")
    suspend fun getSupplier(supplierId: Long): SupplierEntity?

    @Insert
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("UPDATE suppliers SET isArchived = 1 WHERE id = :supplierId")
    suspend fun archiveSupplier(supplierId: Long)
}

@Dao
interface PurchaseDao {

    @Insert
    suspend fun insertPurchase(purchase: PurchaseEntity): Long

    @Insert
    suspend fun insertItems(items: List<PurchaseItemEntity>)

    @Query(
        """
        SELECT * FROM purchases
        ORDER BY createdAt DESC, id DESC
        """
    )
    fun observePurchases(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE id = :purchaseId")
    suspend fun getPurchase(purchaseId: Long): PurchaseEntity?

    @Query(
        """
        SELECT * FROM purchase_items
        WHERE purchaseId = :purchaseId
        ORDER BY id ASC
        """
    )
    suspend fun getItems(purchaseId: Long): List<PurchaseItemEntity>

    @Query(
        """
        UPDATE purchases
        SET status = :status
        WHERE id = :purchaseId
        """
    )
    suspend fun updateStatus(
        purchaseId: Long,
        status: PurchaseStatus
    )

    @Query(
        """
        SELECT COALESCE(SUM(total - paidAmount), 0)
        FROM purchases
        WHERE supplierId = :supplierId
          AND status = 'COMPLETED'
        """
    )
    fun observeSupplierBalance(supplierId: Long): Flow<Long>
}