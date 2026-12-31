package com.vaultcop.app.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.vaultcop.app.R
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.BudgetEntity
import com.vaultcop.app.data.local.entity.RecurringExpenseEntity
import com.vaultcop.app.data.local.entity.TransactionEntity
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.presentation.components.CurrencyText
import com.vaultcop.app.presentation.components.GlassCard
import com.vaultcop.app.presentation.components.VaultLogo
import com.vaultcop.app.presentation.components.parseHexColor
import com.vaultcop.app.presentation.theme.LocalVaultColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    accounts: List<AccountEntity>,
    totalBalanceCop: Long,
    monthlyIncomeCop: Long,
    monthlyExpenseCop: Long,
    lentTotalCop: Long,
    borrowedTotalCop: Long,
    upcomingRecurring: List<RecurringExpenseEntity>,
    recentTransactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    monthTransactions: List<TransactionEntity>,
    hideBalances: Boolean,
    onToggleHide: () -> Unit,
    onQuickExpense: () -> Unit,
    onQuickIncome: () -> Unit,
    onQuickTransfer: () -> Unit,
    onQuickLoan: () -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (AccountEntity) -> Unit,
    onPayRecurring: (RecurringExpenseEntity, Long) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onSeeAllTransactions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale("es", "CO")) }
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val currentMonth = remember { VaultConstants.currentMonthKey() }
    val pendingRecurring = remember(upcomingRecurring, currentMonth) {
        upcomingRecurring.filter { it.isActive && it.lastPaidMonthKey != currentMonth }
    }

    val generalBudget = remember(budgets) { budgets.firstOrNull { it.category == "GENERAL" } ?: budgets.firstOrNull() }
    val budgetSpent = remember(generalBudget, monthTransactions) {
        if (generalBudget == null) 0L else monthTransactions.filter {
            val isOut = it.type.equals("EXPENSE", ignoreCase = true) || it.type.equals("TAX_4X1000", ignoreCase = true)
            isOut && (generalBudget.category == "GENERAL" || it.category.equals(generalBudget.category, ignoreCase = true))
        }.sumOf { it.amountCop }
    }
    val budgetLimit = generalBudget?.let { (it.limitCop + it.carryOverCop).coerceAtLeast(1L) } ?: 0L
    val budgetRatio = if (budgetLimit > 0L) (budgetSpent.toFloat() / budgetLimit.toFloat()).coerceIn(0f, 1.25f) else 0f
    val budgetPct = if (budgetLimit > 0L) ((budgetSpent * 100.0) / budgetLimit).toInt() else 0
    val budgetBarColor = when {
        budgetPct >= 100 -> colors.expenseColor
        budgetPct >= 80 -> colors.warningColor
        else -> colors.primaryAccent
    }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Dynamic accent-tinted logo badge that updates with theme
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = colors.primaryAccent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.5f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            VaultLogo(size = 26.dp)
                        }
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("VaultCOP", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.primaryAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primaryAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text("Bóveda financiera · Banca Glass", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
                IconButton(onClick = onToggleHide) {
                    Icon(
                        imageVector = if (hideBalances) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (hideBalances) "Mostrar saldos" else "Ocultar saldos",
                        tint = colors.primaryAccent
                    )
                }
            }
        }

        item {
            GlassCard {
                Text("Balance total", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Spacer(Modifier.height(6.dp))
                CurrencyText(totalBalanceCop, hidden = hideBalances, style = MaterialTheme.typography.displaySmall, color = colors.textPrimary)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Ingresos del mes", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        CurrencyText(monthlyIncomeCop, hidden = hideBalances, style = MaterialTheme.typography.titleMedium, color = colors.incomeColor)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Gastos del mes", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        CurrencyText(monthlyExpenseCop, hidden = hideBalances, style = MaterialTheme.typography.titleMedium, color = colors.expenseColor)
                    }
                }
            }
        }

        // Compact accounts carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mis cuentas", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    TextButton(onClick = onAddAccount) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Cuenta")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    activeAccounts.forEach { acc ->
                        val accColor = parseHexColor(acc.colorHex, colors.primaryAccent)
                        Surface(
                            modifier = Modifier
                                .width(142.dp)
                                .clickable { onEditAccount(acc) },
                            shape = RoundedCornerShape(18.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, accColor.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(accColor))
                                    Text(acc.name, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1)
                                }
                                CurrencyText(acc.balanceCop, hidden = hideBalances, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Quick action row
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onQuickExpense) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Gasto")
                }

                OutlinedButton(onClick = onQuickIncome) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Ingreso")
                }

                OutlinedButton(onClick = onQuickTransfer) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Transferir")
                }

                OutlinedButton(onClick = onQuickLoan) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Préstamo")
                }
            }
        }

        // Integrated Monthly Budget Card with 80% and 100% marks
        if (generalBudget != null) {
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Presupuesto (${if (generalBudget.category == "GENERAL") "General" else generalBudget.category})",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text("Alertas al 80% y 100%", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        if (budgetPct >= 80) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = budgetBarColor, modifier = Modifier.size(20.dp))
                        }
                        Text("$budgetPct%", style = MaterialTheme.typography.titleMedium, color = budgetBarColor)
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(colors.cardBorder.copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(budgetRatio.coerceIn(0.02f, 1f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(budgetBarColor)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        CurrencyText(budgetSpent, hidden = hideBalances, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                        CurrencyText(budgetLimit, hidden = hideBalances, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    if (budgetPct >= 100) {
                        Text("¡Atención! Has superado el 100% de este presupuesto.", style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                    } else if (budgetPct >= 80) {
                        Text("Aviso: Has alcanzado el 80% de tu límite presupuestal.", style = MaterialTheme.typography.labelSmall, color = colors.warningColor)
                    }
                }
            }
        }

        // Upcoming recurring expenses (1-tap pay)
        if (pendingRecurring.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Próximos pagos fijos", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    pendingRecurring.take(3).forEach { item ->
                        val accName = accountMap[item.accountId]?.name ?: activeAccounts.firstOrNull()?.name ?: "Efectivo"
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text("Día ${item.dayOfMonth} · $accName", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CurrencyText(item.amountCop, hidden = hideBalances, style = MaterialTheme.typography.labelSmall, color = colors.warningColor)
                                    Button(
                                        onClick = {
                                            val accId = item.accountId ?: activeAccounts.firstOrNull()?.id ?: return@Button
                                            onPayRecurring(item, accId)
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Pagar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Me deben", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    CurrencyText(lentTotalCop, hidden = hideBalances, style = MaterialTheme.typography.titleMedium, color = colors.incomeColor)
                }
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Debo", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    CurrencyText(borrowedTotalCop, hidden = hideBalances, style = MaterialTheme.typography.titleMedium, color = colors.warningColor)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                TextButton(onClick = onSeeAllTransactions) {
                    Text("Ver todos", color = colors.primaryAccent)
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        "Sin gastos ni ingresos registrados aún. Usa \"↓ Gasto\" o \"↑ Ingreso\" para comenzar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(recentTransactions.take(5), key = { it.id }) { tx ->
                val isIncome = tx.type.equals("INCOME", ignoreCase = true)
                val isTransfer = tx.type.equals("TRANSFER", ignoreCase = true)
                val accent = when {
                    isIncome -> colors.incomeColor
                    isTransfer -> colors.primaryAccent
                    else -> colors.expenseColor
                }
                val srcName = accountMap[tx.accountId]?.name ?: "Otro"
                val dstName = accountMap[tx.destinationAccountId]?.name
                val medioLabel = if (isTransfer && dstName != null) "$srcName → $dstName" else srcName

                GlassCard(modifier = Modifier.clickable { onEditTransaction(tx) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when {
                                    isIncome -> Icons.Rounded.ArrowDownward
                                    isTransfer -> Icons.Rounded.SwapHoriz
                                    else -> Icons.Rounded.ArrowUpward
                                },
                                contentDescription = null,
                                tint = accent
                            )
                            Column {
                                Text(tx.note.ifBlank { tx.category }, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("$medioLabel · ${dateFormatter.format(Date(tx.timestamp))}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CurrencyText(
                                amountCop = if (isIncome || isTransfer) tx.amountCop else -tx.amountCop,
                                hidden = hideBalances,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent
                            )
                            IconButton(onClick = { onDeleteTransaction(tx) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Eliminar movimiento",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}