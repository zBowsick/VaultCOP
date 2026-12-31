package com.vaultcop.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.vaultcop.app.data.backup.BackupSnapshot
import com.vaultcop.app.data.local.LockGracePeriod
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.CategoryEntity
import com.vaultcop.app.data.local.entity.LoanDirection
import com.vaultcop.app.data.local.entity.LoanEntity
import com.vaultcop.app.data.local.entity.TransactionEntity
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import com.vaultcop.app.domain.usecase.ThousandsSeparator
import com.vaultcop.app.presentation.components.AccountEditorDialog
import com.vaultcop.app.presentation.components.FloatingBottomBar
import com.vaultcop.app.presentation.components.QuickAddDialog
import com.vaultcop.app.presentation.components.QuickAddMode
import com.vaultcop.app.presentation.components.TransactionEditDialog
import com.vaultcop.app.presentation.components.VaultTab
import com.vaultcop.app.presentation.screens.DashboardScreen
import com.vaultcop.app.presentation.screens.LoansScreen
import com.vaultcop.app.presentation.screens.LockScreen
import com.vaultcop.app.presentation.screens.SettingsScreen
import com.vaultcop.app.presentation.screens.TransactionsScreen
import com.vaultcop.app.presentation.theme.LocalVaultColors
import com.vaultcop.app.presentation.theme.VaultCopTheme
import com.vaultcop.app.presentation.theme.VaultThemeStyle
import com.vaultcop.app.presentation.theme.paletteFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {

    private var skipNextLock = false
    private var lastStoppedAtMillis = 0L
    private var lockStateSetter: ((Boolean) -> Unit)? = null
    private var lockEnabledSnapshot = false
    private var graceMillisSnapshot = 0L

    override fun onStop() {
        super.onStop()
        lastStoppedAtMillis = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (skipNextLock) {
            skipNextLock = false
            return
        }
        if (lockEnabledSnapshot && lastStoppedAtMillis > 0L) {
            val elapsed = System.currentTimeMillis() - lastStoppedAtMillis
            if (elapsed >= graceMillisSnapshot) {
                lockStateSetter?.invoke(true)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as VaultCopApp

        setContent {
            val themeStyleKey by app.themePreferences.themeStyleKey.collectAsState(initial = VaultThemeStyle.BANCA_PRIVADA.name)
            val customThemes by app.themePreferences.customThemes.collectAsState(initial = emptyList())
            val deletedDefaults by app.themePreferences.deletedDefaults.collectAsState(initial = emptySet())

            val activePalette = remember(themeStyleKey, customThemes) {
                when {
                    themeStyleKey.startsWith("custom_") -> {
                        val cid = themeStyleKey.removePrefix("custom_")
                        customThemes.firstOrNull { it.id == cid }?.toPalette() ?: paletteFor(VaultThemeStyle.BANCA_PRIVADA)
                    }
                    else -> {
                        val style = runCatching { VaultThemeStyle.valueOf(themeStyleKey) }.getOrDefault(VaultThemeStyle.BANCA_PRIVADA)
                        paletteFor(style)
                    }
                }
            }

            val hideBalances by app.themePreferences.hideBalances.collectAsState(initial = false)
            val thousandsSeparator by app.themePreferences.thousandsSeparator.collectAsState(initial = ThousandsSeparator.DOT)
            val tax4x1000Enabled by app.themePreferences.tax4x1000Enabled.collectAsState(initial = false)
            val tax4x1000Record by app.themePreferences.tax4x1000RecordAsTransaction.collectAsState(initial = true)
            val appLockEnabled by app.themePreferences.appLockEnabled.collectAsState(initial = false)
            val biometricEnabled by app.themePreferences.biometricEnabled.collectAsState(initial = true)
            val lockGracePeriod by app.themePreferences.lockGracePeriod.collectAsState(initial = LockGracePeriod.IMMEDIATE)
            val pinHash by app.themePreferences.pinHash.collectAsState(initial = "")

            val accounts by app.repository.observeAccounts().collectAsState(initial = emptyList())
            val categories by app.repository.observeCategories().collectAsState(initial = emptyList())
            val transactions by app.repository.observeTransactions().collectAsState(initial = emptyList())
            val loans by app.repository.observeLoans().collectAsState(initial = emptyList())
            val budgets by app.repository.observeBudgets().collectAsState(initial = emptyList())
            val savingsGoals by app.repository.observeSavingsGoals().collectAsState(initial = emptyList())
            val recurringExpenses by app.repository.observeRecurringExpenses().collectAsState(initial = emptyList())

            var selectedTab by remember { mutableStateOf(VaultTab.DASHBOARD) }
            var quickAddMode by remember { mutableStateOf<QuickAddMode?>(null) }
            var showAccountEditor by remember { mutableStateOf(false) }
            var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
            var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
            var pendingImportSnapshot by remember { mutableStateOf<BackupSnapshot?>(null) }
            var isLocked by remember { mutableStateOf(false) }
            var lockCheckedOnce by remember { mutableStateOf(false) }

            // Sync lifecycle flags + FLAG_SECURE for multitask protection
            SideEffect {
                lockEnabledSnapshot = appLockEnabled
                graceMillisSnapshot = lockGracePeriod.millis
                lockStateSetter = { locked -> isLocked = locked }
                if (appLockEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Auto-trigger BiometricPrompt when locked and biometrics are enabled
            LaunchedEffect(isLocked, biometricEnabled) {
                if (isLocked && biometricEnabled) {
                    launchBiometricPrompt(silentIfUnavailable = true) { isLocked = false }
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val uiScope = rememberCoroutineScope()
            var pendingUndoSnapshot by remember { mutableStateOf<TransactionEntity?>(null) }
            var snackbarJob by remember { mutableStateOf<Job?>(null) }

            fun deleteTransactionWithUndo(tx: TransactionEntity) {
                snackbarJob?.cancel()
                snackbarHostState.currentSnackbarData?.dismiss()
                pendingUndoSnapshot = null

                val isLoanLinked = tx.category.equals("Préstamos", ignoreCase = true) ||
                    tx.tags.contains("prestamo", ignoreCase = true) ||
                    tx.tags.contains("abono", ignoreCase = true)

                snackbarJob = uiScope.launch {
                    val snapshot = app.repository.deleteTransaction(tx) ?: return@launch
                    pendingUndoSnapshot = snapshot
                    val amountText = LoanCalculatorUseCase.formatCop(snapshot.amountCop, thousandsSeparator)
                    val label = snapshot.note.ifBlank { snapshot.category }
                    val msg = if (isLoanLinked) {
                        "Eliminado (abono préstamo): $label ($amountText)"
                    } else {
                        "Eliminado: $label ($amountText)"
                    }
                    try {
                        val result = snackbarHostState.showSnackbar(
                            message = msg,
                            actionLabel = "Deshacer",
                            withDismissAction = true,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            app.repository.restoreTransaction(snapshot)
                        }
                    } finally {
                        if (pendingUndoSnapshot?.id == snapshot.id) {
                            pendingUndoSnapshot = null
                        }
                    }
                }
            }

            LaunchedEffect(Unit) {
                app.repository.ensureDefaultAccounts()
                app.repository.ensureDefaultCategories()
                app.repository.processMonthlyBudgetRollover()
                val shouldLock = app.themePreferences.appLockEnabled.first()
                if (!lockCheckedOnce) {
                    isLocked = shouldLock
                    lockCheckedOnce = true
                }
            }

            // SAF Export JSON with fallback
            val exportJsonLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                val json = app.backupManager.buildFullBackupJson(
                    accounts, transactions, loans, budgets, savingsGoals, recurringExpenses, categories
                )
                if (uri != null) {
                    val success = runCatching {
                        contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                    if (success) {
                        Toast.makeText(this@MainActivity, "Respaldo JSON exportado", Toast.LENGTH_SHORT).show()
                        return@rememberLauncherForActivityResult
                    }
                }
                val file = app.backupManager.exportJsonFile(json)
                Toast.makeText(this@MainActivity, "Guardado en: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }

            // SAF Export CSV with fallback
            val exportCsvLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/csv")
            ) { uri ->
                val accNames = accounts.associate { it.id to it.name }
                val csv = app.backupManager.buildTransactionsCsv(transactions, accNames)
                if (uri != null) {
                    val success = runCatching {
                        contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                    if (success) {
                        Toast.makeText(this@MainActivity, "Movimientos CSV exportados (;)", Toast.LENGTH_SHORT).show()
                        return@rememberLauncherForActivityResult
                    }
                }
                val file = app.backupManager.exportTransactionsCsv(transactions, accNames)
                Toast.makeText(this@MainActivity, "Guardado en: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }

            // SAF Import JSON
            val importJsonLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    val text = runCatching {
                        contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        }
                    }.getOrNull()
                    if (text.isNullOrBlank()) {
                        Toast.makeText(this@MainActivity, "Archivo vacío o ilegible", Toast.LENGTH_SHORT).show()
                        return@rememberLauncherForActivityResult
                    }
                    app.backupManager.parseAndValidateBackupJson(text)
                        .onSuccess { snapshot -> pendingImportSnapshot = snapshot }
                        .onFailure { err ->
                            Toast.makeText(this@MainActivity, "Respaldo inválido: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                        }
                }
            }

            val monthStartMillis = remember {
                Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }

            val monthlyIncomeCop = remember(transactions, monthStartMillis) {
                transactions
                    .filter { it.timestamp >= monthStartMillis && it.type.equals("INCOME", ignoreCase = true) }
                    .sumOf { it.amountCop }
            }
            val monthlyExpenseCop = remember(transactions, monthStartMillis) {
                transactions
                    .filter {
                        it.timestamp >= monthStartMillis &&
                            (it.type.equals("EXPENSE", ignoreCase = true) || it.type.equals("TAX_4X1000", ignoreCase = true))
                    }
                    .sumOf { it.amountCop }
            }

            VaultCopTheme(
                palette = activePalette,
                thousandsSeparator = thousandsSeparator
            ) {
                if (isLocked) {
                    LockScreen(
                        storedPinHash = pinHash,
                        biometricEnabled = biometricEnabled,
                        onRequestBiometric = {
                            launchBiometricPrompt(silentIfUnavailable = false) { isLocked = false }
                        },
                        onUnlocked = { isLocked = false }
                    )
                    return@VaultCopTheme
                }

                val colors = LocalVaultColors.current
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .padding(bottom = 86.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = colors.navBarBackground,
                                contentColor = colors.textPrimary,
                                actionColor = colors.primaryAccent,
                                dismissActionContentColor = colors.textSecondary
                            )
                        }
                    },
                    bottomBar = {
                        FloatingBottomBar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            onQuickAdd = { quickAddMode = QuickAddMode.EXPENSE }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.backgroundBrush)
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        val totalBalance = accounts.filter { !it.isArchived }.sumOf { it.balanceCop }
                        val lentTotal = loans.filter { it.loan.direction == LoanDirection.LENT }
                            .sumOf { LoanCalculatorUseCase.evaluateSummary(it.loan).remainingCop }
                        val borrowedTotal = loans.filter { it.loan.direction == LoanDirection.BORROWED }
                            .sumOf { LoanCalculatorUseCase.evaluateSummary(it.loan).remainingCop }
                        val currentMonthKey = remember { VaultConstants.currentMonthKey() }
                        val monthTransactions = remember(transactions, currentMonthKey) {
                            transactions.filter { VaultConstants.currentMonthKey(it.timestamp) == currentMonthKey }
                        }

                        when (selectedTab) {
                            VaultTab.DASHBOARD -> DashboardScreen(
                                accounts = accounts,
                                totalBalanceCop = totalBalance,
                                monthlyIncomeCop = monthlyIncomeCop,
                                monthlyExpenseCop = monthlyExpenseCop,
                                lentTotalCop = lentTotal,
                                borrowedTotalCop = borrowedTotal,
                                upcomingRecurring = recurringExpenses,
                                recentTransactions = transactions,
                                budgets = budgets,
                                monthTransactions = monthTransactions,
                                hideBalances = hideBalances,
                                onToggleHide = {
                                    lifecycleScope.launch { app.themePreferences.setHideBalances(!hideBalances) }
                                },
                                onQuickExpense = { quickAddMode = QuickAddMode.EXPENSE },
                                onQuickIncome = { quickAddMode = QuickAddMode.INCOME },
                                onQuickTransfer = { quickAddMode = QuickAddMode.TRANSFER },
                                onQuickLoan = { quickAddMode = QuickAddMode.LOAN },
                                onAddAccount = {
                                    editingAccount = null
                                    showAccountEditor = true
                                },
                                onEditAccount = { acc ->
                                    editingAccount = acc
                                    showAccountEditor = true
                                },
                                onPayRecurring = { item, accId ->
                                    lifecycleScope.launch {
                                        app.repository.payRecurringExpense(item, accId)
                                        Toast.makeText(this@MainActivity, "Pago fijo registrado: ${item.name}", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onEditTransaction = { tx -> editingTransaction = tx },
                                onDeleteTransaction = { tx -> deleteTransactionWithUndo(tx) },
                                onSeeAllTransactions = { selectedTab = VaultTab.REPORTS }
                            )
                            VaultTab.LOANS -> LoansScreen(
                                loans = loans,
                                accounts = accounts,
                                tax4x1000Enabled = tax4x1000Enabled,
                                defaultRecordTax = tax4x1000Record,
                                hideBalances = hideBalances,
                                onQuickPayment = { loanId, accId, amount, note, taxAmt, recTax ->
                                    lifecycleScope.launch {
                                        app.repository.registerLoanPayment(loanId, accId, amount, note, taxAmt, recTax)
                                        Toast.makeText(this@MainActivity, "Abono registrado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onAddLoan = { quickAddMode = QuickAddMode.LOAN }
                            )
                            VaultTab.REPORTS -> TransactionsScreen(
                                transactions = transactions,
                                accounts = accounts,
                                budgets = budgets,
                                savingsGoals = savingsGoals,
                                recurringExpenses = recurringExpenses,
                                monthlyIncomeCop = monthlyIncomeCop,
                                monthlyExpenseCop = monthlyExpenseCop,
                                hideBalances = hideBalances,
                                onAddTransaction = { isInc ->
                                    quickAddMode = if (isInc) QuickAddMode.INCOME else QuickAddMode.EXPENSE
                                },
                                onEditTransaction = { tx -> editingTransaction = tx },
                                onDeleteTransaction = { tx -> deleteTransactionWithUndo(tx) },
                                onUpsertBudget = { b ->
                                    lifecycleScope.launch {
                                        app.repository.upsertBudget(b)
                                        Toast.makeText(this@MainActivity, "Presupuesto guardado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDeleteBudget = { b -> lifecycleScope.launch { app.repository.deleteBudget(b) } },
                                onAddGoal = { g ->
                                    lifecycleScope.launch {
                                        app.repository.addSavingsGoal(g)
                                        Toast.makeText(this@MainActivity, "Meta creada", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onContributeGoal = { g, amt, accId ->
                                    lifecycleScope.launch {
                                        app.repository.contributeToSavingsGoal(g, amt, accId)
                                        Toast.makeText(this@MainActivity, "Abono a meta registrado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDeleteGoal = { g -> lifecycleScope.launch { app.repository.deleteSavingsGoal(g) } },
                                onAddRecurring = { r ->
                                    lifecycleScope.launch {
                                        app.repository.addRecurringExpense(r)
                                        Toast.makeText(this@MainActivity, "Gasto fijo guardado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onPayRecurring = { r, accId ->
                                    lifecycleScope.launch {
                                        app.repository.payRecurringExpense(r, accId)
                                        Toast.makeText(this@MainActivity, "Pago fijo registrado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onToggleRecurring = { r -> lifecycleScope.launch { app.repository.toggleRecurringExpense(r) } },
                                onDeleteRecurring = { r -> lifecycleScope.launch { app.repository.deleteRecurringExpense(r) } }
                            )
                            VaultTab.SETTINGS -> SettingsScreen(
                                currentThemeName = themeStyleKey,
                                customThemes = customThemes,
                                deletedDefaults = deletedDefaults,
                                thousandsSeparator = thousandsSeparator,
                                accounts = accounts,
                                categories = categories,
                                tax4x1000Enabled = tax4x1000Enabled,
                                tax4x1000RecordAsTx = tax4x1000Record,
                                appLockEnabled = appLockEnabled,
                                biometricEnabled = biometricEnabled,
                                lockGracePeriod = lockGracePeriod,
                                hasPinConfigured = pinHash.isNotBlank(),
                                onSelectDefaultTheme = { style ->
                                    lifecycleScope.launch { app.themePreferences.setThemeStyle(style.name) }
                                },
                                onSelectCustomTheme = { custom ->
                                    lifecycleScope.launch { app.themePreferences.setThemeStyle("custom_${custom.id}") }
                                },
                                onSaveCustomTheme = { custom ->
                                    lifecycleScope.launch { app.themePreferences.saveCustomTheme(custom) }
                                },
                                onDeleteCustomTheme = { id ->
                                    lifecycleScope.launch { app.themePreferences.deleteCustomTheme(id) }
                                },
                                onHideDefaultStyle = { style ->
                                    lifecycleScope.launch { app.themePreferences.hideDefaultStyle(style) }
                                },
                                onSelectThousandsSeparator = { sep ->
                                    lifecycleScope.launch { app.themePreferences.setThousandsSeparator(sep) }
                                },
                                onToggleTax4x1000 = { enabled ->
                                    lifecycleScope.launch { app.themePreferences.setTax4x1000Enabled(enabled) }
                                },
                                onToggleTaxRecordAsTx = { rec ->
                                    lifecycleScope.launch { app.themePreferences.setTax4x1000RecordAsTransaction(rec) }
                                },
                                onToggleAppLock = { enabled ->
                                    lifecycleScope.launch { app.themePreferences.setAppLockEnabled(enabled) }
                                },
                                onToggleBiometric = { enabled ->
                                    lifecycleScope.launch { app.themePreferences.setBiometricEnabled(enabled) }
                                },
                                onSelectLockGrace = { grace ->
                                    lifecycleScope.launch { app.themePreferences.setLockGracePeriod(grace) }
                                },
                                onSetPin = { newPin ->
                                    lifecycleScope.launch {
                                        app.themePreferences.setPin(newPin)
                                        Toast.makeText(this@MainActivity, "PIN guardado", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onAddCategory = { name, type, colorHex ->
                                    lifecycleScope.launch {
                                        app.repository.addCategory(CategoryEntity(name = name, type = type, colorHex = colorHex))
                                        Toast.makeText(this@MainActivity, "Categoría creada", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onToggleArchiveCategory = { cat ->
                                    lifecycleScope.launch { app.repository.setCategoryArchived(cat, !cat.isArchived) }
                                },
                                onDeleteCategory = { cat ->
                                    lifecycleScope.launch { app.repository.deleteCategory(cat.id) }
                                },
                                onAddAccount = {
                                    editingAccount = null
                                    showAccountEditor = true
                                },
                                onEditAccount = { acc ->
                                    editingAccount = acc
                                    showAccountEditor = true
                                },
                                onToggleArchiveAccount = { acc ->
                                    lifecycleScope.launch { app.repository.setAccountArchived(acc, !acc.isArchived) }
                                },
                                onExportJson = {
                                    skipNextLock = true
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale("es", "CO")).format(Date())
                                    exportJsonLauncher.launch("vaultcop_respaldo_$stamp.json")
                                },
                                onExportCsv = {
                                    skipNextLock = true
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale("es", "CO")).format(Date())
                                    exportCsvLauncher.launch("vaultcop_movimientos_$stamp.csv")
                                },
                                onImportJson = {
                                    skipNextLock = true
                                    importJsonLauncher.launch(arrayOf("*/*"))
                                },
                                onShareSummary = {
                                    skipNextLock = true
                                    val summary = buildString {
                                        appendLine("*Resumen VaultCOP*")
                                        appendLine("Balance total: ${LoanCalculatorUseCase.formatCop(totalBalance, thousandsSeparator)}")
                                        appendLine("Ingresos mes: ${LoanCalculatorUseCase.formatCop(monthlyIncomeCop, thousandsSeparator)}")
                                        appendLine("Gastos mes: ${LoanCalculatorUseCase.formatCop(monthlyExpenseCop, thousandsSeparator)}")
                                        appendLine("Me deben: ${LoanCalculatorUseCase.formatCop(lentTotal, thousandsSeparator)}")
                                        append("Debo: ${LoanCalculatorUseCase.formatCop(borrowedTotal, thousandsSeparator)}")
                                    }
                                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, summary)
                                    }, "Compartir resumen VaultCOP"))
                                },
                                onResetToDefault = {
                                    lifecycleScope.launch {
                                        val prevTheme = app.themePreferences.themeStyleKey.first()
                                        val prevSep = app.themePreferences.thousandsSeparator.first()
                                        app.themePreferences.restoreAllThemes()
                                        app.themePreferences.setThousandsSeparator(ThousandsSeparator.DOT)
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Configuración restablecida por defecto",
                                            actionLabel = "Deshacer",
                                            withDismissAction = true,
                                            duration = SnackbarDuration.Long
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            app.themePreferences.setThemeStyle(prevTheme)
                                            app.themePreferences.setThousandsSeparator(prevSep)
                                        }
                                    }
                                },
                                onRestoreAllThemes = {
                                    lifecycleScope.launch {
                                        app.themePreferences.restoreAllThemes()
                                        Toast.makeText(this@MainActivity, "Todos los temas restaurados a fábrica", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }

                    // JSON Import confirmation preview dialog
                    pendingImportSnapshot?.let { snap ->
                        Dialog(onDismissRequest = { pendingImportSnapshot = null }) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = colors.navBarBackground,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Confirmar importación JSON", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(
                                        text = "Cuentas: ${snap.accounts.size} · Transacciones: ${snap.transactions.size} · Préstamos: ${snap.loans.size}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { pendingImportSnapshot = null }, modifier = Modifier.weight(1f)) {
                                            Text("Cancelar")
                                        }
                                        Button(
                                            onClick = {
                                                lifecycleScope.launch {
                                                    app.repository.restoreFromBackup(snap)
                                                    pendingImportSnapshot = null
                                                    Toast.makeText(this@MainActivity, "Respaldo restaurado con éxito", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Restaurar")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Account Editor Dialog
                    if (showAccountEditor) {
                        AccountEditorDialog(
                            initial = editingAccount,
                            onDismiss = { showAccountEditor = false },
                            onSave = { acc ->
                                lifecycleScope.launch {
                                    if (acc.id == 0L) {
                                        app.repository.addAccount(acc)
                                    } else {
                                        app.repository.updateAccount(acc)
                                    }
                                    showAccountEditor = false
                                    Toast.makeText(this@MainActivity, "Cuenta guardada", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    // Transaction Edit Dialog
                    editingTransaction?.let { tx ->
                        TransactionEditDialog(
                            transaction = tx,
                            accounts = accounts,
                            categories = categories,
                            onExternalPickerLaunching = { skipNextLock = true },
                            onAddCategory = { name, type, colorHex ->
                                lifecycleScope.launch {
                                    app.repository.addCategory(CategoryEntity(name = name, type = type, colorHex = colorHex))
                                }
                            },
                            onDismiss = { editingTransaction = null },
                            onSave = { oldTx, newTx ->
                                lifecycleScope.launch {
                                    app.repository.updateTransaction(oldTx, newTx)
                                    editingTransaction = null
                                    Toast.makeText(this@MainActivity, "Movimiento actualizado", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    // Quick Add Dialog
                    quickAddMode?.let { mode ->
                        QuickAddDialog(
                            initialMode = mode,
                            accounts = accounts,
                            categories = categories,
                            tax4x1000Enabled = tax4x1000Enabled,
                            defaultRecordTax = tax4x1000Record,
                            onExternalPickerLaunching = { skipNextLock = true },
                            onAddCategory = { name, type, colorHex ->
                                lifecycleScope.launch {
                                    app.repository.addCategory(CategoryEntity(name = name, type = type, colorHex = colorHex))
                                }
                            },
                            onDismiss = { quickAddMode = null },
                            onSaveTransaction = { type, accId, category, amountCop, note, tags, receiptUri, taxAmt, recTax ->
                                lifecycleScope.launch {
                                    app.repository.addTransaction(
                                        transaction = TransactionEntity(
                                            accountId = accId,
                                            type = type,
                                            category = category,
                                            amountCop = amountCop,
                                            note = note,
                                            tags = tags,
                                            receiptUri = receiptUri
                                        ),
                                        tax4x1000AmountCop = taxAmt,
                                        recordTaxAsMovement = recTax
                                    )
                                    quickAddMode = null
                                    Toast.makeText(
                                        this@MainActivity,
                                        if (type == "INCOME") "Ingreso guardado" else "Gasto guardado",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onSaveTransfer = { fromId, toId, amountCop, note, taxAmt, recTax ->
                                lifecycleScope.launch {
                                    app.repository.addTransfer(fromId, toId, amountCop, note, taxAmt, recTax)
                                    quickAddMode = null
                                    Toast.makeText(this@MainActivity, "Transferencia realizada", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onSaveLoan = { personName, direction, accId, principalCop, interestRatePercent, installmentCount, dueDateEpochMillis, notes, applyToBalance ->
                                lifecycleScope.launch {
                                    val totalToPay = LoanCalculatorUseCase.calculateTotalToPay(principalCop, interestRatePercent)
                                    val tempLoan = LoanEntity(
                                        personName = personName,
                                        direction = direction,
                                        principalCop = principalCop,
                                        interestRatePercent = interestRatePercent,
                                        totalToPayCop = totalToPay,
                                        installmentCount = installmentCount,
                                        dueDateEpochMillis = dueDateEpochMillis,
                                        notes = notes
                                    )
                                    val status = LoanCalculatorUseCase.evaluateSummary(tempLoan).status
                                    app.repository.addLoanWithAccount(tempLoan.copy(status = status), accId, applyToBalance)
                                    quickAddMode = null
                                    selectedTab = VaultTab.LOANS
                                    Toast.makeText(this@MainActivity, "Préstamo guardado", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun launchBiometricPrompt(silentIfUnavailable: Boolean, onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val canAuth = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            if (!silentIfUnavailable) {
                Toast.makeText(this, "Biometría no disponible en este dispositivo. Usa tu PIN.", Toast.LENGTH_SHORT).show()
            }
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON && errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                        Toast.makeText(this@MainActivity, "Usa tu PIN para desbloquear", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Desbloquear VaultCOP")
            .setSubtitle("Confirma tu huella o rostro")
            .setNegativeButtonText("Usar PIN")
            .build()
        prompt.authenticate(info)
    }
}
