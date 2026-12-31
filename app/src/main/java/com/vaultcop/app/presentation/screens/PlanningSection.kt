package com.vaultcop.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.BudgetEntity
import com.vaultcop.app.data.local.entity.RecurringExpenseEntity
import com.vaultcop.app.data.local.entity.SavingsGoalEntity
import com.vaultcop.app.data.local.entity.TransactionEntity
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import com.vaultcop.app.presentation.components.CopAmountField
import com.vaultcop.app.presentation.components.CurrencyText
import com.vaultcop.app.presentation.components.GlassCard
import com.vaultcop.app.presentation.theme.LocalVaultColors

@Composable
fun BudgetsBlock(
    budgets: List<BudgetEntity>,
    monthTransactions: List<TransactionEntity>,
    hideBalances: Boolean,
    onUpsertBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit
) {
    val colors = LocalVaultColors.current
    var showAdd by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Presupuestos mensuales", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Button(onClick = { showAdd = true }) { Text("+ Presupuesto") }
        }

        if (budgets.isEmpty()) {
            GlassCard {
                Text(
                    "Define un presupuesto general o por categoría para recibir alertas al 80% y 100%.",
                    color = colors.textSecondary
                )
            }
        } else {
            budgets.forEach { b ->
                val spent = monthTransactions.filter {
                    val isOut = it.type.equals("EXPENSE", ignoreCase = true) || it.type.equals("TAX_4X1000", ignoreCase = true)
                    isOut && (b.category == "GENERAL" || it.category.equals(b.category, ignoreCase = true))
                }.sumOf { it.amountCop }
                val effectiveLimit = (b.limitCop + b.carryOverCop).coerceAtLeast(1L)
                val ratio = (spent.toFloat() / effectiveLimit.toFloat()).coerceIn(0f, 1.25f)
                val pct = ((spent * 100.0) / effectiveLimit).toInt()
                val barColor = when {
                    pct >= 100 -> colors.expenseColor
                    pct >= 80 -> colors.warningColor
                    else -> colors.incomeColor
                }

                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (b.category == "GENERAL") "General mensual" else b.category,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (b.rolloverEnabled) "Arrastre de saldo activo" else "Reinicio mensual automático",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        if (pct >= 80) {
                            Icon(Icons.Rounded.Warning, contentDescription = "Alerta presupuesto", tint = barColor)
                            Spacer(Modifier.width(4.dp))
                        }
                        Text("$pct%", style = MaterialTheme.typography.titleMedium, color = barColor)
                        IconButton(onClick = { onDeleteBudget(b) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = colors.textSecondary)
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(colors.cardBorder.copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0.02f, 1f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(barColor)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        CurrencyText(spent, hidden = hideBalances, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                        CurrencyText(effectiveLimit, hidden = hideBalances, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    if (pct >= 100) {
                        Text("Alerta: superaste el 100% de este presupuesto.", style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                    } else if (pct >= 80) {
                        Text("Alerta: alcanzaste el 80% o más de tu límite.", style = MaterialTheme.typography.labelSmall, color = colors.warningColor)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var category by remember { mutableStateOf("GENERAL") }
        var limitRaw by remember { mutableStateOf("") }
        var rollover by remember { mutableStateOf(false) }
        val options = listOf("GENERAL") + VaultConstants.EXPENSE_CATEGORIES

        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.navBarBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configurar presupuesto", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        options.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(if (cat == "GENERAL") "General" else cat) }
                            )
                        }
                    }
                    CopAmountField(
                        rawDigits = limitRaw,
                        onRawDigitsChange = { limitRaw = it },
                        label = "Límite mensual (COP)",
                        showQuickChips = false
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Arrastrar saldo disponible", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Switch(checked = rollover, onCheckedChange = { rollover = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(
                            onClick = {
                                val limit = limitRaw.toLongOrNull() ?: 0L
                                if (limit > 0L) {
                                    onUpsertBudget(BudgetEntity(category = category, limitCop = limit, rolloverEnabled = rollover))
                                    showAdd = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Guardar") }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalsAndRecurringBlock(
    goals: List<SavingsGoalEntity>,
    recurringExpenses: List<RecurringExpenseEntity>,
    accounts: List<AccountEntity>,
    hideBalances: Boolean,
    onAddGoal: (SavingsGoalEntity) -> Unit,
    onContributeGoal: (SavingsGoalEntity, Long, Long?) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onAddRecurring: (RecurringExpenseEntity) -> Unit,
    onPayRecurring: (RecurringExpenseEntity, Long) -> Unit,
    onToggleRecurring: (RecurringExpenseEntity) -> Unit,
    onDeleteRecurring: (RecurringExpenseEntity) -> Unit
) {
    val colors = LocalVaultColors.current
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    val currentMonth = remember { VaultConstants.currentMonthKey() }
    var showGoalDialog by remember { mutableStateOf(false) }
    var contributeTarget by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var showRecurringDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Savings Goals
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Metas de ahorro", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Button(onClick = { showGoalDialog = true }) { Text("+ Meta") }
        }
        if (goals.isEmpty()) {
            GlassCard {
                Text("Aún no tienes metas de ahorro.", color = colors.textSecondary)
            }
        } else {
            goals.forEach { g ->
                val ratio = (g.savedCop.toFloat() / g.targetCop.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                val pct = (ratio * 100).toInt()
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Avance: $pct%", style = MaterialTheme.typography.labelSmall, color = colors.incomeColor)
                        }
                        IconButton(onClick = { onDeleteGoal(g) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar meta", tint = colors.textSecondary)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(colors.cardBorder.copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceAtLeast(0.02f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(colors.primaryAccent)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        CurrencyText(g.savedCop, hidden = hideBalances, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                        Text(
                            text = if (hideBalances) "Meta: ••••••" else "Meta: ${LoanCalculatorUseCase.formatCop(g.targetCop)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { contributeTarget = g }) { Text("Abonar a meta") }
                }
            }
        }

        // Recurring Expenses
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gastos fijos / suscripciones", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Button(onClick = { showRecurringDialog = true }) { Text("+ Fijo") }
        }
        if (recurringExpenses.isEmpty()) {
            GlassCard {
                Text("Agrega servicios o suscripciones mensuales para recibir alertas y pagar en 1 toque.", color = colors.textSecondary)
            }
        } else {
            recurringExpenses.forEach { r ->
                val paidThisMonth = r.lastPaidMonthKey == currentMonth
                val accName = accounts.firstOrNull { it.id == r.accountId }?.name ?: "Principal"
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Día ${r.dayOfMonth} · ${r.category} · $accName",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(checked = r.isActive, onCheckedChange = { onToggleRecurring(r) })
                        IconButton(onClick = { onDeleteRecurring(r) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar pago fijo", tint = colors.textSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CurrencyText(r.amountCop, hidden = hideBalances, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        if (paidThisMonth) {
                            Text("Pagado este mes ✓", style = MaterialTheme.typography.labelSmall, color = colors.incomeColor)
                        } else if (r.isActive) {
                            Button(
                                onClick = {
                                    val accId = r.accountId ?: activeAccounts.firstOrNull()?.id ?: return@Button
                                    onPayRecurring(r, accId)
                                }
                            ) { Text("Pagar hoy") }
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        var name by remember { mutableStateOf("") }
        var targetRaw by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showGoalDialog = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.navBarBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Nueva meta de ahorro", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre (ej. Viaje, Fondo emergencia)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CopAmountField(
                        rawDigits = targetRaw,
                        onRawDigitsChange = { targetRaw = it },
                        label = "Objetivo (COP)",
                        showQuickChips = false
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showGoalDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(
                            onClick = {
                                val target = targetRaw.toLongOrNull() ?: 0L
                                if (name.isNotBlank() && target > 0L) {
                                    onAddGoal(SavingsGoalEntity(name = name.trim(), targetCop = target))
                                    showGoalDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Guardar") }
                    }
                }
            }
        }
    }

    contributeTarget?.let { goal ->
        var amountRaw by remember { mutableStateOf("") }
        var selectedAccId by remember(activeAccounts) { mutableStateOf(activeAccounts.firstOrNull()?.id) }
        Dialog(onDismissRequest = { contributeTarget = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.navBarBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Abonar a ${goal.name}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeAccounts.forEach { acc ->
                            FilterChip(selected = selectedAccId == acc.id, onClick = { selectedAccId = acc.id }, label = { Text(acc.name) })
                        }
                    }
                    CopAmountField(
                        rawDigits = amountRaw,
                        onRawDigitsChange = { amountRaw = it },
                        label = "Monto (COP)",
                        showQuickChips = false
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { contributeTarget = null }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(
                            onClick = {
                                val amt = amountRaw.toLongOrNull() ?: 0L
                                if (amt > 0L) {
                                    onContributeGoal(goal, amt, selectedAccId)
                                    contributeTarget = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Abonar") }
                    }
                }
            }
        }
    }

    if (showRecurringDialog) {
        var name by remember { mutableStateOf("") }
        var amountRaw by remember { mutableStateOf("") }
        var dayRaw by remember { mutableStateOf("15") }
        var category by remember { mutableStateOf("Servicios") }
        var selectedAccId by remember(activeAccounts) { mutableStateOf(activeAccounts.firstOrNull()?.id) }

        Dialog(onDismissRequest = { showRecurringDialog = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.navBarBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Nuevo gasto fijo / suscripción", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre (ej. Internet, Netflix)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1.4f)) {
                            CopAmountField(
                                rawDigits = amountRaw,
                                onRawDigitsChange = { amountRaw = it },
                                label = "Monto (COP)",
                                showQuickChips = false
                            )
                        }
                        OutlinedTextField(
                            value = dayRaw,
                            onValueChange = { dayRaw = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Día mes") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VaultConstants.EXPENSE_CATEGORIES.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeAccounts.forEach { acc ->
                            FilterChip(selected = selectedAccId == acc.id, onClick = { selectedAccId = acc.id }, label = { Text(acc.name) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showRecurringDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(
                            onClick = {
                                val amt = amountRaw.toLongOrNull() ?: 0L
                                val day = (dayRaw.toIntOrNull() ?: 1).coerceIn(1, 31)
                                if (name.isNotBlank() && amt > 0L) {
                                    onAddRecurring(
                                        RecurringExpenseEntity(
                                            name = name.trim(),
                                            amountCop = amt,
                                            category = category,
                                            accountId = selectedAccId,
                                            dayOfMonth = day
                                        )
                                    )
                                    showRecurringDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Guardar") }
                    }
                }
            }
        }
    }
}
