package com.vaultcop.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "GENERAL" o categoría específica
    val limitCop: Long,
    val rolloverEnabled: Boolean = false,
    val carryOverCop: Long = 0L,
    val lastResetMonthKey: String = ""
)
