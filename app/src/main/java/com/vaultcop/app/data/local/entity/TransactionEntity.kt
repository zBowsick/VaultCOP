package com.vaultcop.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("accountId")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long?,
    val type: String, // INCOME, EXPENSE, TRANSFER, TAX_4X1000
    val amountCop: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = "",
    val category: String = "General",
    val destinationAccountId: Long? = null,
    val tags: String = "",
    val receiptUri: String? = null
)
