package com.agamy.storeops.data.repository

import com.agamy.storeops.data.local.CategoryDao
import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.InvoiceDao
import com.agamy.storeops.data.local.InvoiceStatus
import com.agamy.storeops.data.local.PaymentMethod
import com.agamy.storeops.data.local.ProductDao
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportRepository @Inject constructor(
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val invoiceDao: InvoiceDao,
    private val customerDao: CustomerDao
) {

    suspend fun buildProductsCsv(): String {
        val products = productDao.observeProducts("", null).first()
        val categories = categoryDao.observeCategories().first()
        val categoryNames = categories.associate { category ->
            category.id to category.name
        }

        return buildString {
            appendCsvRow(
                listOf(
                    "رقم المنتج",
                    "اسم المنتج",
                    "الباركود",
                    "التصنيف",
                    "سعر الشراء",
                    "سعر البيع",
                    "المخزون الحالي",
                    "حد تنبيه المخزون",
                    "قيمة المخزون بسعر الشراء",
                    "قيمة المخزون بسعر البيع"
                )
            )

            products.forEach { product ->
                appendCsvRow(
                    listOf(
                        product.id.toString(),
                        product.name,
                        product.barcode.orEmpty(),
                        categoryNames[product.categoryId].orEmpty(),
                        formatMoneyForCsv(product.purchasePrice),
                        formatMoneyForCsv(product.salePrice),
                        product.stockQuantity.toString(),
                        product.lowStockThreshold.toString(),
                        formatMoneyForCsv(
                            product.purchasePrice * product.stockQuantity
                        ),
                        formatMoneyForCsv(
                            product.salePrice * product.stockQuantity
                        )
                    )
                )
            }
        }
    }

    suspend fun buildInvoicesCsv(): String {
        val invoices = invoiceDao.observeInvoices().first()
        val customers = customerDao.observeCustomersWithBalance().first()
        val customerNames = customers.associate { customer ->
            customer.id to customer.name
        }

        return buildString {
            appendCsvRow(
                listOf(
                    "رقم الفاتورة",
                    "تاريخ الفاتورة",
                    "حالة الفاتورة",
                    "طريقة الدفع",
                    "العميل",
                    "رقم المنتج",
                    "اسم المنتج وقت البيع",
                    "الكمية",
                    "سعر شراء الوحدة وقت البيع",
                    "سعر بيع الوحدة وقت البيع",
                    "إجمالي البند",
                    "إجمالي الفاتورة قبل الخصم",
                    "خصم الفاتورة",
                    "إجمالي الفاتورة",
                    "المدفوع وقت البيع",
                    "المتبقي من الفاتورة"
                )
            )

            invoices.forEach { invoice ->
                val items = invoiceDao.getItems(invoice.id)
                val customerName = invoice.customerId?.let { customerId ->
                    customerNames[customerId] ?: "عميل رقم $customerId"
                }.orEmpty()

                val remaining = (
                        invoice.total - invoice.paidAmount
                        ).coerceAtLeast(0)

                items.forEach { item ->
                    appendCsvRow(
                        listOf(
                            invoice.id.toString(),
                            formatDateForCsv(invoice.createdAt),
                            invoiceStatusLabel(invoice.status),
                            paymentMethodLabel(invoice.paymentMethod),
                            customerName,
                            item.productId.toString(),
                            item.productName,
                            item.quantity.toString(),
                            formatMoneyForCsv(item.unitPurchasePrice),
                            formatMoneyForCsv(item.unitSalePrice),
                            formatMoneyForCsv(item.lineTotal),
                            formatMoneyForCsv(invoice.subtotal),
                            formatMoneyForCsv(invoice.discount),
                            formatMoneyForCsv(invoice.total),
                            formatMoneyForCsv(invoice.paidAmount),
                            formatMoneyForCsv(remaining)
                        )
                    )
                }
            }
        }
    }

    private fun StringBuilder.appendCsvRow(values: List<String>) {
        append(
            values.joinToString(separator = ",") { value ->
                escapeCsvValue(value)
            }
        )
        append("\r\n")
    }

    private fun escapeCsvValue(value: String): String {
        val needsQuotes = value.contains(",") ||
                value.contains("\"") ||
                value.contains("\n") ||
                value.contains("\r")

        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun formatMoneyForCsv(piasters: Long): String {
        val sign = if (piasters < 0) "-" else ""
        val absolute = kotlin.math.abs(piasters)
        val pounds = absolute / 100
        val remaining = absolute % 100

        return "$sign$pounds.${remaining.toString().padStart(2, '0')}"
    }

    private fun formatDateForCsv(timestamp: Long): String {
        return SimpleDateFormat(
            "yyyy-MM-dd HH:mm",
            Locale.US
        ).format(Date(timestamp))
    }

    private fun invoiceStatusLabel(status: InvoiceStatus): String {
        return when (status) {
            InvoiceStatus.COMPLETED -> "مكتملة"
            InvoiceStatus.CANCELLED -> "ملغاة"
        }
    }

    private fun paymentMethodLabel(paymentMethod: PaymentMethod): String {
        return when (paymentMethod) {
            PaymentMethod.CASH -> "كاش"
            PaymentMethod.CARD -> "كارت"
            PaymentMethod.CREDIT -> "آجل"
        }
    }
}