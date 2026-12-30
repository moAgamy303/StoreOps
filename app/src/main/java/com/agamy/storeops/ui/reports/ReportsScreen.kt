package com.agamy.storeops.ui.reports

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agamy.storeops.data.local.BestSeller
import com.agamy.storeops.data.repository.ReportsPeriod
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var pendingExport by remember { mutableStateOf<ExportType?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val exportType = pendingExport
        pendingExport = null

        if (uri == null || exportType == null) {
            return@rememberLauncherForActivityResult
        }

        scope.launch {
            exportMessage = try {
                val csv = when (exportType) {
                    ExportType.PRODUCTS -> viewModel.buildProductsCsv()
                    ExportType.INVOICES -> viewModel.buildInvoicesCsv()
                }
                writeCsv(context, uri, csv)
                "تم حفظ ملف CSV بنجاح"
            } catch (exception: Exception) {
                "حصلت مشكلة أثناء حفظ الملف: ${exception.message ?: "خطأ غير معروف"}"
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ReportsHeader()
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = ReportsPeriod.entries,
                    key = { period -> "period-${period.name}" }
                ) { period ->
                    FilterChip(
                        selected = state.period == period,
                        onClick = { viewModel.selectPeriod(period) },
                        label = { Text(periodLabel(period)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مبيعات ${periodLabel(state.period)}",
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                                fontSize = 15.sp
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = formatMoney(state.salesTotal),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "${state.invoiceCount} فاتورة مكتملة",
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                                fontSize = 14.sp
                            )
                        }

                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Assessment,
                                    contentDescription = null,
                                    modifier = Modifier.size(34.dp),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportSummaryCard(
                        title = "الربح التقريبي",
                        value = formatMoney(state.approximateProfit),
                        icon = Icons.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )

                    ReportSummaryCard(
                        title = "متوسط الفاتورة",
                        value = formatMoney(state.averageInvoiceValue),
                        icon = Icons.Filled.ReceiptLong,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportSummaryCard(
                        title = "آجل العملاء",
                        value = formatMoney(state.totalCustomerOutstanding),
                        icon = Icons.Filled.People,
                        modifier = Modifier.weight(1f)
                    )

                    ReportSummaryCard(
                        title = "مخزون منخفض",
                        value = "${state.lowStockCount} منتج",
                        icon = Icons.Filled.WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionTitle(
                title = "المنتجات الأكثر مبيعًا",
                subtitle = "حسب الكمية المباعة في ${periodLabel(state.period)}"
            )
        }

        if (state.bestSellers.isEmpty()) {
            item {
                EmptyCard(text = "لا توجد مبيعات مكتملة في هذه الفترة")
            }
        } else {
            items(
                items = state.bestSellers,
                key = { seller -> "best-seller-${seller.productId}" }
            ) { seller ->
                BestSellerCard(seller = seller)
            }
        }

        item {
            SectionTitle(
                title = "قيمة المخزون الحالي",
                subtitle = "محسوبة بالأسعار الحالية للمنتجات غير المؤرشفة"
            )
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InventoryValueCard(
                    title = "بسعر الشراء",
                    value = formatMoney(state.inventoryCostValue),
                    subtitle = "تكلفة المنتجات الموجودة حاليًا"
                )

                InventoryValueCard(
                    title = "بسعر البيع",
                    value = formatMoney(state.inventorySaleValue),
                    subtitle = "القيمة المتوقعة لو اتباع المخزون الحالي كله"
                )

                InventoryValueCard(
                    title = "الربح المحتمل في المخزون",
                    value = formatMoney(
                        state.inventorySaleValue - state.inventoryCostValue
                    ),
                    subtitle = "قبل الخصومات والمصروفات"
                )
            }
        }

        item {
            SectionTitle(
                title = "تصدير CSV",
                subtitle = "احفظ المنتجات أو الفواتير في ملف يفتح في Excel"
            )
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        pendingExport = ExportType.PRODUCTS
                        createDocumentLauncher.launch("storeops-products.csv")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير المنتجات CSV")
                }

                OutlinedButton(
                    onClick = {
                        pendingExport = ExportType.INVOICES
                        createDocumentLauncher.launch("storeops-invoices.csv")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير الفواتير CSV")
                }
            }
        }
    }

    exportMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { exportMessage = null },
            title = { Text("تصدير CSV") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { exportMessage = null }) {
                    Text("تمام")
                }
            }
        )
    }
}

private enum class ExportType {
    PRODUCTS,
    INVOICES
}

private fun writeCsv(
    context: Context,
    uri: Uri,
    csv: String
) {
    val outputStream = context.contentResolver.openOutputStream(uri, "wt")
        ?: error("مش قادر أفتح الملف للحفظ")

    outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
        writer.write("\uFEFF")
        writer.write(csv)
    }
}

@Composable
private fun ReportsHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(
                    bottomStart = 30.dp,
                    bottomEnd = 30.dp
                )
            )
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = 26.dp,
                bottom = 24.dp
            )
    ) {
        Text(
            text = "التقارير",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "المبيعات والربح والمخزون حسب الفترة",
            color = Color.White.copy(alpha = 0.82f),
            fontSize = 15.sp
        )
    }
}

@Composable
private fun ReportSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )

            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    subtitle: String
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = title,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun EmptyCard(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(18.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BestSellerCard(seller: BestSeller) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = seller.productName,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "اتباع ${seller.quantitySold} • مبيعات ${formatMoney(seller.salesTotal)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "ربح تقريبي",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )

                Text(
                    text = formatMoney(seller.approximateProfit),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun InventoryValueCard(
    title: String,
    value: String,
    subtitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AttachMoney,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }

            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun periodLabel(period: ReportsPeriod): String {
    return when (period) {
        ReportsPeriod.TODAY -> "اليوم"
        ReportsPeriod.LAST_7_DAYS -> "آخر 7 أيام"
        ReportsPeriod.THIS_MONTH -> "الشهر الحالي"
        ReportsPeriod.ALL_TIME -> "كل الوقت"
    }
}

private fun formatMoney(piasters: Long): String {
    val sign = if (piasters < 0) "-" else ""
    val absolute = kotlin.math.abs(piasters)
    val pounds = absolute / 100
    val remaining = absolute % 100

    return if (remaining == 0L) {
        "$sign$pounds ج.م"
    } else {
        "$sign$pounds.${remaining.toString().padStart(2, '0')} ج.م"
    }
}