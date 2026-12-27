package com.agamy.storeops.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter
    fun fromReason(reason: StockMovementReason): String = reason.name

    @TypeConverter
    fun toReason(value: String): StockMovementReason =
        StockMovementReason.valueOf(value)

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        PaymentMethod.valueOf(value)

    @TypeConverter
    fun fromInvoiceStatus(value: InvoiceStatus): String = value.name

    @TypeConverter
    fun toInvoiceStatus(value: String): InvoiceStatus =
        InvoiceStatus.valueOf(value)
}

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        StockMovementEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StoreOpsDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun invoiceDao(): InvoiceDao



}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS invoices (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                subtotal INTEGER NOT NULL,
                discount INTEGER NOT NULL,
                total INTEGER NOT NULL,
                paidAmount INTEGER NOT NULL,
                paymentMethod TEXT NOT NULL,
                status TEXT NOT NULL,
                customerId INTEGER,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_invoices_createdAt ON invoices(createdAt)"
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS invoice_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                invoiceId INTEGER NOT NULL,
                productId INTEGER NOT NULL,
                productName TEXT NOT NULL,
                unitSalePrice INTEGER NOT NULL,
                unitPurchasePrice INTEGER NOT NULL,
                quantity INTEGER NOT NULL,
                lineTotal INTEGER NOT NULL,
                FOREIGN KEY(invoiceId) REFERENCES invoices(id)
                    ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(productId) REFERENCES products(id)
                    ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_invoice_items_invoiceId ON invoice_items(invoiceId)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_invoice_items_productId ON invoice_items(productId)"
        )
    }
}
