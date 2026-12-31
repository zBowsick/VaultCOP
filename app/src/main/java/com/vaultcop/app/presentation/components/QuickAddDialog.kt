package com.vaultcop.app.presentation.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.CategoryEntity
import com.vaultcop.app.data.local.entity.LoanDirection
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import com.vaultcop.app.presentation.theme.LocalThousandsSeparator
import com.vaultcop.app.presentation.theme.LocalVaultColors
import java.io.File
import java.util.concurrent.TimeUnit

enum class QuickAddMode(val label: String) {
    EXPENSE("Gasto"),
    INCOME("Ingreso"),
    TRANSFER("Transferir"),
    LOAN("Préstamo")
}

@Composable
fun QuickAddDialog(
    initialMode: QuickAddMode = QuickAddMode.EXPENSE,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    tax4x1000Enabled: Boolean,
    defaultRecordTax: Boolean,
    onExternalPickerLaunching: () -> Unit = {},
    onAddCategory: (name: String, type: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit,
    onSaveTransaction: (
        type: String,
        accountId: Long,
        category: String,
        amountCop: Long,
        note: String,
        tags: String,
        receiptUri: String?,
        tax4x1000AmountCop: Long,
        recordTaxAsMovement: Boolean
    ) -> Unit,
    onSaveTransfer: (
        fromAccountId: Long,
        toAccountId: Long,
        amountCop: Long,
        note: String,
        tax4x1000AmountCop: Long,
        recordTaxAsMovement: Boolean
    ) -> Unit,
    onSaveLoan: (
        personName: String,
        direction: LoanDirection,
        accountId: Long,
        principalCop: Long,
        interestRatePercent: Double,
        installmentCount: Int,
        dueDateEpochMillis: Long,
        notes: String,
        applyToBalance: Boolean
    ) -> Unit
) {
    val colors = LocalVaultColors.current
    val separator = LocalThousandsSeparator.current
    val context = LocalContext.current
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }

    var mode by remember { mutableStateOf(initialMode) }
    var selectedAccountId by remember(activeAccounts) { mutableStateOf(activeAccounts.firstOrNull()?.id) }
    var destAccountId by remember(activeAccounts) {
        mutableStateOf(activeAccounts.getOrNull(1)?.id ?: activeAccounts.firstOrNull()?.id)
    }

    val expenseCats = remember(categories) {
        val db = categories.filter { !it.isArchived && it.type.equals("EXPENSE", ignoreCase = true) }.map { it.name }
        if (db.isEmpty()) VaultConstants.EXPENSE_CATEGORIES else db
    }
    val incomeCats = remember(categories) {
        val db = categories.filter { !it.isArchived && it.type.equals("INCOME", ignoreCase = true) }.map { it.name }
        if (db.isEmpty()) VaultConstants.INCOME_CATEGORIES else db
    }

    var txAmountRaw by remember { mutableStateOf("") }
    var txNote by remember { mutableStateOf("") }
    var txTags by remember { mutableStateOf("") }
    var txCategory by remember(mode) {
        mutableStateOf(if (mode == QuickAddMode.INCOME) incomeCats.first() else expenseCats.first())
    }
    var receiptUri by remember { mutableStateOf<String?>(null) }
    var recordTax by remember { mutableStateOf(defaultRecordTax) }
    var showNewCatDialog by remember { mutableStateOf(false) }

    // Loan state
    var personName by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(LoanDirection.LENT) }
    var principalRaw by remember { mutableStateOf("") }
    var interestRaw by remember { mutableStateOf("0") }
    var installmentsRaw by remember { mutableStateOf("1") }
    var dueDaysRaw by remember { mutableStateOf("30") }
    var loanNotes by remember { mutableStateOf("") }
    var applyLoanToBalance by remember { mutableStateOf(false) }

    var errorText by remember { mutableStateOf<String?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            receiptUri = copyReceiptToInternalStorage(context, uri)
        }
    }

    val selectedAccount = activeAccounts.firstOrNull { it.id == selectedAccountId }
    val amountForTax = txAmountRaw.toLongOrNull() ?: 0L
    val estimated4x1000 = if (
        tax4x1000Enabled &&
        selectedAccount?.isTax4x1000Eligible == true &&
        (mode == QuickAddMode.EXPENSE || mode == QuickAddMode.TRANSFER)
    ) {
        VaultConstants.calculate4x1000(amountForTax)
    } else 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.navBarBackground,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (mode) {
                        QuickAddMode.EXPENSE -> "Registrar gasto"
                        QuickAddMode.INCOME -> "Registrar ingreso"
                        QuickAddMode.TRANSFER -> "Transferencia interna"
                        QuickAddMode.LOAN -> "Nuevo préstamo / deuda"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickAddMode.entries.forEach { entry ->
                        FilterChip(
                            selected = mode == entry,
                            onClick = {
                                mode = entry
                                errorText = null
                            },
                            label = { Text(entry.label) }
                        )
                    }
                }

                // Mandatory payment account selector
                Text(
                    text = if (mode == QuickAddMode.TRANSFER) "Cuenta origen *" else "Medio de pago *",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeAccounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.id,
                            onClick = {
                                selectedAccountId = acc.id
                                errorText = null
                            },
                            label = { Text(acc.name) }
                        )
                    }
                }

                if (mode == QuickAddMode.TRANSFER) {
                    Text("Cuenta destino *", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeAccounts.forEach { acc ->
                            FilterChip(
                                selected = destAccountId == acc.id,
                                onClick = {
                                    destAccountId = acc.id
                                    errorText = null
                                },
                                label = { Text(acc.name) }
                            )
                        }
                    }

                    CopAmountField(
                        rawDigits = txAmountRaw,
                        onRawDigitsChange = {
                            txAmountRaw = it
                            errorText = null
                        },
                        label = "Monto a transferir (COP)"
                    )

                    OutlinedTextField(
                        value = txNote,
                        onValueChange = { txNote = it },
                        label = { Text("Nota (opcional)") },
                        placeholder = { Text("Ej: Recarga Nequi desde Efectivo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (mode == QuickAddMode.EXPENSE || mode == QuickAddMode.INCOME) {
                    val cats = if (mode == QuickAddMode.INCOME) incomeCats else expenseCats
                    Text("Categoría", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        cats.forEach { cat ->
                            FilterChip(
                                selected = txCategory == cat,
                                onClick = { txCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                        AssistChip(
                            onClick = { showNewCatDialog = true },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Categoría") }
                        )
                    }

                    CopAmountField(
                        rawDigits = txAmountRaw,
                        onRawDigitsChange = {
                            txAmountRaw = it
                            errorText = null
                        },
                        label = "Monto (COP)"
                    )

                    OutlinedTextField(
                        value = txNote,
                        onValueChange = { txNote = it },
                        label = { Text("Descripción") },
                        placeholder = {
                            Text(if (mode == QuickAddMode.EXPENSE) "Ej: Mercado, transporte" else "Ej: Salario, venta")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = txTags,
                        onValueChange = { txTags = it },
                        label = { Text("Etiquetas (separadas por coma)") },
                        placeholder = { Text("Ej: urgente, trabajo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            onExternalPickerLaunching()
                            receiptPicker.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null)
                        Text(
                            if (receiptUri == null) "  Adjuntar comprobante (opcional)"
                            else "  Comprobante adjunto ✓"
                        )
                    }
                }

                if (estimated4x1000 > 0L) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.warningColor.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "4x1000 estimado: ${LoanCalculatorUseCase.formatCop(estimated4x1000, separator)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.warningColor
                                )
                                Text(
                                    text = if (recordTax) "Se registrará como gasto de impuesto" else "Solo referencia informativa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                            Switch(checked = recordTax, onCheckedChange = { recordTax = it })
                        }
                    }
                }

                if (mode == QuickAddMode.LOAN) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = direction == LoanDirection.LENT,
                            onClick = { direction = LoanDirection.LENT },
                            label = { Text("Me debe") }
                        )
                        FilterChip(
                            selected = direction == LoanDirection.BORROWED,
                            onClick = { direction = LoanDirection.BORROWED },
                            label = { Text("Debo") }
                        )
                    }

                    OutlinedTextField(
                        value = personName,
                        onValueChange = {
                            personName = it
                            errorText = null
                        },
                        label = { Text("Nombre de la persona") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    CopAmountField(
                        rawDigits = principalRaw,
                        onRawDigitsChange = {
                            principalRaw = it
                            errorText = null
                        },
                        label = "Monto principal (COP)"
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = interestRaw,
                            onValueChange = { interestRaw = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Interés %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = installmentsRaw,
                            onValueChange = { installmentsRaw = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Cuotas") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dueDaysRaw,
                            onValueChange = { dueDaysRaw = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Días") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = loanNotes,
                        onValueChange = { loanNotes = it },
                        label = { Text("Nota (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reflejar en saldo de cuenta", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("Descuenta si prestas o suma si recibes", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        Switch(checked = applyLoanToBalance, onCheckedChange = { applyLoanToBalance = it })
                    }

                    val principal = principalRaw.toLongOrNull() ?: 0L
                    val rate = interestRaw.toDoubleOrNull() ?: 0.0
                    val installments = (installmentsRaw.toIntOrNull() ?: 1).coerceAtLeast(1)
                    if (principal > 0L) {
                        val total = LoanCalculatorUseCase.calculateTotalToPay(principal, rate)
                        Text(
                            text = "Total: ${LoanCalculatorUseCase.formatCop(total, separator)} · Cuota aprox.: ${LoanCalculatorUseCase.formatCop(total / installments, separator)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primaryAccent
                        )
                    }
                }

                if (errorText != null) {
                    Text(errorText.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                    Button(
                        onClick = {
                            val accId = selectedAccountId
                            if (accId == null) {
                                errorText = "Debes seleccionar un medio de pago."
                                return@Button
                            }
                            when (mode) {
                                QuickAddMode.EXPENSE, QuickAddMode.INCOME -> {
                                    val amount = txAmountRaw.toLongOrNull() ?: 0L
                                    if (amount <= 0L) {
                                        errorText = "Ingresa un monto mayor a 0."
                                        return@Button
                                    }
                                    val type = if (mode == QuickAddMode.INCOME) "INCOME" else "EXPENSE"
                                    val cleanNote = txNote.trim().ifEmpty { txCategory }
                                    onSaveTransaction(
                                        type,
                                        accId,
                                        txCategory,
                                        amount,
                                        cleanNote,
                                        txTags.trim(),
                                        receiptUri,
                                        estimated4x1000,
                                        recordTax
                                    )
                                }
                                QuickAddMode.TRANSFER -> {
                                    val dstId = destAccountId
                                    val amount = txAmountRaw.toLongOrNull() ?: 0L
                                    if (dstId == null || dstId == accId) {
                                        errorText = "Elige una cuenta destino diferente a la origen."
                                        return@Button
                                    }
                                    if (amount <= 0L) {
                                        errorText = "Ingresa un monto mayor a 0."
                                        return@Button
                                    }
                                    onSaveTransfer(accId, dstId, amount, txNote.trim(), estimated4x1000, recordTax)
                                }
                                QuickAddMode.LOAN -> {
                                    val cleanName = personName.trim()
                                    val principal = principalRaw.toLongOrNull() ?: 0L
                                    if (cleanName.isEmpty()) {
                                        errorText = "Escribe el nombre de la persona."
                                        return@Button
                                    }
                                    if (principal <= 0L) {
                                        errorText = "Ingresa un monto principal mayor a 0."
                                        return@Button
                                    }
                                    val interest = interestRaw.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                    val installments = (installmentsRaw.toIntOrNull() ?: 1).coerceAtLeast(1)
                                    val dueDays = (dueDaysRaw.toLongOrNull() ?: 30L).coerceAtLeast(1L)
                                    val dueEpoch = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(dueDays)
                                    onSaveLoan(
                                        cleanName,
                                        direction,
                                        accId,
                                        principal,
                                        interest,
                                        installments,
                                        dueEpoch,
                                        loanNotes.trim(),
                                        applyLoanToBalance
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Guardar") }
                }
            }
        }
    }

    if (showNewCatDialog) {
        val catType = if (mode == QuickAddMode.INCOME) "INCOME" else "EXPENSE"
        NewCategoryMiniDialog(
            type = catType,
            onDismiss = { showNewCatDialog = false },
            onSave = { name, colorHex ->
                onAddCategory(name, catType, colorHex)
                txCategory = name
                showNewCatDialog = false
            }
        )
    }
}

@Composable
fun NewCategoryMiniDialog(
    type: String,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: String) -> Unit
) {
    val colors = LocalVaultColors.current
    var name by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf(VaultConstants.ACCOUNT_COLORS.first()) }
    var err by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = colors.navBarBackground, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (type == "INCOME") "Nueva categoría de ingreso" else "Nueva categoría de gasto",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej: Mascotas, Café") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultConstants.ACCOUNT_COLORS.forEach { hex ->
                        val c = parseHexColor(hex)
                        val selected = hex == colorHex
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (selected) 3.dp else 1.dp, if (selected) colors.textPrimary else Color.Transparent, CircleShape)
                                .clickable { colorHex = hex }
                        )
                    }
                }
                if (err != null) Text(err.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                    Button(
                        onClick = {
                            val clean = name.trim()
                            if (clean.isEmpty()) {
                                err = "Ingresa un nombre."
                                return@Button
                            }
                            onSave(clean, colorHex)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Crear") }
                }
            }
        }
    }
}

fun copyReceiptToInternalStorage(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "receipts").apply { mkdirs() }
    val target = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    target.absolutePath
}.getOrNull()
