package com.vaultcop.app.domain.usecase

import com.vaultcop.app.data.local.entity.LoanDirection
import com.vaultcop.app.data.local.entity.LoanEntity
import com.vaultcop.app.data.local.entity.LoanStatus
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil

enum class ThousandsSeparator(
    val groupingChar: Char,
    val label: String,
    val example: String
) {
    DOT('.', "Punto (Colombia)", "1.250.000"),
    COMMA(',', "Coma", "1,250,000")
}

data class LoanSummary(
    val remainingCop: Long,
    val nextInstallmentCop: Long,
    val status: LoanStatus,
    val daysToDue: Long
)

object LoanCalculatorUseCase {

    private val copLocale = Locale("es", "CO")

    fun formatCop(
        amountCop: Long,
        separator: ThousandsSeparator = ThousandsSeparator.DOT
    ): String {
        val symbols = DecimalFormatSymbols(copLocale).apply {
            groupingSeparator = separator.groupingChar
        }
        val formatter = DecimalFormat("#,##0", symbols).apply {
            isGroupingUsed = true
        }
        val formattedAbs = formatter.format(abs(amountCop))
        return if (amountCop < 0L) "-$ $formattedAbs" else "$ $formattedAbs"
    }

    fun calculateTotalToPay(principalCop: Long, interestRatePercent: Double): Long {
        val safePrincipal = principalCop.coerceAtLeast(0L)
        val safeRate = interestRatePercent.coerceAtLeast(0.0)
        return (safePrincipal + ceil(safePrincipal * safeRate / 100.0).toLong())
    }

    fun evaluateSummary(
        loan: LoanEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): LoanSummary {
        val remainingCop = (loan.totalToPayCop - loan.paidCop).coerceAtLeast(0L)
        val daysToDue = TimeUnit.MILLISECONDS.toDays(loan.dueDateEpochMillis - nowMillis)
        val status = when {
            remainingCop == 0L -> LoanStatus.PAID
            loan.dueDateEpochMillis < nowMillis -> LoanStatus.OVERDUE
            daysToDue <= 3L -> LoanStatus.DUE_SOON
            else -> LoanStatus.UP_TO_DATE
        }
        val installmentCount = loan.installmentCount.coerceAtLeast(1)
        val baseInstallment = ceil(loan.totalToPayCop.toDouble() / installmentCount).toLong().coerceAtLeast(1L)
        val nextInstallmentCop = if (remainingCop > 0L) minOf(baseInstallment, remainingCop) else 0L

        return LoanSummary(
            remainingCop = remainingCop,
            nextInstallmentCop = nextInstallmentCop,
            status = status,
            daysToDue = daysToDue
        )
    }

    fun buildWhatsAppReceipt(
        loan: LoanEntity,
        separator: ThousandsSeparator = ThousandsSeparator.DOT
    ): String {
        val summary = evaluateSummary(loan)
        val dateText = SimpleDateFormat("dd/MM/yyyy", copLocale).format(Date(loan.dueDateEpochMillis))
        val relationLabel = if (loan.direction == LoanDirection.LENT) "Préstamo otorgado" else "Deuda registrada"
        return buildString {
            appendLine("*VaultCOP · Resumen de préstamo*")
            appendLine("Persona: ${loan.personName}")
            appendLine("Tipo: $relationLabel")
            appendLine("Total: ${formatCop(loan.totalToPayCop, separator)}")
            appendLine("Abonado: ${formatCop(loan.paidCop, separator)}")
            appendLine("Saldo pendiente: ${formatCop(summary.remainingCop, separator)}")
            appendLine("Próxima cuota sugerida: ${formatCop(summary.nextInstallmentCop, separator)}")
            append("Vencimiento: $dateText")
        }
    }
}
