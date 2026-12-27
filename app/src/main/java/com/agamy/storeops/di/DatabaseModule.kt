package com.agamy.storeops.di

import android.content.Context
import androidx.room.Room
import com.agamy.storeops.data.local.CategoryDao
import com.agamy.storeops.data.local.InvoiceDao
import com.agamy.storeops.data.local.MIGRATION_1_2
import com.agamy.storeops.data.local.ProductDao
import com.agamy.storeops.data.local.StockMovementDao
import com.agamy.storeops.data.local.StoreOpsDatabase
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
        ).addMigrations(MIGRATION_1_2).build()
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

}