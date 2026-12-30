package com.agamy.storeops.data.repository

import androidx.room.withTransaction
import com.agamy.storeops.data.local.CategoryDao
import com.agamy.storeops.data.local.CategoryEntity
import com.agamy.storeops.data.local.ProductDao
import com.agamy.storeops.data.local.ProductEntity
import com.agamy.storeops.data.local.StockMovementDao
import com.agamy.storeops.data.local.StockMovementEntity
import com.agamy.storeops.data.local.StockMovementReason
import com.agamy.storeops.data.local.StoreOpsDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class ProductRepository @Inject constructor(
    private val database: StoreOpsDatabase,
    private val categoryDao: CategoryDao,
    private val productDao: ProductDao,
    private val stockMovementDao: StockMovementDao
) {
    fun observeCategories(): Flow<List<CategoryEntity>> =
        categoryDao.observeCategories()

    fun observeProducts(query: String, categoryId: Long?): Flow<List<ProductEntity>> =
        productDao.observeProducts(query.trim(), categoryId)

    fun observeLowStockProducts(): Flow<List<ProductEntity>> =
        productDao.observeLowStockProducts()

    suspend fun getProductByBarcode(barcode: String): ProductEntity? =
        productDao.getProductByBarcode(barcode.trim())

    suspend fun addCategory(name: String): Long =
        categoryDao.insertCategory(CategoryEntity(name = name.trim()))


    suspend fun addProduct(product: ProductEntity): Long {
        return database.withTransaction {
            val productId = productDao.insertProduct(product)
            if (product.stockQuantity != 0) {
                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = productId,
                        quantityChange = product.stockQuantity,
                        reason = StockMovementReason.INITIAL
                    )
                )
            }
            productId
        }
    }


    suspend fun updateProduct(product: ProductEntity) {
        database.withTransaction {
            val oldProduct = productDao.getProduct(product.id)
            productDao.updateProduct(
                product.copy(updatedAt = System.currentTimeMillis())
            )

            val stockDifference =
                product.stockQuantity - (oldProduct?.stockQuantity ?: product.stockQuantity)

            if (stockDifference != 0) {
                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = product.id,
                        quantityChange = stockDifference,
                        reason = StockMovementReason.MANUAL_ADJUSTMENT
                    )
                )
            }
        }
    }
    suspend fun archiveProduct(productId: Long) {
        productDao.archiveProduct(productId, System.currentTimeMillis())
    }

    suspend fun seedDemoDataIfEmpty() {
        if (categoryDao.observeCategories().first().isNotEmpty()) return

        database.withTransaction {
            val drinksId = categoryDao.insertCategory(CategoryEntity(name = "مشروبات"))
            val dairyId = categoryDao.insertCategory(CategoryEntity(name = "ألبان"))
            val cleaningId = categoryDao.insertCategory(CategoryEntity(name = "منظفات"))
            val snacksId = categoryDao.insertCategory(CategoryEntity(name = "سناكس"))

            val demoProducts = listOf(
                ProductEntity(
                    name = "كوكاكولا 1 لتر",
                    barcode = "6221001100019",
                    categoryId = drinksId,
                    purchasePrice = 2_000,
                    salePrice = 2_500,
                    stockQuantity = 48,
                    lowStockThreshold = 10
                ),
                ProductEntity(
                    name = "لبن جهينة 1 لتر",
                    barcode = "6221045002214",
                    categoryId = dairyId,
                    purchasePrice = 2_700,
                    salePrice = 3_200,
                    stockQuantity = 35,
                    lowStockThreshold = 10
                ),
                ProductEntity(
                    name = "منظف فيري 750 مل",
                    barcode = "6223000901187",
                    categoryId = cleaningId,
                    purchasePrice = 4_000,
                    salePrice = 4_800,
                    stockQuantity = 3,
                    lowStockThreshold = 5
                ),
                ProductEntity(
                    name = "شيبسي ملح 90 جم",
                    barcode = "6221155023409",
                    categoryId = snacksId,
                    purchasePrice = 900,
                    salePrice = 1_200,
                    stockQuantity = 62,
                    lowStockThreshold = 15
                )
            )

            demoProducts.forEach { product ->
                val productId = productDao.insertProduct(product)
                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = productId,
                        quantityChange = product.stockQuantity,
                        reason = StockMovementReason.INITIAL
                    )
                )
            }
        }
    }

    suspend fun deleteCategory(categoryId: Long) {
        categoryDao.deleteCategory(categoryId)
    }

}