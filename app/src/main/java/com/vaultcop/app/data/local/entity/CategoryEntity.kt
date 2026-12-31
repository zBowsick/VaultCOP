package com.vaultcop.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = "EXPENSE", // EXPENSE or INCOME
    val iconName: String = "label",
    val colorHex: String = "#94A3B8",
    val isArchived: Boolean = false
)
