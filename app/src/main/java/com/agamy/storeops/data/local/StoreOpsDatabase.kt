package com.agamy.storeops.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter
    fun fromReason(reason: StockMovementReason): String = reason.name

    @TypeConverter
    fun toReason(value: String): StockMovementReason =
        StockMovementReason.valueOf(value)
}

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        StockMovementEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StoreOpsDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun stockMovementDao(): StockMovementDao
}