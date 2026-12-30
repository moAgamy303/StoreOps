package com.agamy.storeops.ui.pos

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.agamy.storeops.data.local.PaymentMethod
import com.agamy.storeops.data.local.ProductEntity
import com.agamy.storeops.data.repository.CartItem
import com.agamy.storeops.ui.scanner.BarcodeScannerScreen


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    onOpenInvoices: () -> Unit,
    viewModel: PosViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showCart by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PosHeader(
            query = state.query,
            onQueryChange = viewModel::onQueryChange,
            onOpenInvoices = onOpenInvoices,
            onScanClick = { showScanner = true }
        )

        if (state.products.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("لا توجد منتجات مطابقة")
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.products, key = { it.id }) { product ->
                    val cartQuantity = state.cartItems
                        .firstOrNull { it.product.id == product.id }
                        ?.quantity ?: 0

                    PosProductCard(
                        product = product,
                        cartQuantity = cartQuantity,
                        onAdd = { viewModel.addToCart(product) }
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "السلة: ${state.cartItems.sumOf { it.quantity }} منتج",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatMoney(state.total),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { showCart = true },
                    enabled = state.cartItems.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("مراجعة ودفع")
                }
            }
        }
    }

    if (showCart) {
        ModalBottomSheet(
            onDismissRequest = { showCart = false }
        ) {
            CartContent(
                state = state,
                onIncrease = viewModel::increaseQuantity,
                onDecrease = viewModel::decreaseQuantity,
                onRemove = viewModel::removeFromCart,
                onDiscountChange = viewModel::onDiscountChange,
                onPaidChange = viewModel::onPaidChange,
                onPaymentMethodChange = viewModel::onPaymentMethodChange,
                onSelectCustomer = viewModel::selectCustomer,
                onAddCustomer = viewModel::addCustomer,

                onCheckout = {
                    viewModel.checkout()
                    showCart = false
                }
            )
        }
    }

    if (showScanner) {
        BarcodeScannerScreen(
            onBarcodeScanned = { barcode ->
                showScanner = false
                viewModel.addProductByBarcode(barcode)
            },
            onClose = { showScanner = false }
        )
    }

    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            title = { Text("البيع") },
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
private fun PosHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenInvoices: () -> Unit,
    onScanClick: () -> Unit
) {


    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
            )
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp)
    ) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "نقطة البيع",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "اختر المنتجات وأنشئ فاتورة جديدة",
                    color = Color.White.copy(alpha = 0.82f)
                )
            }

            IconButton(onClick = onScanClick) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = "مسح الباركود",
                    tint = Color.White
                )
            }

            TextButton(onClick = onOpenInvoices) {
                Text("الفواتير", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }


        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("ابحث بالاسم أو الباركود") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Color(0xFF17211F),
                unfocusedTextColor = Color(0xFF17211F)
            )
        )
    }
}

@Composable
private fun PosProductCard(
    product: ProductEntity,
    cartQuantity: Int,
    onAdd: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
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
                Text(product.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    text = "المخزون: ${product.stockQuantity}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Text(
                    text = formatMoney(product.salePrice),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            if (cartQuantity > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = cartQuantity.toString(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            Button(
                onClick = onAdd,
                enabled = product.stockQuantity > 0,
                shape = CircleShape
            ) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة ${product.name}")
            }
        }
    }
}

@Composable
private fun CartContent(
    state: PosUiState,
    onIncrease: (Long) -> Unit,
    onDecrease: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onDiscountChange: (String) -> Unit,
    onPaidChange: (String) -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    onSelectCustomer: (Long?) -> Unit,
    onAddCustomer: (
        name: String,
        phone: String,
        notes: String,
        onResult: (Boolean) -> Unit
    ) -> Unit,
    onCheckout: () -> Unit
) {


    var showAddCustomer by remember { mutableStateOf(false) }

    val needsCustomer =
        state.remaining > 0 || state.paymentMethod == PaymentMethod.CREDIT

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "فاتورة جديدة",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        state.cartItems.forEach { item ->
            CartItemRow(
                item = item,
                onIncrease = { onIncrease(item.product.id) },
                onDecrease = { onDecrease(item.product.id) },
                onRemove = { onRemove(item.product.id) }
            )
        }

        Text(
            text = "العميل",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.selectedCustomerId == null,
                    onClick = { onSelectCustomer(null) },
                    label = { Text("بدون عميل") }
                )
            }

            items(state.customers, key = { it.id }) { customer ->
                FilterChip(
                    selected = state.selectedCustomerId == customer.id,
                    onClick = { onSelectCustomer(customer.id) },
                    label = {
                        Text(
                            if (customer.balance > 0) {
                                "${customer.name} • عليه ${formatMoney(customer.balance)}"
                            } else {
                                customer.name
                            }
                        )
                    }
                )
            }

            item {
                FilterChip(
                    selected = false,
                    onClick = { showAddCustomer = true },
                    label = { Text("+ عميل جديد") }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = state.discountText,
                onValueChange = onDiscountChange,
                label = { Text("الخصم") },
                suffix = { Text("ج.م") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = state.paidText,
                onValueChange = onPaidChange,
                label = { Text("المدفوع") },
                suffix = { Text("ج.م") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaymentChip("كاش", PaymentMethod.CASH, state.paymentMethod, onPaymentMethodChange)
            PaymentChip("كارت", PaymentMethod.CARD, state.paymentMethod, onPaymentMethodChange)
            PaymentChip("آجل", PaymentMethod.CREDIT, state.paymentMethod, onPaymentMethodChange)
        }

        MoneyRow("الإجمالي قبل الخصم", state.subtotal)
        MoneyRow("الخصم", state.discount)
        MoneyRow("الإجمالي المستحق", state.total, bold = true)
        MoneyRow("الباقي للعميل", state.change)
        MoneyRow("المتبقي على العميل", state.remaining)

        if (needsCustomer && state.selectedCustomerId == null) {
            Text(
                text = "اختر العميل لأن الفاتورة فيها مبلغ آجل",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }
        Button(
            onClick = onCheckout,
            enabled = state.cartItems.isNotEmpty() &&
                    !state.isCheckingOut &&
                    !(needsCustomer && state.selectedCustomerId == null),

            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            if (state.isCheckingOut) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(10.dp))
            }
            Text("حفظ الفاتورة", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showAddCustomer) {
        AddCustomerDialog(
            onDismiss = { showAddCustomer = false },
            onSave = onAddCustomer
        )
    }
}
@Composable
private fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        notes: String,
        onResult: (Boolean) -> Unit
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة عميل") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("اسم العميل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف (اختياري)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMessage = "اسم العميل مطلوب"
                    } else {
                        onSave(name, phone, notes) { success ->
                            if (success) {
                                onDismiss()
                            } else {
                                errorMessage = "تعذر إضافة العميل"
                            }
                        }
                    }
                }
            ) {
                Text("حفظ العميل")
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
private fun CartItemRow(
    item: CartItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.product.name, fontWeight = FontWeight.Bold)
                Text(
                    text = "${formatMoney(item.product.salePrice)} × ${item.quantity}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatMoney(item.lineTotal),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(onClick = onDecrease) {
                Icon(Icons.Filled.Remove, contentDescription = "تقليل الكمية")
            }
            Text(item.quantity.toString(), fontWeight = FontWeight.Bold)
            IconButton(onClick = onIncrease) {
                Icon(Icons.Filled.Add, contentDescription = "زيادة الكمية")
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "حذف من السلة",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun PaymentChip(
    label: String,
    method: PaymentMethod,
    selectedMethod: PaymentMethod,
    onSelected: (PaymentMethod) -> Unit
) {
    FilterChip(
        selected = selectedMethod == method,
        onClick = { onSelected(method) },
        label = { Text(label) }
    )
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

private fun formatMoney(piasters: Long): String {
    val pounds = piasters / 100
    val remaining = piasters % 100
    return if (remaining == 0L) {
        "$pounds ج.م"
    } else {
        "$pounds.${remaining.toString().padStart(2, '0')} ج.م"
    }
}
