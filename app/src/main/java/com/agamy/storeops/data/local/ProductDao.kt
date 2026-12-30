package com.agamy.storeops.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow


@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: Long)
}


@Dao
interface ProductDao {
    @Query(
        """
        SELECT * FROM products
        WHERE isArchived = 0
        AND (:query = '' OR name LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%')
        AND (:categoryId IS NULL OR categoryId = :categoryId)
        ORDER BY name ASC
        """
    )
    fun observeProducts(query: String, categoryId: Long?): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :productId")

    suspend fun getProduct(productId: Long): ProductEntity?

    @Query(
        """
        SELECT * FROM products
        WHERE isArchived = 0 AND barcode = :barcode
        LIMIT 1
        """
    )
    suspend fun getProductByBarcode(barcode: String): ProductEntity?

    @Query(
        """
        SELECT * FROM products
        WHERE isArchived = 0 AND stockQuantity <= lowStockThreshold
        ORDER BY stockQuantity ASC
        """
    )

    fun observeLowStockProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("UPDATE products SET isArchived = 1, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun archiveProduct(productId: Long, updatedAt: Long)

    @Query(
        """
        UPDATE products
        SET stockQuantity = stockQuantity + :quantityChange, updatedAt = :updatedAt
        WHERE id = :productId
        """
    )
    suspend fun changeStock(productId: Long, quantityChange: Int, updatedAt: Long)
}

@Dao
interface StockMovementDao {
    @Insert
    suspend fun insertMovement(movement: StockMovementEntity): Long

    @Query("SELECT * FROM stock_movements WHERE productId = :productId ORDER BY createdAt DESC")
    fun observeMovements(productId: Long): Flow<List<StockMovementEntity>>
}