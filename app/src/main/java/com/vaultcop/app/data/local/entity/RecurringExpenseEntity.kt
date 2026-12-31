package com.vaultcop.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring_expenses")
data class RecurringExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountCop: Long,
    val category: String = "Servicios",
    val accountId: Long? = null,
    val dayOfMonth: Int = 1,
    val isActive: Boolean = true,
    val lastPaidMonthKey: String = ""
)
