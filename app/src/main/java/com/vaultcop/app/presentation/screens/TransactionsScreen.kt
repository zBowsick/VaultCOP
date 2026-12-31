package com.vaultcop.app.presentation.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.BudgetEntity
import com.vaultcop.app.data.local.entity.RecurringExpenseEntity
import com.vaultcop.app.data.local.entity.SavingsGoalEntity
import com.vaultcop.app.data.local.entity.TransactionEntity
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.presentation.components.AccountDistributionBars
import com.vaultcop.app.presentation.components.CategoryDonutChart
import com.vaultcop.app.presentation.components.ChartSlice
import com.vaultcop.app.presentation.components.CurrencyText
import com.vaultcop.app.presentation.components.GlassCard
import com.vaultcop.app.presentation.components.MonthlyBarPoint
import com.vaultcop.app.presentation.components.MonthlyComparisonBarChart
import com.vaultcop.app.presentation.components.parseHexColor
import com.vaultcop.app.presentation.theme.LocalVaultColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class MovsSection(val label: String) {
    MOVEMENTS("Movimientos"),
    BUDGETS("Presupuestos"),
    GOALS("Metas y Fijos")
}

private enum class TxFilter(val label: String) {
    ALL("Todos"),
    EXPENSE("Gastos"),
    INCOME("Ingresos"),
    TRANSFER("Transferencias")
}

private enum class DateRangeFilter(val label: String) {
    ALL("Todo"),
    TODAY("Hoy"),
    WEEK("7 días"),
    MONTH("Este mes")
}

private enum class ChartMode(val label: String) {
    DONUT("Dona"),
    BARS("6 meses"),
    ACCOUNTS("Medios")
}

@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    budgets: List<BudgetEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    recurringExpenses: List<RecurringExpenseEntity>,
    monthlyIncomeCop: Long,
    monthlyExpenseCop: Long,
    hideBalances: Boolean,
    onAddTransaction: (isIncome: Boolean) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onUpsertBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onAddGoal: (SavingsGoalEntity) -> Unit,
    onContributeGoal: (SavingsGoalEntity, Long, Long?) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onAddRecurring: (RecurringExpenseEntity) -> Unit,
    onPayRecurring: (RecurringExpenseEntity, Long) -> Unit,
    onToggleRecurring: (RecurringExpenseEntity) -> Unit,
    onDeleteRecurring: (RecurringExpenseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale("es", "CO")) }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }

    var section by remember { mutableStateOf(MovsSection.MOVEMENTS) }
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(TxFilter.ALL) }
    var accountFilterLabel by remember { mutableStateOf("Todos") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var dateFilter by remember { mutableStateOf(DateRangeFilter.ALL) }
    var chartMode by remember { mutableStateOf(ChartMode.DONUT) }
    var detailTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val monthStartMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val monthTransactions = remember(transactions, monthStartMillis) {
        transactions.filter { it.timestamp >= monthStartMillis }
    }

    val donutSlices = remember(monthTransactions) {
        monthTransactions
            .filter { it.type.equals("EXPENSE", ignoreCase = true) || it.type.equals("TAX_4X1000", ignoreCase = true) }
            .groupBy { it.category.ifBlank { "General" } }
            .map { (cat, list) ->
                ChartSlice(cat, list.sumOf { it.amountCop }, Color(VaultConstants.colorForCategory(cat)))
            }
            .sortedByDescending { it.amountCop }
    }

    val monthlyBarPoints = remember(transactions) {
        val labelFmt = SimpleDateFormat("MMM", Locale("es", "CO"))
        (5 downTo 0).map { monthsAgo ->
            val start = Calendar.getInstance().apply {
                add(Calendar.MONTH, -monthsAgo)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = start.timeInMillis
            val endMs = (start.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
            val inMonth = transactions.filter { it.timestamp in startMs until endMs }
            MonthlyBarPoint(
                label = labelFmt.format(start.time).replaceFirstChar { it.uppercase() },
                incomeCop = inMonth.filter { it.type.equals("INCOME", ignoreCase = true) }.sumOf { it.amountCop },
                expenseCop = inMonth.filter {
                    it.type.equals("EXPENSE", ignoreCase = true) || it.type.equals("TAX_4X1000", ignoreCase = true)
                }.sumOf { it.amountCop }
            )
        }
    }

    val accountSlices = remember(monthTransactions, accountMap) {
        monthTransactions
            .filter { it.type.equals("EXPENSE", ignoreCase = true) || it.type.equals("TAX_4X1000", ignoreCase = true) }
            .groupBy { accountMap[it.accountId]?.name ?: "Otro" }
            .map { (name, list) ->
                val hex = accounts.firstOrNull { it.name == name }?.colorHex ?: "#94A3B8"
                ChartSlice(name, list.sumOf { it.amountCop }, parseHexColor(hex))
            }
            .sortedByDescending { it.amountCop }
    }

    val accountFilterOptions = remember { listOf("Todos", "Nequi", "Daviplata", "Efectivo", "Bancolombia", "Otro") }

    val filtered = remember(transactions, searchQuery, typeFilter, accountFilterLabel, categoryFilter, dateFilter, accountMap) {
        val now = System.currentTimeMillis()
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        transactions.filter { tx ->
            val typeOk = when (typeFilter) {
                TxFilter.ALL -> true
                TxFilter.EXPENSE -> tx.type.equals("EXPENSE", ignoreCase = true) || tx.type.equals("TAX_4X1000", ignoreCase = true)
                TxFilter.INCOME -> tx.type.equals("INCOME", ignoreCase = true)
                TxFilter.TRANSFER -> tx.type.equals("TRANSFER", ignoreCase = true)
            }
            val accName = accountMap[tx.accountId]?.name ?: "Otro"
            val accOk = when (accountFilterLabel) {
                "Todos" -> true
                "Otro" -> accName !in listOf("Nequi", "Daviplata", "Efectivo", "Bancolombia")
                else -> accName.equals(accountFilterLabel, ignoreCase = true)
            }
            val catOk = categoryFilter == null || tx.category.equals(categoryFilter, ignoreCase = true)
            val dateOk = when (dateFilter) {
                DateRangeFilter.ALL -> true
                DateRangeFilter.TODAY -> tx.timestamp >= startOfDay
                DateRangeFilter.WEEK -> tx.timestamp >= now - 7L * 86_400_000L
                DateRangeFilter.MONTH -> tx.timestamp >= monthStartMillis
            }
            val q = searchQuery.trim()
            val searchOk = q.isEmpty() ||
                tx.note.contains(q, ignoreCase = true) ||
                tx.category.contains(q, ignoreCase = true) ||
                tx.tags.contains(q, ignoreCase = true) ||
                accName.contains(q, ignoreCase = true)

            typeOk && accOk && catOk && dateOk && searchOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Movimientos y Reportes", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("Gráficas, presupuestos, metas y fijos", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Button(onClick = { onAddTransaction(false) }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Gasto")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MovsSection.entries.forEach { s ->
                    FilterChip(selected = section == s, onClick = { section = s }, label = { Text(s.label) })
                }
            }
        }

        when (section) {
            MovsSection.BUDGETS -> {
                item {
                    BudgetsBlock(
                        budgets = budgets,
                        monthTransactions = monthTransactions,
                        hideBalances = hideBalances,
                        onUpsertBudget = onUpsertBudget,
                        onDeleteBudget = onDeleteBudget
                    )
                }
            }
            MovsSection.GOALS -> {
                item {
                    GoalsAndRecurringBlock(
                        goals = savingsGoals,
                        recurringExpenses = recurringExpenses,
                        accounts = accounts,
                        hideBalances = hideBalances,
                        onAddGoal = onAddGoal,
                        onContributeGoal = onContributeGoal,
                        onDeleteGoal = onDeleteGoal,
                        onAddRecurring = onAddRecurring,
                        onPayRecurring = onPayRecurring,
                        onToggleRecurring = onToggleRecurring,
                        onDeleteRecurring = onDeleteRecurring
                    )
                }
            }
            MovsSection.MOVEMENTS -> {
                item {
                    GlassCard {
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
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChartMode.entries.forEach { m ->
                                FilterChip(selected = chartMode == m, onClick = { chartMode = m }, label = { Text(m.label) })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        when (chartMode) {
                            ChartMode.DONUT -> CategoryDonutChart(
                                slices = donutSlices,
                                selectedLabel = categoryFilter,
                                hideBalances = hideBalances,
                                onSelectSlice = { categoryFilter = it }
                            )
                            ChartMode.BARS -> MonthlyComparisonBarChart(
                                points = monthlyBarPoints,
                                hideBalances = hideBalances
                            )
                            ChartMode.ACCOUNTS -> AccountDistributionBars(
                                slices = accountSlices,
                                selectedAccount = accountFilterLabel.takeIf { it != "Todos" },
                                hideBalances = hideBalances,
                                onSelectAccount = { picked ->
                                    accountFilterLabel = when {
                                        picked == null -> "Todos"
                                        picked in accountFilterOptions -> picked
                                        else -> "Otro"
                                    }
                                }
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        label = { Text("Buscar por nota, categoría, etiqueta o medio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TxFilter.entries.forEach { entry ->
                                FilterChip(selected = typeFilter == entry, onClick = { typeFilter = entry }, label = { Text(entry.label) })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            accountFilterOptions.forEach { opt ->
                                FilterChip(selected = accountFilterLabel == opt, onClick = { accountFilterLabel = opt }, label = { Text(opt) })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DateRangeFilter.entries.forEach { df ->
                                FilterChip(selected = dateFilter == df, onClick = { dateFilter = df }, label = { Text(df.label) })
                            }
                            if (categoryFilter != null) {
                                FilterChip(
                                    selected = true,
                                    onClick = { categoryFilter = null },
                                    label = { Text("Cat: $categoryFilter ✕") }
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        GlassCard {
                            Text("No hay movimientos que coincidan con tus filtros.", color = colors.textSecondary)
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { tx ->
                        val isIncome = tx.type.equals("INCOME", ignoreCase = true)
                        val isTransfer = tx.type.equals("TRANSFER", ignoreCase = true)
                        val accent = when {
                            isIncome -> colors.incomeColor
                            isTransfer -> colors.primaryAccent
                            else -> colors.expenseColor
                        }
                        val srcName = accountMap[tx.accountId]?.name ?: "Otro"
                        val dstName = accountMap[tx.destinationAccountId]?.name
                        val medioText = if (isTransfer && dstName != null) "$srcName → $dstName" else srcName

                        GlassCard(modifier = Modifier.clickable { detailTx = tx }) {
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
                                        Text(
                                            text = tx.note.ifBlank { tx.category },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "$medioText · ${tx.category} · ${dateFormatter.format(Date(tx.timestamp))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                        if (tx.tags.isNotBlank() || tx.receiptUri != null) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (tx.tags.isNotBlank()) {
                                                    Text("#${tx.tags.replace(",", " #")}", style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
                                                }
                                                if (tx.receiptUri != null) {
                                                    Icon(Icons.Rounded.AttachFile, contentDescription = "Comprobante", tint = colors.primaryAccent, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CurrencyText(
                                        amountCop = when {
                                            isIncome -> tx.amountCop
                                            isTransfer -> tx.amountCop
                                            else -> -tx.amountCop
                                        },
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
    }

    detailTx?.let { tx ->
        val srcName = accountMap[tx.accountId]?.name ?: "Otro"
        val dstName = accountMap[tx.destinationAccountId]?.name
        Dialog(onDismissRequest = { detailTx = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.navBarBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Detalle del movimiento", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text("Nota: ${tx.note}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text("Categoría: ${tx.category}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Text(
                        if (dstName != null) "Transferencia: $srcName → $dstName" else "Medio de pago: $srcName",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    if (tx.tags.isNotBlank()) {
                        Text("Etiquetas: ${tx.tags}", style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
                    }
                    CurrencyText(tx.amountCop, hidden = hideBalances, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)

                    tx.receiptUri?.let { path ->
                        val bitmap = remember(path) {
                            runCatching {
                                val f = File(path)
                                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                            }.getOrNull()
                        }
                        if (bitmap != null) {
                            Text("Comprobante adjunto:", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Comprobante",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                detailTx = null
                                onDeleteTransaction(tx)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Eliminar")
                        }
                        Button(
                            onClick = {
                                detailTx = null
                                onEditTransaction(tx)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Editar")
                        }
                    }
                    OutlinedButton(onClick = { detailTx = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}
