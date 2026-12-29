package com.agamy.storeops.data.repository

import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.InvoiceDao
import com.agamy.storeops.data.local.InvoiceEntity
import com.agamy.storeops.data.local.ProductDao
import com.agamy.storeops.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardData(
    val todaySales: Long = 0,
    val todayInvoiceCount: Int = 0,
    val todayApproximateProfit: Long = 0,
    val totalCustomerOutstanding: Long = 0,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val recentInvoices: List<InvoiceEntity> = emptyList()
)

@Singleton
class DashboardRepository @Inject constructor(
    private val invoiceDao: InvoiceDao,
    private val productDao: ProductDao,
    private val customerDao: CustomerDao
) {

    fun observeDashboard(): Flow<DashboardData> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startOfToday = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val startOfTomorrow = calendar.timeInMillis

        return combine(
            invoiceDao.observeSalesTotal(startOfToday, startOfTomorrow),
            invoiceDao.observeInvoiceCount(startOfToday, startOfTomorrow),
            invoiceDao.observeApproximateProfit(startOfToday, startOfTomorrow),
            customerDao.observeCustomersWithBalance(),
            productDao.observeLowStockProducts(),
            invoiceDao.observeRecentInvoices(limit = 5)
        ) { values ->
            val todaySales = values[0] as Long
            val todayInvoiceCount = values[1] as Int
            val todayApproximateProfit = values[2] as Long

            @Suppress("UNCHECKED_CAST")
            val customers =
                values[3] as List<com.agamy.storeops.data.local.CustomerWithBalance>

            @Suppress("UNCHECKED_CAST")
            val lowStockProducts = values[4] as List<ProductEntity>

            @Suppress("UNCHECKED_CAST")
            val recentInvoices = values[5] as List<InvoiceEntity>

            DashboardData(
                todaySales = todaySales,
                todayInvoiceCount = todayInvoiceCount,
                todayApproximateProfit = todayApproximateProfit,
                totalCustomerOutstanding = customers.sumOf { customer ->
                    customer.balance.coerceAtLeast(0)
                },
                lowStockProducts = lowStockProducts,
                recentInvoices = recentInvoices
            )
        }
    }
}
