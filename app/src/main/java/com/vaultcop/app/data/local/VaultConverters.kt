package com.vaultcop.app.data.local

import androidx.room.TypeConverter
import com.vaultcop.app.data.local.entity.LoanDirection
import com.vaultcop.app.data.local.entity.LoanStatus

class VaultConverters {
    @TypeConverter
    fun fromLoanDirection(value: LoanDirection): String = value.name

    @TypeConverter
    fun toLoanDirection(value: String): LoanDirection =
        runCatching { LoanDirection.valueOf(value) }.getOrDefault(LoanDirection.LENT)

    @TypeConverter
    fun fromLoanStatus(value: LoanStatus): String = value.name

    @TypeConverter
    fun toLoanStatus(value: String): LoanStatus =
        runCatching { LoanStatus.valueOf(value) }.getOrDefault(LoanStatus.UP_TO_DATE)
}
