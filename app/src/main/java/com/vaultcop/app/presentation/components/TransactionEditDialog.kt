package com.vaultcop.app.presentation.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.CategoryEntity
import com.vaultcop.app.data.local.entity.TransactionEntity
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.presentation.theme.LocalVaultColors

@Composable
fun TransactionEditDialog(
    transaction: TransactionEntity,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onExternalPickerLaunching: () -> Unit = {},
    onAddCategory: (name: String, type: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (oldTx: TransactionEntity, newTx: TransactionEntity) -> Unit
) {
    val colors = LocalVaultColors.current
    val context = LocalContext.current
    val activeAccounts = remember(accounts) {
        accounts.filter { !it.isArchived || it.id == transaction.accountId || it.id == transaction.destinationAccountId }
    }
    val expenseCats = remember(categories) {
        val db = categories.filter { !it.isArchived && it.type.equals("EXPENSE", ignoreCase = true) }.map { it.name }
        if (db.isEmpty()) VaultConstants.EXPENSE_CATEGORIES else db
    }
    val incomeCats = remember(categories) {
        val db = categories.filter { !it.isArchived && it.type.equals("INCOME", ignoreCase = true) }.map { it.name }
        if (db.isEmpty()) VaultConstants.INCOME_CATEGORIES else db
    }

    var type by remember { mutableStateOf(transaction.type) }
    var accountId by remember { mutableStateOf(transaction.accountId ?: activeAccounts.firstOrNull()?.id) }
    var destAccountId by remember { mutableStateOf(transaction.destinationAccountId) }
    var category by remember { mutableStateOf(transaction.category.ifBlank { "General" }) }
    var amountRaw by remember { mutableStateOf(transaction.amountCop.toString()) }
    var note by remember { mutableStateOf(transaction.note) }
    var tags by remember { mutableStateOf(transaction.tags) }
    var receiptUri by remember { mutableStateOf(transaction.receiptUri) }
    var showNewCatDialog by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            receiptUri = copyReceiptToInternalStorage(context, uri)
        }
    }

    val isLoanLinked = transaction.category.equals("Préstamos", ignoreCase = true) ||
        transaction.tags.contains("prestamo", ignoreCase = true) ||
        transaction.tags.contains("abono", ignoreCase = true)

    val typeOptions = listOf(
        "EXPENSE" to "Gasto",
        "INCOME" to "Ingreso",
        "TRANSFER" to "Transferencia"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.navBarBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Editar movimiento", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)

                if (isLoanLinked) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.warningColor.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Aviso: este movimiento está vinculado a un préstamo/abono.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.warningColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (!transaction.type.equals("TAX_4X1000", ignoreCase = true)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        typeOptions.forEach { (code, label) ->
                            FilterChip(
                                selected = type.equals(code, ignoreCase = true),
                                onClick = { type = code },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Text(
                    text = if (type.equals("TRANSFER", ignoreCase = true)) "Cuenta origen *" else "Medio de pago *",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeAccounts.forEach { acc ->
                        FilterChip(
                            selected = accountId == acc.id,
                            onClick = { accountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }

                if (type.equals("TRANSFER", ignoreCase = true)) {
                    Text("Cuenta destino *", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeAccounts.forEach { acc ->
                            FilterChip(
                                selected = destAccountId == acc.id,
                                onClick = { destAccountId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                } else {
                    val cats = if (type.equals("INCOME", ignoreCase = true)) incomeCats else expenseCats
                    Text("Categoría", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        cats.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c) }
                            )
                        }
                        AssistChip(
                            onClick = { showNewCatDialog = true },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Categoría") }
                        )
                    }
                }

                CopAmountField(
                    rawDigits = amountRaw,
                    onRawDigitsChange = {
                        amountRaw = it
                        errorText = null
                    },
                    label = "Monto (COP)"
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota / descripción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Etiquetas (separadas por coma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onExternalPickerLaunching()
                            receiptPicker.launch("image/*")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (receiptUri == null) " Comprobante" else " Cambiar foto")
                    }
                    if (receiptUri != null) {
                        OutlinedButton(onClick = { receiptUri = null }) {
                            Text("Quitar")
                        }
                    }
                }

                if (errorText != null) {
                    Text(errorText.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                    Button(
                        onClick = {
                            val amount = amountRaw.toLongOrNull() ?: 0L
                            if (amount <= 0L) {
                                errorText = "Ingresa un monto mayor a 0."
                                return@Button
                            }
                            if (accountId == null) {
                                errorText = "Selecciona un medio de pago."
                                return@Button
                            }
                            if (type.equals("TRANSFER", ignoreCase = true) && (destAccountId == null || destAccountId == accountId)) {
                                errorText = "Elige una cuenta destino diferente a la origen."
                                return@Button
                            }
                            onSave(
                                transaction,
                                transaction.copy(
                                    accountId = accountId,
                                    destinationAccountId = if (type.equals("TRANSFER", ignoreCase = true)) destAccountId else null,
                                    type = type,
                                    category = if (type.equals("TRANSFER", ignoreCase = true)) "Transferencia" else category,
                                    amountCop = amount,
                                    note = note.trim().ifBlank { category },
                                    tags = tags.trim(),
                                    receiptUri = receiptUri
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Guardar") }
                }
            }
        }
    }

    if (showNewCatDialog) {
        val catType = if (type.equals("INCOME", ignoreCase = true)) "INCOME" else "EXPENSE"
        NewCategoryMiniDialog(
            type = catType,
            onDismiss = { showNewCatDialog = false },
            onSave = { newName, colorHex ->
                onAddCategory(newName, catType, colorHex)
                category = newName
                showNewCatDialog = false
            }
        )
    }
}
