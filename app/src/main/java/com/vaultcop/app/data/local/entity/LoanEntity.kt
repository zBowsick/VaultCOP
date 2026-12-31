package com.vaultcop.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LoanDirection {
    LENT,
    BORROWED
}

enum class LoanStatus {
    OVERDUE,
    DUE_SOON,
    UP_TO_DATE,
    PAID
}

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val direction: LoanDirection,
    val principalCop: Long,
    val interestRatePercent: Double = 0.0,
    val totalToPayCop: Long,
    val paidCop: Long = 0L,
    val installmentCount: Int = 1,
    val dueDateEpochMillis: Long,
    val status: LoanStatus = LoanStatus.UP_TO_DATE,
    val notes: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
