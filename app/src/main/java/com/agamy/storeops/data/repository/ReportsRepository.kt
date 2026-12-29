package com.agamy.storeops.data.repository

import com.agamy.storeops.data.local.BestSeller
import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.CustomerWithBalance
import com.agamy.storeops.data.local.InvoiceDao
import com.agamy.storeops.data.local.ProductDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

enum class ReportsPeriod {
    TODAY,
    LAST_7_DAYS,
    THIS_MONTH,
    ALL_TIME
}

data class ReportsData(
    val period: ReportsPeriod = ReportsPeriod.TODAY,
    val salesTotal: Long = 0,
    val invoiceCount: Int = 0,
    val approximateProfit: Long = 0,
    val bestSellers: List<BestSeller> = emptyList(),
    val inventoryCostValue: Long = 0,
    val inventorySaleValue: Long = 0,
    val lowStockCount: Int = 0,
    val totalCustomerOutstanding: Long = 0
) {
    val averageInvoiceValue: Long
        get() = if (invoiceCount == 0) {
            0
        } else {
            salesTotal / invoiceCount
        }
}

@Singleton
class ReportsRepository @Inject constructor(
    private val invoiceDao: InvoiceDao,
    private val productDao: ProductDao,
    private val customerDao: CustomerDao
) {

    fun observeReports(period: ReportsPeriod): Flow<ReportsData> {
        val (startTime, endTime) = periodRange(period)

        return combine(
            invoiceDao.observeSalesTotal(startTime, endTime),
            invoiceDao.observeInvoiceCount(startTime, endTime),
            invoiceDao.observeApproximateProfit(startTime, endTime),
            invoiceDao.observeBestSellers(startTime, endTime),
            productDao.observeProducts("", null),
            customerDao.observeCustomersWithBalance()
        ) { values ->
            val salesTotal = values[0] as Long
            val invoiceCount = values[1] as Int
            val approximateProfit = values[2] as Long

            @Suppress("UNCHECKED_CAST")
            val bestSellers = values[3] as List<BestSeller>

            @Suppress("UNCHECKED_CAST")
            val products =
                values[4] as List<com.agamy.storeops.data.local.ProductEntity>

            @Suppress("UNCHECKED_CAST")
            val customers = values[5] as List<CustomerWithBalance>

            ReportsData(
                period = period,
                salesTotal = salesTotal,
                invoiceCount = invoiceCount,
                approximateProfit = approximateProfit,
                bestSellers = bestSellers,
                inventoryCostValue = products.sumOf { product ->
                    product.purchasePrice * product.stockQuantity
                },
                inventorySaleValue = products.sumOf { product ->
                    product.salePrice * product.stockQuantity
                },
                lowStockCount = products.count { product ->
                    product.stockQuantity <= product.lowStockThreshold
                },
                totalCustomerOutstanding = customers.sumOf { customer ->
                    customer.balance.coerceAtLeast(0)
                }
            )
        }
    }

    private fun periodRange(period: ReportsPeriod): Pair<Long, Long> {
        if (period == ReportsPeriod.ALL_TIME) {
            return 0L to Long.MAX_VALUE
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startOfTomorrow = (calendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        val startTime = when (period) {
            ReportsPeriod.TODAY -> calendar.timeInMillis

            ReportsPeriod.LAST_7_DAYS -> {
                (calendar.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -6)
                }.timeInMillis
            }

            ReportsPeriod.THIS_MONTH -> {
                (calendar.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                }.timeInMillis
            }

            ReportsPeriod.ALL_TIME -> 0L
        }

        return startTime to startOfTomorrow
    }
}