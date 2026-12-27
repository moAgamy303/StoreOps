package com.agamy.storeops.ui.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agamy.storeops.data.local.CategoryEntity
import com.agamy.storeops.data.local.ProductEntity

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductFormDialog(
    categories: List<CategoryEntity>,
    initialProduct: ProductEntity? = null,
    onDismiss: () -> Unit,
    onArchive: (() -> Unit)? = null,
    onSave: (
        name: String,
        barcode: String,
        categoryId: Long?,
        purchasePrice: String,
        salePrice: String,
        stock: String,
        threshold: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    var name by remember(initialProduct?.id) {
        mutableStateOf(initialProduct?.name ?: "")
    }
    var barcode by remember(initialProduct?.id) {
        mutableStateOf(initialProduct?.barcode ?: "")
    }
    var categoryId by remember(initialProduct?.id) {
        mutableStateOf(initialProduct?.categoryId)
    }
    var purchasePrice by remember(initialProduct?.id) {
        mutableStateOf(initialProduct?.let { formatPriceForInput(it.purchasePrice) } ?: "")
    }
    var salePrice by remember(initialProduct?.id) {
        mutableStateOf(initialProduct?.let { formatPriceForInput(it.salePrice) } ?: "")
    }
    var stock by remember(initialProduct?.id) {
        mutableStateOf(initialProduct?.stockQuantity?.toString() ?: "0")
    }
    var threshold by remember(initialProduct?.id) {
        mutableStateOf(initialProduct?.lowStockThreshold?.toString() ?: "5")
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (initialProduct == null) "إضافة منتج" else "تعديل المنتج" ,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المنتج") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("الباركود (اختياري)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("التصنيف", fontWeight = FontWeight.Bold)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = categoryId == null,
                        onClick = { categoryId = null },
                        label = { Text("بدون تصنيف") }
                    )
                    categories.forEach { category ->
                        FilterChip(
                            selected = categoryId == category.id,
                            onClick = { categoryId = category.id },
                            label = { Text(category.name) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = purchasePrice,
                        onValueChange = { purchasePrice = it },
                        label = { Text("سعر الشراء") },
                        suffix = { Text("ج.م") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salePrice,
                        onValueChange = { salePrice = it },
                        label = { Text("سعر البيع") },
                        suffix = { Text("ج.م") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it },
                        label = { Text("الكمية الحالية") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it },
                        label = { Text("حد التنبيه") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (initialProduct != null && onArchive != null) {
                    TextButton(
                        onClick = onArchive,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "أرشفة المنتج",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
                    onSave(
                        name,
                        barcode,
                        categoryId,
                        purchasePrice,
                        salePrice,
                        stock,
                        threshold
                    ) { success, message ->
                        if (success) {
                            onDismiss()
                        } else {
                            errorMessage = message
                        }
                    }
                }
            ) {
                Text(if (initialProduct == null) "حفظ المنتج" else "حفظ التعديلات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )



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