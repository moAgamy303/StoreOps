package com.agamy.storeops.ui.purchases
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agamy.storeops.data.local.PurchaseStatus
import com.agamy.storeops.data.repository.PurchaseCartItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchasesScreen(
    onBack: () -> Unit,
    viewModel: PurchasesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSupplier by remember { mutableStateOf(false) }
    var showCart by remember { mutableStateOf(false) }
    var showCancelConfirmation by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PurchasesHeader(onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("المورد", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.suppliers.forEach { supplier ->
                        FilterChip(
                            selected = state.selectedSupplierId == supplier.id,
                            onClick = { viewModel.selectSupplier(supplier.id) },
                            label = { Text(supplier.name) }
                        )
                    }

                    FilterChip(
                        selected = false,
                        onClick = { showAddSupplier = true },
                        label = { Text("+ مورد جديد") }
                    )
                }

                if (state.suppliers.isEmpty()) {
                    Text(
                        text = "أضف موردًا أولًا قبل تسجيل عملية شراء",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("ابحث عن منتج لشرائه") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp)
                )
            }

            items(state.products, key = { it.id }) { product ->
                val cartQuantity = state.cartItems
                    .firstOrNull { it.product.id == product.id }
                    ?.quantity ?: 0

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, fontWeight = FontWeight.Bold)
                            Text(
                                text = "المخزون الحالي: ${product.stockQuantity}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "آخر سعر شراء: ${formatMoney(product.purchasePrice)}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (cartQuantity > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = cartQuantity.toString(),
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 5.dp
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }

                        Button(
                            onClick = { viewModel.addToCart(product) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text("إضافة")
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "عمليات الشراء السابقة",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            if (state.purchases.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد عمليات شراء بعد",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(state.purchases, key = { it.id }) { purchase ->
                val supplierName = state.suppliers
                    .firstOrNull { it.id == purchase.supplierId }
                    ?.name ?: "مورد محذوف أو مؤرشف"

                val cancelled = purchase.status == PurchaseStatus.CANCELLED

                Card(
                    onClick = { viewModel.openPurchase(purchase.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (cancelled) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "شراء رقم ${purchase.id} — $supplierName",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatDate(purchase.createdAt),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "المتبقي للمورد: ${
                                    formatMoney(
                                        (purchase.total - purchase.paidAmount)
                                            .coerceAtLeast(0)
                                    )
                                }",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatMoney(purchase.total),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (cancelled) "ملغاة" else "مكتملة",
                                color = if (cancelled) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Surface(shadowElevation = 8.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${state.cartItems.sumOf { it.quantity }} قطعة",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatMoney(state.total),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = { showCart = true },
                    enabled = state.cartItems.isNotEmpty(),
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("مراجعة الشراء", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddSupplier) {
        AddSupplierDialog(
            onDismiss = { showAddSupplier = false },
            onSave = { name, phone, notes ->
                viewModel.addSupplier(name, phone, notes) { success ->
                    if (success) showAddSupplier = false
                }
            }
        )
    }

    if (showCart) {
        ModalBottomSheet(onDismissRequest = { showCart = false }) {
            PurchaseCartContent(
                state = state,
                onIncrease = viewModel::increaseQuantity,
                onDecrease = viewModel::decreaseQuantity,
                onRemove = viewModel::removeFromCart,
                onPriceChange = viewModel::updateUnitPrice,
                onDiscountChange = viewModel::onDiscountChange,
                onPaidChange = viewModel::onPaidChange,
                onSave = {
                    viewModel.savePurchase()
                    showCart = false
                }
            )
        }
    }

    state.selectedDetails?.let { details ->
        ModalBottomSheet(onDismissRequest = viewModel::closePurchase) {
            PurchaseDetailsContent(
                details = details,
                supplierName = state.suppliers
                    .firstOrNull { it.id == details.purchase.supplierId }
                    ?.name ?: "مورد",
                onCancelClick = { showCancelConfirmation = true }
            )
        }
    }

    if (showCancelConfirmation) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmation = false },
            title = { Text("إلغاء عملية الشراء؟") },
            text = {
                Text("سيتم خصم كميات الشراء من المخزون. لو جزء منها اتباع، الإلغاء هيترفض.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirmation = false
                        viewModel.cancelSelectedPurchase()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("إلغاء الشراء")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmation = false }) {
                    Text("رجوع")
                }
            }
        )
    }

    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            title = { Text("المشتريات") },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = viewModel::clearMessage) {
                    Text("تم")
                }
            }
        )
    }
}

@Composable
private fun PurchasesHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
            )
            .padding(start = 12.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.16f)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = Color.White
                )
            }
        }

        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                text = "المشتريات والموردين",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "سجل البضاعة الواردة والمبالغ المستحقة",
                color = Color.White.copy(alpha = 0.82f)
            )
        }
    }
}

@Composable
private fun AddSupplierDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مورد جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المورد") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف اختياري") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    )
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات اختيارية") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, notes) },
                enabled = name.isNotBlank()
            ) {
                Text("حفظ المورد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun PurchaseCartContent(
    state: PurchasesUiState,
    onIncrease: (Long) -> Unit,
    onDecrease: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onPriceChange: (Long, String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onPaidChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "مراجعة عملية الشراء",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        state.cartItems.forEach { item ->
            PurchaseCartRow(
                item = item,
                onIncrease = { onIncrease(item.product.id) },
                onDecrease = { onDecrease(item.product.id) },
                onRemove = { onRemove(item.product.id) },
                onPriceChange = { onPriceChange(item.product.id, it) }
            )
        }

        OutlinedTextField(
            value = state.discountText,
            onValueChange = onDiscountChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("الخصم بالجنيه") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true
        )

        OutlinedTextField(
            value = state.paidText,
            onValueChange = onPaidChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("المدفوع للمورد بالجنيه") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true
        )

        MoneyRow("الإجمالي قبل الخصم", state.subtotal)
        MoneyRow("الخصم", state.discount)
        MoneyRow("الإجمالي المستحق", state.total, bold = true)
        MoneyRow("المدفوع", state.paidAmount)
        MoneyRow("المتبقي للمورد", state.remaining, bold = true)

        Button(
            onClick = onSave,
            enabled = !state.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("تسجيل الشراء وزيادة المخزون", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PurchaseCartRow(
    item: PurchaseCartItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit,
    onPriceChange: (String) -> Unit
) {
    var priceText by remember(item.product.id, item.unitPurchasePrice) {
        mutableStateOf(formatPriceForInput(item.unitPurchasePrice))
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.product.name,
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrease) {
                    Icon(Icons.Filled.Remove, contentDescription = "تقليل")
                }
                Text(
                    text = item.quantity.toString(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                IconButton(onClick = onIncrease) {
                    Icon(Icons.Filled.Add, contentDescription = "زيادة")
                }

                Spacer(Modifier.width(12.dp))

                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        onPriceChange(it)
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("سعر شراء القطعة") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true
                )
            }

            Text(
                text = "إجمالي البند: ${formatMoney(item.lineTotal)}",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PurchaseDetailsContent(
    details: PurchaseDetails,
    supplierName: String,
    onCancelClick: () -> Unit
) {
    val purchase = details.purchase
    val cancelled = purchase.status == PurchaseStatus.CANCELLED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.LocalShipping,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "عملية شراء رقم ${purchase.id}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$supplierName — ${formatDate(purchase.createdAt)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (cancelled) "ملغاة" else "مكتملة",
                color = if (cancelled) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                fontWeight = FontWeight.Bold
            )
        }

        details.items.forEach { item ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.productName, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${formatMoney(item.unitPurchasePrice)} × ${item.quantity}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = formatMoney(item.lineTotal),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        MoneyRow("الإجمالي قبل الخصم", purchase.subtotal)
        MoneyRow("الخصم", purchase.discount)
        MoneyRow("الإجمالي المستحق", purchase.total, bold = true)
        MoneyRow("المدفوع", purchase.paidAmount)
        MoneyRow(
            "المتبقي للمورد",
            (purchase.total - purchase.paidAmount).coerceAtLeast(0),
            bold = true
        )

        if (!cancelled) {
            Button(
                onClick = onCancelClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("إلغاء عملية الشراء", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MoneyRow(
    label: String,
    amount: Long,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = formatMoney(amount),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("dd/MM/yyyy - hh:mm a", Locale("ar", "EG"))
        .format(Date(timestamp))
}

private fun formatMoney(piasters: Long): String {
    val pounds = piasters / 100
    val remaining = piasters % 100
    return if (remaining == 0L) {
        "$pounds ج.م"
    } else {
        "$pounds.${remaining.toString().padStart(2, '0')} ج.م"
    }
}

private fun formatPriceForInput(piasters: Long): String {
    val pounds = piasters / 100
    val remaining = piasters % 100
    return if (remaining == 0L) {
        pounds.toString()
    } else {
        "$pounds.${remaining.toString().padStart(2, '0')}"
    }
}