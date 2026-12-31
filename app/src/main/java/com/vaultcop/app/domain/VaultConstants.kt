package com.vaultcop.app.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object VaultConstants {
    val EXPENSE_CATEGORIES = listOf(
        "Comida",
        "Mercado",
        "Transporte",
        "Servicios",
        "Hogar",
        "Salud",
        "Entretenimiento",
        "Educación",
        "Ropa",
        "Suscripciones",
        "General"
    )

    val INCOME_CATEGORIES = listOf(
        "Salario",
        "Ventas",
        "Freelance",
        "Inversión",
        "Reembolso",
        "General"
    )

    val ACCOUNT_COLORS = listOf(
        "#10B981", // Verde Efectivo
        "#A855F7", // Morado Nequi
        "#EF4444", // Rojo Daviplata
        "#FACC15", // Amarillo Bancolombia
        "#38BDF8", // Azul Tarjeta
        "#F97316", // Naranja
        "#EC4899"  // Rosa
    )

    val CATEGORY_COLORS = mapOf(
        "Comida" to 0xFFFB7185,
        "Mercado" to 0xFF34D399,
        "Transporte" to 0xFF38BDF8,
        "Servicios" to 0xFFFBBF24,
        "Hogar" to 0xFFA78BFA,
        "Salud" to 0xFF2DD4BF,
        "Entretenimiento" to 0xFFF472B6,
        "Educación" to 0xFF60A5FA,
        "Ropa" to 0xFFFB923C,
        "Suscripciones" to 0xFF818CF8,
        "Impuestos" to 0xFFE11D48,
        "Préstamos" to 0xFF0EA5E9,
        "Salario" to 0xFF22C55E,
        "Ventas" to 0xFF10B981,
        "Freelance" to 0xFF14B8A6,
        "General" to 0xFF94A3B8
    )

    fun colorForCategory(category: String): Long =
        CATEGORY_COLORS[category] ?: 0xFF64748B

    fun calculate4x1000(amountCop: Long): Long =
        if (amountCop <= 0L) 0L else (amountCop * 0.004).roundToLong()

    fun currentMonthKey(timestampMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestampMillis))
}
