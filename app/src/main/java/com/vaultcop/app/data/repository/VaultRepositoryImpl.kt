package com.vaultcop.app.data.repository

import androidx.room.withTransaction
import com.vaultcop.app.data.backup.BackupSnapshot
import com.vaultcop.app.data.local.VaultDatabase
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.BudgetEntity
import com.vaultcop.app.data.local.entity.CategoryEntity
import com.vaultcop.app.data.local.entity.LoanDirection
import com.vaultcop.app.data.local.entity.LoanEntity
import com.vaultcop.app.data.local.entity.LoanPaymentEntity
import com.vaultcop.app.data.local.entity.LoanWithPayments
import com.vaultcop.app.data.local.entity.RecurringExpenseEntity
import com.vaultcop.app.data.local.entity.SavingsGoalEntity
import com.vaultcop.app.data.local.entity.TransactionEntity
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class VaultRepositoryImpl(private val database: VaultDatabase) {

    fun observeAccounts(): Flow<List<AccountEntity>> =
        database.accountDao().observeAll()

    fun observeActiveAccounts(): Flow<List<AccountEntity>> =
        database.accountDao().observeActive()

    fun observeTransactions(): Flow<List<TransactionEntity>> =
        database.transactionDao().observeAll()

    fun observeLoans(): Flow<List<LoanWithPayments>> =
        database.loanDao().observeLoansWithPayments()

    fun observeBudgets(): Flow<List<BudgetEntity>> =
        database.planningDao().observeBudgets()

    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>> =
        database.planningDao().observeSavingsGoals()

    fun observeRecurringExpenses(): Flow<List<RecurringExpenseEntity>> =
        database.planningDao().observeRecurringExpenses()

    fun observeCategories(): Flow<List<CategoryEntity>> =
        database.categoryDao().observeAll()

    suspend fun ensureDefaultCategories() {
        if (database.categoryDao().countAll() == 0) {
            val defaults = buildList {
                VaultConstants.EXPENSE_CATEGORIES.forEach { name ->
                    val hex = "#%06X".format(0xFFFFFF and VaultConstants.colorForCategory(name).toInt())
                    add(CategoryEntity(name = name, type = "EXPENSE", colorHex = hex))
                }
                VaultConstants.INCOME_CATEGORIES.forEach { name ->
                    val hex = "#%06X".format(0xFFFFFF and VaultConstants.colorForCategory(name).toInt())
                    add(CategoryEntity(name = name, type = "INCOME", colorHex = hex))
                }
            }
            database.categoryDao().insertAll(defaults)
        }
    }

    suspend fun addCategory(category: CategoryEntity): Long =
        database.categoryDao().insert(category)

    suspend fun updateCategory(category: CategoryEntity) =
        database.categoryDao().update(category)

    suspend fun setCategoryArchived(category: CategoryEntity, archived: Boolean) =
        database.categoryDao().update(category.copy(isArchived = archived))

    suspend fun deleteCategory(id: Long) =
        database.categoryDao().deleteById(id)

    suspend fun ensureDefaultAccounts() {
        val count = database.accountDao().countAll()
        if (count == 0) {
            val defaults = listOf(
                AccountEntity(name = "Efectivo", balanceCop = 0L, type = "CASH", colorHex = "#10B981", isTax4x1000Eligible = false),
                AccountEntity(name = "Nequi", balanceCop = 0L, type = "WALLET", colorHex = "#A855F7", isTax4x1000Eligible = true),
                AccountEntity(name = "Daviplata", balanceCop = 0L, type = "WALLET", colorHex = "#EF4444", isTax4x1000Eligible = true),
                AccountEntity(name = "Bancolombia", balanceCop = 0L, type = "BANK", colorHex = "#FACC15", isTax4x1000Eligible = true),
                AccountEntity(name = "Tarjeta", balanceCop = 0L, type = "CARD", colorHex = "#38BDF8", isTax4x1000Eligible = false)
            )
            database.accountDao().insertAll(defaults)
        }
    }

    suspend fun ensureDefaultAccount(): Long {
        ensureDefaultAccounts()
        return database.accountDao().getAll().firstOrNull { !it.isArchived }?.id ?: 1L
    }

    suspend fun addAccount(account: AccountEntity): Long =
        database.accountDao().insert(account)

    suspend fun updateAccount(account: AccountEntity) =
        database.accountDao().update(account)

    suspend fun setAccountArchived(account: AccountEntity, archived: Boolean) =
        database.accountDao().update(account.copy(isArchived = archived))

    suspend fun addTransaction(
        transaction: TransactionEntity,
        tax4x1000AmountCop: Long = 0L,
        recordTaxAsMovement: Boolean = true
    ): Long = database.withTransaction {
        val id = database.transactionDao().insert(transaction)
        val accountId = transaction.accountId
        if (accountId != null) {
            val isIncome = transaction.type.equals("INCOME", ignoreCase = true)
            val delta = if (isIncome) transaction.amountCop else -transaction.amountCop
            database.accountDao().adjustBalance(accountId, delta)

            if (!isIncome && tax4x1000AmountCop > 0L && recordTaxAsMovement) {
                database.accountDao().adjustBalance(accountId, -tax4x1000AmountCop)
                database.transactionDao().insert(
                    TransactionEntity(
                        accountId = accountId,
                        type = "TAX_4X1000",
                        category = "Impuestos",
                        amountCop = tax4x1000AmountCop,
                        timestamp = transaction.timestamp,
                        note = "4x1000 · ${transaction.note}",
                        tags = "4x1000,impuesto"
                    )
                )
            }
        }
        id
    }

    private suspend fun applyTransactionBalanceEffect(tx: TransactionEntity, direction: Long) {
        val accountId = tx.accountId
        when {
            tx.type.equals("TRANSFER", ignoreCase = true) -> {
                if (accountId != null) {
                    database.accountDao().adjustBalance(accountId, -tx.amountCop * direction)
                }
                val dstId = tx.destinationAccountId
                if (dstId != null) {
                    database.accountDao().adjustBalance(dstId, tx.amountCop * direction)
                }
            }
            tx.type.equals("INCOME", ignoreCase = true) -> {
                if (accountId != null) {
                    database.accountDao().adjustBalance(accountId, tx.amountCop * direction)
                }
            }
            else -> { // EXPENSE, TAX_4X1000
                if (accountId != null) {
                    database.accountDao().adjustBalance(accountId, -tx.amountCop * direction)
                }
            }
        }
    }

    suspend fun updateTransaction(oldTx: TransactionEntity, newTx: TransactionEntity) =
        database.withTransaction {
            val current = database.transactionDao().getById(oldTx.id) ?: oldTx
            applyTransactionBalanceEffect(current, direction = -1L)
            database.transactionDao().update(newTx.copy(id = current.id))
            applyTransactionBalanceEffect(newTx, direction = 1L)
        }

    suspend fun deleteTransaction(tx: TransactionEntity): TransactionEntity? =
        database.withTransaction {
            val snapshot = database.transactionDao().getById(tx.id) ?: return@withTransaction null
            applyTransactionBalanceEffect(snapshot, direction = -1L)
            database.transactionDao().deleteById(snapshot.id)
            snapshot
        }

    suspend fun restoreTransaction(snapshot: TransactionEntity): Long =
        database.withTransaction {
            val safeAccountId = snapshot.accountId?.takeIf { database.accountDao().getById(it) != null }
            val safeDestId = snapshot.destinationAccountId?.takeIf { database.accountDao().getById(it) != null }
            val existing = database.transactionDao().getById(snapshot.id)
            val toInsert = snapshot.copy(
                id = if (existing == null && snapshot.id > 0L) snapshot.id else 0L,
                accountId = safeAccountId,
                destinationAccountId = safeDestId
            )
            val restoredId = database.transactionDao().insert(toInsert)
            applyTransactionBalanceEffect(toInsert.copy(id = restoredId), direction = 1L)
            restoredId
        }

    suspend fun addTransfer(
        fromAccountId: Long,
        toAccountId: Long,
        amountCop: Long,
        note: String,
        tax4x1000AmountCop: Long = 0L,
        recordTaxAsMovement: Boolean = true
    ) {
        if (amountCop <= 0L || fromAccountId == toAccountId) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            database.accountDao().adjustBalance(fromAccountId, -amountCop)
            database.accountDao().adjustBalance(toAccountId, amountCop)
            database.transactionDao().insert(
                TransactionEntity(
                    accountId = fromAccountId,
                    destinationAccountId = toAccountId,
                    type = "TRANSFER",
                    category = "Transferencia",
                    amountCop = amountCop,
                    timestamp = now,
                    note = note.ifBlank { "Transferencia interna" },
                    tags = "transferencia"
                )
            )
            if (tax4x1000AmountCop > 0L && recordTaxAsMovement) {
                database.accountDao().adjustBalance(fromAccountId, -tax4x1000AmountCop)
                database.transactionDao().insert(
                    TransactionEntity(
                        accountId = fromAccountId,
                        type = "TAX_4X1000",
                        category = "Impuestos",
                        amountCop = tax4x1000AmountCop,
                        timestamp = now,
                        note = "4x1000 · Transferencia",
                        tags = "4x1000,impuesto"
                    )
                )
            }
        }
    }

    suspend fun addLoan(loan: LoanEntity): Long =
        database.loanDao().insertLoan(loan)

    suspend fun addLoanWithAccount(
        loan: LoanEntity,
        accountId: Long,
        applyToBalance: Boolean = false
    ): Long = database.withTransaction {
        val loanId = database.loanDao().insertLoan(loan)
        if (applyToBalance) {
            val isLent = loan.direction == LoanDirection.LENT
            val delta = if (isLent) -loan.principalCop else loan.principalCop
            database.accountDao().adjustBalance(accountId, delta)
            database.transactionDao().insert(
                TransactionEntity(
                    accountId = accountId,
                    type = if (isLent) "EXPENSE" else "INCOME",
                    category = "Préstamos",
                    amountCop = loan.principalCop,
                    timestamp = loan.createdAtEpochMillis,
                    note = if (isLent) "Préstamo a ${loan.personName}" else "Préstamo recibido de ${loan.personName}",
                    tags = "prestamo"
                )
            )
        }
        loanId
    }

    suspend fun registerLoanPayment(
        loanId: Long,
        accountId: Long?,
        amountCop: Long,
        note: String = "Abono de préstamo",
        tax4x1000AmountCop: Long = 0L,
        recordTaxAsMovement: Boolean = true
    ) {
        if (amountCop <= 0L) return

        database.withTransaction {
            val loan = database.loanDao().getLoanById(loanId) ?: return@withTransaction
            val remaining = (loan.totalToPayCop - loan.paidCop).coerceAtLeast(0L)
            if (remaining == 0L) return@withTransaction

            val effectiveAmount = minOf(amountCop, remaining)
            val now = System.currentTimeMillis()

            database.loanDao().insertPayment(
                LoanPaymentEntity(
                    loanId = loan.id,
                    accountId = accountId,
                    amountCop = effectiveAmount,
                    paidAtEpochMillis = now,
                    note = note
                )
            )

            val updatedPaid = loan.paidCop + effectiveAmount
            val updatedStatus = LoanCalculatorUseCase.evaluateSummary(
                loan = loan.copy(paidCop = updatedPaid),
                nowMillis = now
            ).status

            database.loanDao().updateLoan(
                loan.copy(
                    paidCop = updatedPaid,
                    status = updatedStatus
                )
            )

            if (accountId != null) {
                val isIncome = loan.direction == LoanDirection.LENT
                val delta = if (isIncome) effectiveAmount else -effectiveAmount
                database.accountDao().adjustBalance(accountId, delta)
                database.transactionDao().insert(
                    TransactionEntity(
                        accountId = accountId,
                        type = if (isIncome) "INCOME" else "EXPENSE",
                        category = "Préstamos",
                        amountCop = effectiveAmount,
                        timestamp = now,
                        note = "$note · ${loan.personName}",
                        tags = "abono,prestamo"
                    )
                )
                if (!isIncome && tax4x1000AmountCop > 0L && recordTaxAsMovement) {
                    database.accountDao().adjustBalance(accountId, -tax4x1000AmountCop)
                    database.transactionDao().insert(
                        TransactionEntity(
                            accountId = accountId,
                            type = "TAX_4X1000",
                            category = "Impuestos",
                            amountCop = tax4x1000AmountCop,
                            timestamp = now,
                            note = "4x1000 · Abono a ${loan.personName}",
                            tags = "4x1000,impuesto"
                        )
                    )
                }
            }
        }
    }

    // Budgets
    suspend fun upsertBudget(budget: BudgetEntity) {
        val currentMonth = VaultConstants.currentMonthKey()
        database.planningDao().upsertBudget(
            budget.copy(lastResetMonthKey = currentMonth)
        )
    }

    suspend fun deleteBudget(budget: BudgetEntity) =
        database.planningDao().deleteBudget(budget)

    suspend fun processMonthlyBudgetRollover() {
        val currentMonth = VaultConstants.currentMonthKey()
        val budgets = database.planningDao().getAllBudgets()
        val needsReset = budgets.filter { it.lastResetMonthKey.isNotEmpty() && it.lastResetMonthKey != currentMonth }
        if (needsReset.isEmpty()) return

        val prevCal = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val prevStart = prevCal.timeInMillis
        val curStart = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val prevExpenses = database.transactionDao().getAll().filter {
            it.timestamp in prevStart until curStart &&
                (it.type.equals("EXPENSE", ignoreCase = true) || it.type.equals("TAX_4X1000", ignoreCase = true))
        }

        database.withTransaction {
            needsReset.forEach { b ->
                val newCarry = if (b.rolloverEnabled) {
                    val spent = if (b.category == "GENERAL") {
                        prevExpenses.sumOf { it.amountCop }
                    } else {
                        prevExpenses.filter { it.category == b.category }.sumOf { it.amountCop }
                    }
                    (b.limitCop + b.carryOverCop - spent).coerceAtLeast(0L)
                } else {
                    0L
                }
                database.planningDao().upsertBudget(
                    b.copy(carryOverCop = newCarry, lastResetMonthKey = currentMonth)
                )
            }
        }
    }

    // Savings goals
    suspend fun addSavingsGoal(goal: SavingsGoalEntity): Long =
        database.planningDao().insertSavingsGoal(goal)

    suspend fun contributeToSavingsGoal(goal: SavingsGoalEntity, amountCop: Long, accountId: Long?) {
        if (amountCop <= 0L) return
        database.withTransaction {
            database.planningDao().updateSavingsGoal(
                goal.copy(savedCop = goal.savedCop + amountCop)
            )
            if (accountId != null) {
                database.accountDao().adjustBalance(accountId, -amountCop)
                database.transactionDao().insert(
                    TransactionEntity(
                        accountId = accountId,
                        type = "EXPENSE",
                        category = "Ahorro",
                        amountCop = amountCop,
                        note = "Meta: ${goal.name}",
                        tags = "ahorro,meta"
                    )
                )
            }
        }
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) =
        database.planningDao().deleteSavingsGoal(goal)

    // Recurring expenses
    suspend fun addRecurringExpense(expense: RecurringExpenseEntity): Long =
        database.planningDao().insertRecurringExpense(expense)

    suspend fun toggleRecurringExpense(expense: RecurringExpenseEntity) =
        database.planningDao().updateRecurringExpense(expense.copy(isActive = !expense.isActive))

    suspend fun deleteRecurringExpense(expense: RecurringExpenseEntity) =
        database.planningDao().deleteRecurringExpense(expense)

    suspend fun payRecurringExpense(expense: RecurringExpenseEntity, accountId: Long) {
        val currentMonth = VaultConstants.currentMonthKey()
        database.withTransaction {
            database.accountDao().adjustBalance(accountId, -expense.amountCop)
            database.transactionDao().insert(
                TransactionEntity(
                    accountId = accountId,
                    type = "EXPENSE",
                    category = expense.category,
                    amountCop = expense.amountCop,
                    note = "Pago fijo: ${expense.name}",
                    tags = "fijo,recurrente"
                )
            )
            database.planningDao().updateRecurringExpense(
                expense.copy(lastPaidMonthKey = currentMonth, accountId = accountId)
            )
        }
    }

    // Safe atomic restore from validated JSON backup
    suspend fun restoreFromBackup(snapshot: BackupSnapshot) {
        database.withTransaction {
            database.loanDao().deleteAllPayments()
            database.loanDao().deleteAllLoans()
            database.transactionDao().deleteAll()
            database.planningDao().deleteAllBudgets()
            database.planningDao().deleteAllSavingsGoals()
            database.planningDao().deleteAllRecurringExpenses()
            database.categoryDao().deleteAll()
            database.accountDao().deleteAll()

            if (snapshot.accounts.isNotEmpty()) {
                database.accountDao().insertAll(snapshot.accounts)
            } else {
                ensureDefaultAccounts()
            }
            if (snapshot.categories.isNotEmpty()) {
                database.categoryDao().insertAll(snapshot.categories)
            } else {
                ensureDefaultCategories()
            }
            if (snapshot.transactions.isNotEmpty()) {
                database.transactionDao().insertAll(snapshot.transactions)
            }
            if (snapshot.loans.isNotEmpty()) {
                database.loanDao().insertLoans(snapshot.loans)
            }
            if (snapshot.loanPayments.isNotEmpty()) {
                database.loanDao().insertPayments(snapshot.loanPayments)
            }
            if (snapshot.budgets.isNotEmpty()) {
                database.planningDao().insertBudgets(snapshot.budgets)
            }
            if (snapshot.savingsGoals.isNotEmpty()) {
                database.planningDao().insertSavingsGoals(snapshot.savingsGoals)
            }
            if (snapshot.recurringExpenses.isNotEmpty()) {
                database.planningDao().insertRecurringExpenses(snapshot.recurringExpenses)
            }
        }
    }
}
