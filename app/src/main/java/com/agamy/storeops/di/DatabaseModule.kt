package com.agamy.storeops.di

import android.content.Context
import androidx.room.Room
import com.agamy.storeops.data.local.CategoryDao
import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.InvoiceDao
import com.agamy.storeops.data.local.MIGRATION_1_2
import com.agamy.storeops.data.local.MIGRATION_2_3
import com.agamy.storeops.data.local.MIGRATION_3_4
import com.agamy.storeops.data.local.ProductDao
import com.agamy.storeops.data.local.PurchaseDao
import com.agamy.storeops.data.local.StockMovementDao
import com.agamy.storeops.data.local.StoreOpsDatabase
import com.agamy.storeops.data.local.SupplierDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): StoreOpsDatabase {
        return Room.databaseBuilder(
            context,
            StoreOpsDatabase::class.java,
            "storeops.db"
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
    }

    @Provides
    fun provideCategoryDao(database: StoreOpsDatabase): CategoryDao =
        database.categoryDao()

    @Provides
    fun provideProductDao(database: StoreOpsDatabase): ProductDao =
        database.productDao()

    @Provides
    fun provideStockMovementDao(database: StoreOpsDatabase): StockMovementDao =
        database.stockMovementDao()

    @Provides
    fun provideInvoiceDao(database: StoreOpsDatabase): InvoiceDao =
        database.invoiceDao()


    @Provides
    fun provideSupplierDao(
        database: StoreOpsDatabase
    ): SupplierDao = database.supplierDao()

    @Provides
    fun providePurchaseDao(
        database: StoreOpsDatabase
    ): PurchaseDao = database.purchaseDao()

    @Provides
    fun provideCustomerDao(
        database: StoreOpsDatabase
    ): CustomerDao = database.customerDao()

}