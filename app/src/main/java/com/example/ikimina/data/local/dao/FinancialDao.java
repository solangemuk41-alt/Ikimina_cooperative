package com.example.ikimina.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.ikimina.data.local.entity.LocalLoan;
import com.example.ikimina.data.local.entity.LocalNotification;
import com.example.ikimina.data.local.entity.LocalReceipt;
import com.example.ikimina.data.local.entity.LocalRepaymentSchedule;
import com.example.ikimina.data.local.entity.LocalSavings;
import com.example.ikimina.data.local.entity.LocalTransaction;
import com.example.ikimina.data.local.entity.LocalWithdrawal;

import java.util.List;

@Dao
public interface FinancialDao {

    // --- Savings ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertSavings(LocalSavings savings);

    @Query("SELECT * FROM local_savings WHERE userId = :userId LIMIT 1")
    LocalSavings getSavingsByUserId(long userId);

    @Query("SELECT COALESCE(SUM(confirmedBalance), 0) FROM local_savings")
    double getTotalPlatformSavings();

    @Query("SELECT * FROM local_savings WHERE userId = :userId LIMIT 1")
    LiveData<LocalSavings> getSavingsByUserIdLive(long userId);

    @Query("DELETE FROM local_savings")
    void clearAllSavings();

    // --- Transactions ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertTransaction(LocalTransaction transaction);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertTransactions(List<LocalTransaction> transactions);

    @Query("SELECT * FROM local_transactions WHERE userId = :userId ORDER BY id DESC")
    LiveData<List<LocalTransaction>> getTransactionsByUserIdLive(long userId);

    @Query("SELECT * FROM local_transactions WHERE userId = :userId ORDER BY id DESC LIMIT 10")
    List<LocalTransaction> getRecentTransactionsByUserId(long userId);

    @Query("SELECT * FROM local_transactions WHERE cooperativeId = :coopId ORDER BY id DESC")
    List<LocalTransaction> getTransactionsByCooperativeId(long coopId);

    @Query("SELECT * FROM local_transactions WHERE userId = :userId ORDER BY id DESC")
    List<LocalTransaction> getAllTransactionsByUserId(long userId);

    @Query("SELECT * FROM local_transactions ORDER BY id ASC")
    List<LocalTransaction> getAllTransactionsAsc();

    @Query("DELETE FROM local_transactions")
    void clearAllTransactions();

    // --- Loans ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertLoan(LocalLoan loan);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertLoans(List<LocalLoan> loans);

    @Query("SELECT * FROM local_loans WHERE userId = :userId ORDER BY id DESC")
    List<LocalLoan> getLoansByUserId(long userId);

    @Query("SELECT * FROM local_loans WHERE userId = :userId AND status IN ('ACTIVE', 'APPROVED', 'DISBURSED') AND outstandingBalance > 0 LIMIT 1")
    LocalLoan getActiveLoanByUserId(long userId);

    @Query("SELECT COALESCE(SUM(outstandingBalance), 0) FROM local_loans WHERE status = 'ACTIVE'")
    double getTotalPlatformLoans();

    @Query("SELECT * FROM local_loans WHERE cooperativeId = :coopId ORDER BY id DESC")
    List<LocalLoan> getLoansByCooperativeId(long coopId);

    @Query("SELECT * FROM local_loans WHERE cooperativeId = :coopId AND status IN ('SUBMITTED', 'UNDER_REVIEW') ORDER BY id DESC")
    List<LocalLoan> getPendingLoansByCooperativeId(long coopId);

    @Query("SELECT * FROM local_loans WHERE id = :loanId LIMIT 1")
    LocalLoan getLoanById(long loanId);

    @Update
    void updateLoan(LocalLoan loan);

    @Query("UPDATE local_loans SET status = :status WHERE id = :loanId")
    void updateLoanStatus(long loanId, String status);

    @Query("UPDATE local_loans SET outstandingBalance = :newBalance, amountRepaid = :newRepaid, status = :status WHERE id = :loanId")
    void recordLoanRepayment(long loanId, double newBalance, double newRepaid, String status);

    @Query("DELETE FROM local_loans")
    void clearAllLoans();

    // --- Withdrawals ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertWithdrawal(LocalWithdrawal withdrawal);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertWithdrawals(List<LocalWithdrawal> withdrawals);

    @Query("SELECT * FROM local_withdrawals WHERE userId = :userId ORDER BY id DESC")
    List<LocalWithdrawal> getWithdrawalsByUserId(long userId);

    @Query("SELECT * FROM local_withdrawals WHERE cooperativeId = :coopId ORDER BY id DESC")
    List<LocalWithdrawal> getWithdrawalsByCooperativeId(long coopId);

    @Query("SELECT * FROM local_withdrawals WHERE cooperativeId = :coopId AND status IN ('SUBMITTED', 'UNDER_REVIEW') ORDER BY id DESC")
    List<LocalWithdrawal> getPendingWithdrawalsByCooperativeId(long coopId);

    @Query("SELECT * FROM local_withdrawals WHERE id = :withdrawalId LIMIT 1")
    LocalWithdrawal getWithdrawalById(long withdrawalId);

    @Update
    void updateWithdrawal(LocalWithdrawal withdrawal);

    @Query("UPDATE local_withdrawals SET status = :status, decisionComment = :comment WHERE id = :withdrawalId")
    void updateWithdrawalStatus(long withdrawalId, String status, String comment);

    @Query("DELETE FROM local_withdrawals")
    void clearAllWithdrawals();

    // --- Receipts ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertReceipt(LocalReceipt receipt);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertReceipts(List<LocalReceipt> receipts);

    @Query("SELECT * FROM cached_receipts WHERE userId = :userId ORDER BY id DESC")
    List<LocalReceipt> getReceiptsByUserId(long userId);

    @Query("SELECT * FROM cached_receipts WHERE transactionReference = :txnRef LIMIT 1")
    LocalReceipt getReceiptByTxnRef(String txnRef);

    // --- Repayment Schedules ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertRepaymentSchedules(List<LocalRepaymentSchedule> schedules);

    @Query("SELECT * FROM cached_repayments WHERE loanId = :loanId ORDER BY installmentNumber ASC")
    List<LocalRepaymentSchedule> getRepaymentSchedulesByLoanId(long loanId);

    // --- Notifications ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertNotifications(List<LocalNotification> notifications);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertNotification(LocalNotification notification);

    @Query("SELECT * FROM cached_notifications WHERE userId = :userId ORDER BY id DESC")
    List<LocalNotification> getNotificationsByUserId(long userId);

    @Query("UPDATE cached_notifications SET isRead = 1 WHERE id = :notifId")
    void markNotificationAsRead(long notifId);
}
