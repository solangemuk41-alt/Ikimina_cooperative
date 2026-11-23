package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_loans")
public class LocalLoan {

    @PrimaryKey
    private long id;
    private String loanReference;
    private long cooperativeId;
    private long userId;
    private String memberName;
    private String memberNumber;
    private double principalAmount;
    private double interestRate;
    private double interestAmount;
    private double totalPayable;
    private double outstandingBalance;
    private double amountRepaid;
    private int termMonths;
    private double monthlyInstallment;
    private String purpose;
    private String status; // SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, ACTIVE, COMPLETED
    private String createdAt;
    private long lastUpdated;

    public LocalLoan(long id, String loanReference, long cooperativeId, long userId,
                     String memberName, String memberNumber, double principalAmount,
                     double interestRate, double interestAmount, double totalPayable,
                     double outstandingBalance, double amountRepaid, int termMonths,
                     double monthlyInstallment, String purpose, String status,
                     String createdAt, long lastUpdated) {
        this.id = id;
        this.loanReference = loanReference;
        this.cooperativeId = cooperativeId;
        this.userId = userId;
        this.memberName = memberName;
        this.memberNumber = memberNumber;
        this.principalAmount = principalAmount;
        this.interestRate = interestRate;
        this.interestAmount = interestAmount;
        this.totalPayable = totalPayable;
        this.outstandingBalance = outstandingBalance;
        this.amountRepaid = amountRepaid;
        this.termMonths = termMonths;
        this.monthlyInstallment = monthlyInstallment;
        this.purpose = purpose;
        this.status = status;
        this.createdAt = createdAt;
        this.lastUpdated = lastUpdated;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getLoanReference() { return loanReference; }
    public void setLoanReference(String loanReference) { this.loanReference = loanReference; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getMemberNumber() { return memberNumber; }
    public void setMemberNumber(String memberNumber) { this.memberNumber = memberNumber; }

    public double getPrincipalAmount() { return principalAmount; }
    public void setPrincipalAmount(double principalAmount) { this.principalAmount = principalAmount; }

    public double getInterestRate() { return interestRate; }
    public void setInterestRate(double interestRate) { this.interestRate = interestRate; }

    public double getInterestAmount() { return interestAmount; }
    public void setInterestAmount(double interestAmount) { this.interestAmount = interestAmount; }

    public double getTotalPayable() { return totalPayable; }
    public void setTotalPayable(double totalPayable) { this.totalPayable = totalPayable; }

    public double getOutstandingBalance() { return outstandingBalance; }
    public void setOutstandingBalance(double outstandingBalance) { this.outstandingBalance = outstandingBalance; }

    public double getAmountRepaid() { return amountRepaid; }
    public void setAmountRepaid(double amountRepaid) { this.amountRepaid = amountRepaid; }

    public int getTermMonths() { return termMonths; }
    public void setTermMonths(int termMonths) { this.termMonths = termMonths; }

    public double getMonthlyInstallment() { return monthlyInstallment; }
    public void setMonthlyInstallment(double monthlyInstallment) { this.monthlyInstallment = monthlyInstallment; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }
}
