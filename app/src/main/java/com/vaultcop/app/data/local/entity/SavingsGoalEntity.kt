package com.vaultcop.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetCop: Long,
    val savedCop: Long = 0L,
    val deadlineEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
