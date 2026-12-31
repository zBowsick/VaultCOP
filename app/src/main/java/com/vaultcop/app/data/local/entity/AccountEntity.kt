package com.vaultcop.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val balanceCop: Long,
    val type: String = "CASH",
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val colorHex: String = "#38BDF8",
    val isArchived: Boolean = false,
    val isTax4x1000Eligible: Boolean = false
)
