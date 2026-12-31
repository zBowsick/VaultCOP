package com.vaultcop.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.vaultcop.app.data.local.entity.LoanEntity
import com.vaultcop.app.data.local.entity.LoanPaymentEntity
import com.vaultcop.app.data.local.entity.LoanWithPayments
import kotlinx.coroutines.flow.Flow

@Dao
interface LoanDao {
    @Transaction
    @Query("SELECT * FROM loans ORDER BY dueDateEpochMillis ASC")
    fun observeLoansWithPayments(): Flow<List<LoanWithPayments>>

    @Transaction
    @Query("SELECT * FROM loans ORDER BY dueDateEpochMillis ASC")
    suspend fun getAllLoansWithPayments(): List<LoanWithPayments>

    @Query("SELECT * FROM loans WHERE status != 'PAID' ORDER BY dueDateEpochMillis ASC")
    suspend fun getActiveLoans(): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :loanId")
    suspend fun getLoanById(loanId: Long): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: LoanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoans(loans: List<LoanEntity>)

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: LoanPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<LoanPaymentEntity>)

    @Query("DELETE FROM loan_payments")
    suspend fun deleteAllPayments()

    @Query("DELETE FROM loans")
    suspend fun deleteAllLoans()
}
