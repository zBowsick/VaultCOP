package com.vaultcop.app.presentation.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.LoanDirection
import com.vaultcop.app.data.local.entity.LoanStatus
import com.vaultcop.app.data.local.entity.LoanWithPayments
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import com.vaultcop.app.presentation.components.CurrencyText
import com.vaultcop.app.presentation.components.GlassCard
import com.vaultcop.app.presentation.theme.LocalVaultColors

@Composable
fun LoansScreen(
    loans: List<LoanWithPayments>,
    accounts: List<AccountEntity>,
    tax4x1000Enabled: Boolean,
    defaultRecordTax: Boolean,
    hideBalances: Boolean,
    onQuickPayment: (
        loanId: Long,
        accountId: Long,
        amountCop: Long,
        note: String,
        tax4x1000AmountCop: Long,
        recordTaxAsMovement: Boolean
    ) -> Unit,
    onAddLoan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    val context = LocalContext.current
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    var paymentTarget by remember { mutableStateOf<LoanWithPayments?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Préstamos y Deudas",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Button(onClick = onAddLoan) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Nuevo")
                }
            }
        }

        if (loans.isEmpty()) {
            item {
                GlassCard {
                    Text("Aún no tienes préstamos registrados.", color = colors.textSecondary)
                }
            }
        }

        items(loans, key = { it.loan.id }) { item ->
            val summary = LoanCalculatorUseCase.evaluateSummary(item.loan)
            val badgeColor = when (summary.status) {
                LoanStatus.OVERDUE -> colors.expenseColor
                LoanStatus.DUE_SOON -> colors.warningColor
                LoanStatus.UP_TO_DATE -> colors.primaryAccent
                LoanStatus.PAID -> colors.incomeColor
            }
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(item.loan.personName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            if (item.loan.direction == LoanDirection.LENT) "Me debe" else "Debo",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Text(summary.status.name, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                }

                Spacer(Modifier.height(10.dp))
                CurrencyText(summary.remainingCop, hidden = hideBalances, color = colors.textPrimary)
                Text("Abonos registrados: ${item.payments.size}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)

                if (summary.remainingCop > 0L) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { paymentTarget = item }) {
                            Text("Abonar")
                        }
                        OutlinedButton(onClick = { shareWhatsApp(context, LoanCalculatorUseCase.buildWhatsAppReceipt(item.loan)) }) {
                            Text("WhatsApp")
                        }
                    }
                }
            }
        }
    }

    paymentTarget?.let { target ->
        val summary = LoanCalculatorUseCase.evaluateSummary(target.loan)
        var amountRaw by remember(target.loan.id) { mutableStateOf(summary.nextInstallmentCop.toString()) }
        var note by remember(target.loan.id) { mutableStateOf("Abono de cuota") }
        var selectedAccId by remember(activeAccounts) { mutableStateOf(activeAccounts.firstOrNull()?.id) }
        var recordTax by remember { mutableStateOf(defaultRecordTax) }
        var error by remember { mutableStateOf<String?>(null) }

        val selectedAcc = activeAccounts.firstOrNull { it.id == selectedAccId }
        val amountVal = amountRaw.toLongOrNull() ?: 0L
        val estTax = if (
            tax4x1000Enabled &&
            target.loan.direction == LoanDirection.BORROWED &&
            selectedAcc?.isTax4x1000Eligible == true
        ) VaultConstants.calculate4x1000(amountVal) else 0L

        Dialog(onDismissRequest = { paymentTarget = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.navBarBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Registrar abono · ${target.loan.personName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text("Medio de pago *", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeAccounts.forEach { acc ->
                            FilterChip(
                                selected = selectedAccId == acc.id,
                                onClick = { selectedAccId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                    com.vaultcop.app.presentation.components.CopAmountField(
                        rawDigits = amountRaw,
                        onRawDigitsChange = { amountRaw = it },
                        label = "Monto del abono (COP)"
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Nota") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (estTax > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "4x1000 est.: ${LoanCalculatorUseCase.formatCop(estTax)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.warningColor
                            )
                            Switch(checked = recordTax, onCheckedChange = { recordTax = it })
                        }
                    }
                    if (error != null) {
                        Text(error.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { paymentTarget = null }, modifier = Modifier.weight(1f)) {
                            Text("Cancelar")
                        }
                        Button(
                            onClick = {
                                val accId = selectedAccId
                                if (accId == null) {
                                    error = "Selecciona un medio de pago."
                                    return@Button
                                }
                                if (amountVal <= 0L) {
                                    error = "Ingresa un monto válido."
                                    return@Button
                                }
                                onQuickPayment(target.loan.id, accId, amountVal, note.trim(), estTax, recordTax)
                                paymentTarget = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }
}

private fun shareWhatsApp(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(intent) }.getOrElse {
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }, "Compartir resumen"))
    }
}
