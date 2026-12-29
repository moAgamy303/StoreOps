package com.agamy.storeops.ui.customers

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.agamy.storeops.data.local.CustomerPaymentEntity
import com.agamy.storeops.data.local.CustomerWithBalance
import com.agamy.storeops.data.local.InvoiceEntity
import com.agamy.storeops.data.local.InvoiceStatus
import com.agamy.storeops.data.local.PaymentMethod
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    onBack: () -> Unit,
    viewModel: CustomersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddCustomer by remember { mutableStateOf(false) }
    var showAddPayment by remember { mutableStateOf(false) }
    var showArchiveConfirmation by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(
                        bottomStart = 28.dp,
                        bottomEnd = 28.dp
                    )
                )
                .padding(start = 12.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "العملاء والآجل",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تابع أرصدة العملاء ودفعات السداد",
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }

                Button(
                    onClick = { showAddCustomer = true },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("عميل جديد")
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "إجمالي الآجل المستحق",
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = formatMoney(state.totalOutstanding),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "عدد العملاء: ${state.customers.size}",
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        if (state.customers.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("لا يوجد عملاء مسجلون بعد")
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.customers, key = { it.id }) { customer ->
                    CustomerCard(
                        customer = customer,
                        onClick = { viewModel.selectCustomer(customer.id) }
                    )
                }
            }
        }
    }

    state.selectedCustomer?.let { customer ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectCustomer(null) }
        ) {
            CustomerDetailsContent(
                customer = customer,
                invoices = state.invoices,
                payments = state.payments,
                onAddPayment = { showAddPayment = true },
                onArchive = { showArchiveConfirmation = true }
            )
        }
    }

    if (showAddCustomer) {
        AddCustomerDialog(
            onDismiss = { showAddCustomer = false },
            onSave = viewModel::addCustomer
        )
    }

    if (showAddPayment) {
        AddPaymentDialog(
            onDismiss = { showAddPayment = false },
            onSave = viewModel::addPayment
        )
    }

    if (showArchiveConfirmation) {
        state.selectedCustomer?.let { customer ->
            AlertDialog(
                onDismissRequest = { showArchiveConfirmation = false },
                title = { Text("أرشفة العميل") },
                text = {
                    Text(
                        "هل تريد أرشفة ${customer.name}؟ " +
                                "لن يظهر في قائمة العملاء أو نقطة البيع."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showArchiveConfirmation = false
                            viewModel.archiveCustomer(customer.id)
                        }
                    ) {
                        Text("أرشفة")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showArchiveConfirmation = false }
                    ) {
                        Text("إلغاء")
                    }
                }
            )
        }
    }

    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            title = { Text("العملاء") },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = viewModel::clearMessage) {
                    Text("تم")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerCard(
    customer: CustomerWithBalance,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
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
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                if (customer.phone.isNotBlank()) {
                    Text(
                        text = customer.phone,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = balanceLabel(customer.balance),
                    color = if (customer.balance > 0) {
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

@Composable
private fun CustomerDetailsContent(
    customer: CustomerWithBalance,
    invoices: List<InvoiceEntity>,
    payments: List<CustomerPaymentEntity>,
    onAddPayment: () -> Unit,
    onArchive: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = customer.name,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        if (customer.phone.isNotBlank()) {
            Text(
                text = customer.phone,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (customer.notes.isNotBlank()) {
            Text(
                text = customer.notes,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("الرصيد الحالي")
                Text(
                    text = balanceLabel(customer.balance),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (customer.balance > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onAddPayment,
                enabled = customer.balance > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("تسجيل دفعة")
            }

            OutlinedButton(
                onClick = onArchive,
                enabled = customer.balance <= 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("أرشفة العميل")
            }
        }

        Text(
            text = "فواتير العميل",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        if (invoices.isEmpty()) {
            Text(
                text = "لا توجد فواتير لهذا العميل",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            invoices.forEach { invoice ->
                InvoiceRow(invoice)
            }
        }

        Text(
            text = "دفعات السداد",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        if (payments.isEmpty()) {
            Text(
                text = "لا توجد دفعات مسجلة",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            payments.forEach { payment ->
                PaymentRow(payment)
            }
        }
    }
}

@Composable
private fun InvoiceRow(invoice: InvoiceEntity) {
    val remaining = (invoice.total - invoice.paidAmount).coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row {
                Text(
                    text = "فاتورة رقم ${invoice.id}",
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (invoice.status == InvoiceStatus.CANCELLED) {
                        "ملغاة"
                    } else {
                        paymentMethodLabel(invoice.paymentMethod)
                    },
                    color = if (invoice.status == InvoiceStatus.CANCELLED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = formatDate(invoice.createdAt),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("الإجمالي: ${formatMoney(invoice.total)}")
            Text("المدفوع وقت البيع: ${formatMoney(invoice.paidAmount)}")
            Text(
                text = "المتبقي من الفاتورة: ${formatMoney(remaining)}",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PaymentRow(payment: CustomerPaymentEntity) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row {
                Text(
                    text = "دفعة سداد",
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatMoney(payment.amount),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = formatDate(payment.createdAt),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (payment.note.isNotBlank()) {
                Text(payment.note)
            }
        }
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
private fun AddPaymentDialog(
    onDismiss: () -> Unit,
    onSave: (
        amountText: String,
        note: String,
        onResult: (Boolean) -> Unit
    ) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل دفعة سداد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = null
                    },
                    label = { Text("قيمة الدفعة") },
                    suffix = { Text("ج.م") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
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
                    if (amountText.isBlank()) {
                        errorMessage = "قيمة الدفعة مطلوبة"
                    } else {
                        onSave(amountText, note) { success ->
                            if (success) {
                                onDismiss()
                            } else {
                                errorMessage =
                                    "تعذر تسجيل الدفعة، راجع القيمة والمبلغ المتبقي"
                            }
                        }
                    }
                }
            ) {
                Text("حفظ الدفعة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

private fun balanceLabel(balance: Long): String {
    return when {
        balance > 0 -> "عليه ${formatMoney(balance)}"
        balance < 0 -> "له عند المحل ${formatMoney(-balance)}"
        else -> "لا يوجد مبلغ متبقٍ"
    }
}

private fun paymentMethodLabel(method: PaymentMethod): String {
    return when (method) {
        PaymentMethod.CASH -> "كاش"
        PaymentMethod.CARD -> "كارت"
        PaymentMethod.CREDIT -> "آجل"
    }
}

private fun formatDate(timestamp: Long): String {
    val formatter = SimpleDateFormat(
        "dd/MM/yyyy - hh:mm a",
        Locale.US
    )
    return formatter.format(Date(timestamp))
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