package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "cached_repayments")
public class LocalRepaymentSchedule {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long loanId;
    private int installmentNumber;
    private String dueDate;
    private double principalDue;
    private double interestDue;
    private double totalDue;
    private double amountPaid;
    private String status; // UPCOMING, DUE, PAID, PARTIALLY_PAID, OVERDUE
    private String paidAt;

    public LocalRepaymentSchedule() {
    }

    public LocalRepaymentSchedule(long id, long loanId, int installmentNumber, String dueDate,
                                  double principalDue, double interestDue, double totalDue,
                                  double amountPaid, String status, String paidAt) {
        this.id = id;
        this.loanId = loanId;
        this.installmentNumber = installmentNumber;
        this.dueDate = dueDate;
        this.principalDue = principalDue;
        this.interestDue = interestDue;
        this.totalDue = totalDue;
        this.amountPaid = amountPaid;
        this.status = status;
        this.paidAt = paidAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getLoanId() { return loanId; }
    public void setLoanId(long loanId) { this.loanId = loanId; }

    public int getInstallmentNumber() { return installmentNumber; }
    public void setInstallmentNumber(int installmentNumber) { this.installmentNumber = installmentNumber; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    public double getPrincipalDue() { return principalDue; }
    public void setPrincipalDue(double principalDue) { this.principalDue = principalDue; }

    public double getInterestDue() { return interestDue; }
    public void setInterestDue(double interestDue) { this.interestDue = interestDue; }

    public double getTotalDue() { return totalDue; }
    public void setTotalDue(double totalDue) { this.totalDue = totalDue; }

    public double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(double amountPaid) { this.amountPaid = amountPaid; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaidAt() { return paidAt; }
    public void setPaidAt(String paidAt) { this.paidAt = paidAt; }
}
