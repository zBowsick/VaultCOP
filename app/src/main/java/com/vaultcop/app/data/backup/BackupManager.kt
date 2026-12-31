package com.vaultcop.app.data.backup

import android.content.Context
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.BudgetEntity
import com.vaultcop.app.data.local.entity.CategoryEntity
import com.vaultcop.app.data.local.entity.LoanDirection
import com.vaultcop.app.data.local.entity.LoanEntity
import com.vaultcop.app.data.local.entity.LoanPaymentEntity
import com.vaultcop.app.data.local.entity.LoanStatus
import com.vaultcop.app.data.local.entity.LoanWithPayments
import com.vaultcop.app.data.local.entity.RecurringExpenseEntity
import com.vaultcop.app.data.local.entity.SavingsGoalEntity
import com.vaultcop.app.data.local.entity.TransactionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupSnapshot(
    val accounts: List<AccountEntity>,
    val transactions: List<TransactionEntity>,
    val loans: List<LoanEntity>,
    val loanPayments: List<LoanPaymentEntity>,
    val budgets: List<BudgetEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val recurringExpenses: List<RecurringExpenseEntity>,
    val categories: List<CategoryEntity> = emptyList()
)

class BackupManager(private val context: Context) {

    fun buildTransactionsCsv(
        transactions: List<TransactionEntity>,
        accountNames: Map<Long, String>
    ): String = buildString {
        appendLine("id;account;destinationAccount;type;category;amountCop;timestamp;tags;note")
        transactions.forEach { tx ->
            val cleanNote = tx.note.replace("\"", "\"\"")
            val cleanTags = tx.tags.replace("\"", "\"\"")
            val srcName = (accountNames[tx.accountId] ?: "").replace("\"", "\"\"")
            val dstName = (accountNames[tx.destinationAccountId] ?: "").replace("\"", "\"\"")
            appendLine(
                "${tx.id};\"$srcName\";\"$dstName\";${tx.type};\"${tx.category}\";${tx.amountCop};${tx.timestamp};\"$cleanTags\";\"$cleanNote\""
            )
        }
    }

    fun exportTransactionsCsv(
        transactions: List<TransactionEntity>,
        accountNames: Map<Long, String> = emptyMap()
    ): File {
        val dir = File(context.getExternalFilesDir(null), "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale("es", "CO")).format(Date())
        val file = File(dir, "vaultcop_movimientos_$stamp.csv")
        file.writeText(buildTransactionsCsv(transactions, accountNames), Charsets.UTF_8)
        return file
    }

    fun buildFullBackupJson(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        loans: List<LoanWithPayments>,
        budgets: List<BudgetEntity>,
        savingsGoals: List<SavingsGoalEntity>,
        recurringExpenses: List<RecurringExpenseEntity>,
        categories: List<CategoryEntity> = emptyList()
    ): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())

        val accountsArr = JSONArray()
        accounts.forEach { a ->
            accountsArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("balanceCop", a.balanceCop)
                    put("type", a.type)
                    put("createdAtEpochMillis", a.createdAtEpochMillis)
                    put("colorHex", a.colorHex)
                    put("isArchived", a.isArchived)
                    put("isTax4x1000Eligible", a.isTax4x1000Eligible)
                }
            )
        }

        val txArr = JSONArray()
        transactions.forEach { tx ->
            txArr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("accountId", tx.accountId ?: JSONObject.NULL)
                    put("destinationAccountId", tx.destinationAccountId ?: JSONObject.NULL)
                    put("type", tx.type)
                    put("category", tx.category)
                    put("amountCop", tx.amountCop)
                    put("timestamp", tx.timestamp)
                    put("note", tx.note)
                    put("tags", tx.tags)
                    put("receiptUri", tx.receiptUri ?: JSONObject.NULL)
                }
            )
        }

        val loansArr = JSONArray()
        val paymentsArr = JSONArray()
        loans.forEach { item ->
            val l = item.loan
            loansArr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("personName", l.personName)
                    put("direction", l.direction.name)
                    put("principalCop", l.principalCop)
                    put("interestRatePercent", l.interestRatePercent)
                    put("totalToPayCop", l.totalToPayCop)
                    put("paidCop", l.paidCop)
                    put("installmentCount", l.installmentCount)
                    put("dueDateEpochMillis", l.dueDateEpochMillis)
                    put("status", l.status.name)
                    put("notes", l.notes)
                    put("createdAtEpochMillis", l.createdAtEpochMillis)
                }
            )
            item.payments.forEach { p ->
                paymentsArr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("loanId", p.loanId)
                        put("accountId", p.accountId ?: JSONObject.NULL)
                        put("amountCop", p.amountCop)
                        put("paidAtEpochMillis", p.paidAtEpochMillis)
                        put("note", p.note)
                    }
                )
            }
        }

        val budgetsArr = JSONArray()
        budgets.forEach { b ->
            budgetsArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("category", b.category)
                    put("limitCop", b.limitCop)
                    put("rolloverEnabled", b.rolloverEnabled)
                    put("carryOverCop", b.carryOverCop)
                    put("lastResetMonthKey", b.lastResetMonthKey)
                }
            )
        }

        val goalsArr = JSONArray()
        savingsGoals.forEach { g ->
            goalsArr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetCop", g.targetCop)
                    put("savedCop", g.savedCop)
                    put("deadlineEpochMillis", g.deadlineEpochMillis ?: JSONObject.NULL)
                    put("createdAtEpochMillis", g.createdAtEpochMillis)
                }
            )
        }

        val recurringArr = JSONArray()
        recurringExpenses.forEach { r ->
            recurringArr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("amountCop", r.amountCop)
                    put("category", r.category)
                    put("accountId", r.accountId ?: JSONObject.NULL)
                    put("dayOfMonth", r.dayOfMonth)
                    put("isActive", r.isActive)
                    put("lastPaidMonthKey", r.lastPaidMonthKey)
                }
            )
        }

        val categoriesArr = JSONArray()
        categories.forEach { c ->
            categoriesArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type)
                    put("iconName", c.iconName)
                    put("colorHex", c.colorHex)
                    put("isArchived", c.isArchived)
                }
            )
        }

        return JSONObject()
            .put("app", "VaultCOP")
            .put("schemaVersion", 3)
            .put("exportedAt", stamp)
            .put("accounts", accountsArr)
            .put("transactions", txArr)
            .put("loans", loansArr)
            .put("loanPayments", paymentsArr)
            .put("budgets", budgetsArr)
            .put("savingsGoals", goalsArr)
            .put("recurringExpenses", recurringArr)
            .put("categories", categoriesArr)
            .toString(2)
    }

    fun exportLoansJson(loans: List<LoanWithPayments>): File {
        val dir = File(context.getExternalFilesDir(null), "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale("es", "CO")).format(Date())
        val file = File(dir, "vaultcop_backup_$stamp.json")
        file.writeText(
            buildFullBackupJson(emptyList(), emptyList(), loans, emptyList(), emptyList(), emptyList(), emptyList()),
            Charsets.UTF_8
        )
        return file
    }

    fun parseAndValidateBackupJson(jsonText: String): Result<BackupSnapshot> = runCatching {
        val root = JSONObject(jsonText)
        val appName = root.optString("app", "")
        require(appName == "VaultCOP" || root.has("loans") || root.has("accounts")) {
            "El archivo no corresponde a un respaldo válido de VaultCOP."
        }
        val schemaVersion = root.optInt("schemaVersion", 3)
        require(schemaVersion in 1..3) {
            "Versión de esquema no soportada: $schemaVersion"
        }

        val accounts = mutableListOf<AccountEntity>()
        val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
        for (i in 0 until accountsArr.length()) {
            val o = accountsArr.getJSONObject(i)
            val name = o.getString("name").trim()
            require(name.isNotEmpty()) { "Cuenta sin nombre en índice $i" }
            accounts.add(
                AccountEntity(
                    id = o.optLong("id", 0L),
                    name = name,
                    balanceCop = o.optLong("balanceCop", 0L),
                    type = o.optString("type", "CASH"),
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", System.currentTimeMillis()),
                    colorHex = o.optString("colorHex", "#38BDF8"),
                    isArchived = o.optBoolean("isArchived", false),
                    isTax4x1000Eligible = o.optBoolean("isTax4x1000Eligible", false)
                )
            )
        }
        val accountIds = accounts.map { it.id }.toSet()

        val transactions = mutableListOf<TransactionEntity>()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        val allowedTxTypes = setOf("INCOME", "EXPENSE", "TRANSFER", "TAX_4X1000")
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            val type = o.optString("type", "EXPENSE").uppercase(Locale.US)
            require(type in allowedTxTypes) { "Tipo de movimiento inválido: $type" }
            val amount = o.getLong("amountCop")
            require(amount >= 0L) { "Monto inválido en movimiento $i" }
            val rawAccountId = if (o.isNull("accountId")) null else o.optLong("accountId")
            val rawDestId = if (o.isNull("destinationAccountId")) null else o.optLong("destinationAccountId")
            transactions.add(
                TransactionEntity(
                    id = o.optLong("id", 0L),
                    accountId = rawAccountId?.takeIf { it in accountIds },
                    destinationAccountId = rawDestId?.takeIf { it in accountIds },
                    type = type,
                    category = o.optString("category", "General"),
                    amountCop = amount,
                    timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                    note = o.optString("note", ""),
                    tags = o.optString("tags", ""),
                    receiptUri = if (o.isNull("receiptUri")) null else o.optString("receiptUri")
                )
            )
        }

        val loans = mutableListOf<LoanEntity>()
        val loansArr = root.optJSONArray("loans") ?: JSONArray()
        for (i in 0 until loansArr.length()) {
            val o = loansArr.getJSONObject(i)
            val person = o.getString("personName").trim()
            require(person.isNotEmpty()) { "Préstamo sin persona en índice $i" }
            val dir = LoanDirection.valueOf(o.optString("direction", LoanDirection.LENT.name))
            val status = LoanStatus.valueOf(o.optString("status", LoanStatus.UP_TO_DATE.name))
            val total = o.optLong("totalToPayCop", 0L)
            val principal = o.optLong("principalCop", total)
            loans.add(
                LoanEntity(
                    id = o.optLong("id", 0L),
                    personName = person,
                    direction = dir,
                    principalCop = principal,
                    interestRatePercent = o.optDouble("interestRatePercent", 0.0),
                    totalToPayCop = total,
                    paidCop = o.optLong("paidCop", 0L),
                    installmentCount = o.optInt("installmentCount", 1).coerceAtLeast(1),
                    dueDateEpochMillis = o.optLong("dueDateEpochMillis", System.currentTimeMillis()),
                    status = status,
                    notes = o.optString("notes", ""),
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", System.currentTimeMillis())
                )
            )
        }
        val loanIds = loans.map { it.id }.toSet()

        val payments = mutableListOf<LoanPaymentEntity>()
        val paymentsArr = root.optJSONArray("loanPayments") ?: JSONArray()
        for (i in 0 until paymentsArr.length()) {
            val o = paymentsArr.getJSONObject(i)
            val loanId = o.getLong("loanId")
            if (loanId !in loanIds) continue
            val rawAcc = if (o.isNull("accountId")) null else o.optLong("accountId")
            payments.add(
                LoanPaymentEntity(
                    id = o.optLong("id", 0L),
                    loanId = loanId,
                    accountId = rawAcc?.takeIf { it in accountIds },
                    amountCop = o.getLong("amountCop").coerceAtLeast(0L),
                    paidAtEpochMillis = o.optLong("paidAtEpochMillis", System.currentTimeMillis()),
                    note = o.optString("note", "")
                )
            )
        }

        val budgets = mutableListOf<BudgetEntity>()
        val budgetsArr = root.optJSONArray("budgets") ?: JSONArray()
        for (i in 0 until budgetsArr.length()) {
            val o = budgetsArr.getJSONObject(i)
            budgets.add(
                BudgetEntity(
                    id = o.optLong("id", 0L),
                    category = o.getString("category"),
                    limitCop = o.getLong("limitCop").coerceAtLeast(0L),
                    rolloverEnabled = o.optBoolean("rolloverEnabled", false),
                    carryOverCop = o.optLong("carryOverCop", 0L),
                    lastResetMonthKey = o.optString("lastResetMonthKey", "")
                )
            )
        }

        val goals = mutableListOf<SavingsGoalEntity>()
        val goalsArr = root.optJSONArray("savingsGoals") ?: JSONArray()
        for (i in 0 until goalsArr.length()) {
            val o = goalsArr.getJSONObject(i)
            goals.add(
                SavingsGoalEntity(
                    id = o.optLong("id", 0L),
                    name = o.getString("name"),
                    targetCop = o.getLong("targetCop").coerceAtLeast(1L),
                    savedCop = o.optLong("savedCop", 0L).coerceAtLeast(0L),
                    deadlineEpochMillis = if (o.isNull("deadlineEpochMillis")) null else o.optLong("deadlineEpochMillis"),
                    createdAtEpochMillis = o.optLong("createdAtEpochMillis", System.currentTimeMillis())
                )
            )
        }

        val recurring = mutableListOf<RecurringExpenseEntity>()
        val recArr = root.optJSONArray("recurringExpenses") ?: JSONArray()
        for (i in 0 until recArr.length()) {
            val o = recArr.getJSONObject(i)
            val rawAcc = if (o.isNull("accountId")) null else o.optLong("accountId")
            recurring.add(
                RecurringExpenseEntity(
                    id = o.optLong("id", 0L),
                    name = o.getString("name"),
                    amountCop = o.getLong("amountCop").coerceAtLeast(1L),
                    category = o.optString("category", "Servicios"),
                    accountId = rawAcc?.takeIf { it in accountIds },
                    dayOfMonth = o.optInt("dayOfMonth", 1).coerceIn(1, 31),
                    isActive = o.optBoolean("isActive", true),
                    lastPaidMonthKey = o.optString("lastPaidMonthKey", "")
                )
            )
        }

        val categories = mutableListOf<CategoryEntity>()
        val catArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArr.length()) {
            val o = catArr.getJSONObject(i)
            val name = o.optString("name", "").trim()
            if (name.isEmpty()) continue
            categories.add(
                CategoryEntity(
                    id = o.optLong("id", 0L),
                    name = name,
                    type = o.optString("type", "EXPENSE"),
                    iconName = o.optString("iconName", "label"),
                    colorHex = o.optString("colorHex", "#94A3B8"),
                    isArchived = o.optBoolean("isArchived", false)
                )
            )
        }

        BackupSnapshot(
            accounts = accounts,
            transactions = transactions,
            loans = loans,
            loanPayments = payments,
            budgets = budgets,
            savingsGoals = goals,
            recurringExpenses = recurring,
            categories = categories
        )
    }

    fun exportJsonFile(jsonText: String): File {
        val dir = File(context.getExternalFilesDir(null), "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale("es", "CO")).format(Date())
        val file = File(dir, "vaultcop_respaldo_$stamp.json")
        file.writeText(jsonText, Charsets.UTF_8)
        return file
    }
}
