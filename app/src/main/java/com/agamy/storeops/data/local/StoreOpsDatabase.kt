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

    @TypeConverter
    fun fromPurchaseStatus(status: PurchaseStatus): String = status.name

    @TypeConverter
    fun toPurchaseStatus(value: String): PurchaseStatus =
        PurchaseStatus.valueOf(value)
}

@Database(
    entities = [
        CategoryEntity::class,
        ProductEntity::class,
        StockMovementEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        SupplierEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        CustomerEntity::class,
        CustomerPaymentEntity::class

    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StoreOpsDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun invoiceDao(): InvoiceDao

    abstract fun supplierDao(): SupplierDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun customerDao(): CustomerDao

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
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS suppliers (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                phone TEXT NOT NULL,
                notes TEXT NOT NULL,
                isArchived INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS purchases (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                supplierId INTEGER NOT NULL,
                subtotal INTEGER NOT NULL,
                discount INTEGER NOT NULL,
                total INTEGER NOT NULL,
                paidAmount INTEGER NOT NULL,
                status TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                FOREIGN KEY(supplierId)
                    REFERENCES suppliers(id)
                    ON UPDATE NO ACTION
                    ON DELETE RESTRICT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_purchases_supplierId
            ON purchases(supplierId)
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_purchases_createdAt
            ON purchases(createdAt)
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS purchase_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                purchaseId INTEGER NOT NULL,
                productId INTEGER NOT NULL,
                productName TEXT NOT NULL,
                unitPurchasePrice INTEGER NOT NULL,
                quantity INTEGER NOT NULL,
                lineTotal INTEGER NOT NULL,
                FOREIGN KEY(purchaseId)
                    REFERENCES purchases(id)
                    ON UPDATE NO ACTION
                    ON DELETE CASCADE,
                FOREIGN KEY(productId)
                    REFERENCES products(id)
                    ON UPDATE NO ACTION
                    ON DELETE RESTRICT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_purchase_items_purchaseId
            ON purchase_items(purchaseId)
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_purchase_items_productId
            ON purchase_items(productId)
            """.trimIndent()
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS customers (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                phone TEXT NOT NULL,
                notes TEXT NOT NULL,
                isArchived INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS customer_payments (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                customerId INTEGER NOT NULL,
                amount INTEGER NOT NULL,
                note TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                FOREIGN KEY(customerId)
                    REFERENCES customers(id)
                    ON UPDATE NO ACTION
                    ON DELETE RESTRICT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_customer_payments_customerId
            ON customer_payments(customerId)
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_customer_payments_createdAt
            ON customer_payments(createdAt)
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS invoices_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                subtotal INTEGER NOT NULL,
                discount INTEGER NOT NULL,
                total INTEGER NOT NULL,
                paidAmount INTEGER NOT NULL,
                paymentMethod TEXT NOT NULL,
                status TEXT NOT NULL,
                customerId INTEGER,
                createdAt INTEGER NOT NULL,
                FOREIGN KEY(customerId)
                    REFERENCES customers(id)
                    ON UPDATE NO ACTION
                    ON DELETE SET NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            INSERT INTO invoices_new (
                id,
                subtotal,
                discount,
                total,
                paidAmount,
                paymentMethod,
                status,
                customerId,
                createdAt
            )
            SELECT
                id,
                subtotal,
                discount,
                total,
                paidAmount,
                paymentMethod,
                status,
                customerId,
                createdAt
            FROM invoices
            """.trimIndent()
        )

        db.execSQL("DROP TABLE invoices")
        db.execSQL("ALTER TABLE invoices_new RENAME TO invoices")

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_invoices_createdAt
            ON invoices(createdAt)
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS index_invoices_customerId
            ON invoices(customerId)
            """.trimIndent()
        )
    }
}