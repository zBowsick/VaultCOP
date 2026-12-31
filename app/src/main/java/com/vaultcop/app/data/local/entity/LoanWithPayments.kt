package com.vaultcop.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class LoanWithPayments(
    @Embedded val loan: LoanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "loanId"
    )
    val payments: List<LoanPaymentEntity>
)
