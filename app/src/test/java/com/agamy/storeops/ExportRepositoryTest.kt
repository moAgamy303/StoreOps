package com.agamy.storeops.data.repository

import com.agamy.storeops.data.local.CategoryDao
import com.agamy.storeops.data.local.CategoryEntity
import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.CustomerWithBalance
import com.agamy.storeops.data.local.InvoiceDao
import com.agamy.storeops.data.local.InvoiceEntity
import com.agamy.storeops.data.local.InvoiceItemEntity
import com.agamy.storeops.data.local.InvoiceStatus
import com.agamy.storeops.data.local.PaymentMethod
import com.agamy.storeops.data.local.ProductDao
import com.agamy.storeops.data.local.ProductEntity
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportRepositoryTest {
    private val productDao = mockk<ProductDao>()
    private val categoryDao = mockk<CategoryDao>()
    private val invoiceDao = mockk<InvoiceDao>()
    private val customerDao = mockk<CustomerDao>()

    private val repository = ExportRepository(
        productDao = productDao,
        categoryDao = categoryDao,
        invoiceDao = invoiceDao,
        customerDao = customerDao
    )

    @Test
    fun buildProductsCsv_escapesNameAndFormatsMoney() = runTest {
        every { productDao.observeProducts("", null) } returns flowOf(
            listOf(
                ProductEntity(
                    id = 1L,
                    name = "سكر, أبيض \"فاخر\"",
                    barcode = "123456",
                    categoryId = 2L,
                    purchasePrice = 2_400L,
                    salePrice = 2_850L,
                    stockQuantity = 10,
                    lowStockThreshold = 5
                )
            )
        )
        every { categoryDao.observeCategories() } returns flowOf(
            listOf(CategoryEntity(id = 2L, name = "بقالة"))
        )

        val csv = repository.buildProductsCsv()

        assertTrue(csv.contains("\"سكر, أبيض \"\"فاخر\"\"\""))
        assertTrue(csv.contains("بقالة"))
        assertTrue(csv.contains("24.00"))
        assertTrue(csv.contains("28.50"))
        assertTrue(csv.contains("240.00"))
        assertTrue(csv.contains("285.00"))
    }

    @Test
    fun buildInvoicesCsv_includesCustomerAndRemainingAmount() = runTest {
        val invoice = InvoiceEntity(
            id = 4L,
            subtotal = 2_800L,
            discount = 0L,
            total = 2_800L,
            paidAmount = 1_000L,
            paymentMethod = PaymentMethod.CREDIT,
            status = InvoiceStatus.COMPLETED,
            customerId = 3L,
            createdAt = 1_735_689_600_000L
        )

        every { invoiceDao.observeInvoices() } returns flowOf(listOf(invoice))
        every { customerDao.observeCustomersWithBalance() } returns flowOf(
            listOf(
                CustomerWithBalance(
                    id = 3L,
                    name = "أحمد",
                    phone = "",
                    notes = "",
                    isArchived = false,
                    createdAt = 0L,
                    balance = 1_800L
                )
            )
        )
        coEvery { invoiceDao.getItems(4L) } returns listOf(
            InvoiceItemEntity(
                id = 9L,
                invoiceId = 4L,
                productId = 1L,
                productName = "سكر أبيض 1 كجم",
                unitSalePrice = 2_800L,
                unitPurchasePrice = 2_400L,
                quantity = 1,
                lineTotal = 2_800L
            )
        )

        val csv = repository.buildInvoicesCsv()

        assertTrue(csv.contains("مكتملة"))
        assertTrue(csv.contains("آجل"))
        assertTrue(csv.contains("أحمد"))
        assertTrue(csv.contains("سكر أبيض 1 كجم"))
        assertTrue(csv.contains("28.00"))
        assertTrue(csv.contains("10.00"))
        assertTrue(csv.contains("18.00"))
    }
}
