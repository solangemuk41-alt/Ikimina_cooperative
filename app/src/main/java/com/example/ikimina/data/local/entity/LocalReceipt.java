package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "cached_receipts")
public class LocalReceipt {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String receiptNumber;
    private String transactionReference;
    private long cooperativeId;
    private long userId;
    private double amount;
    private String type;
    private String payerName;
    private String payerMemberNumber;
    private String sha256Hash;
    private String qrCodeData;
    private String issuedAt;

    public LocalReceipt() {
    }

    public LocalReceipt(long id, String receiptNumber, String transactionReference, long cooperativeId,
                        long userId, double amount, String type, String payerName,
                        String payerMemberNumber, String sha256Hash, String qrCodeData, String issuedAt) {
        this.id = id;
        this.receiptNumber = receiptNumber;
        this.transactionReference = transactionReference;
        this.cooperativeId = cooperativeId;
        this.userId = userId;
        this.amount = amount;
        this.type = type;
        this.payerName = payerName;
        this.payerMemberNumber = payerMemberNumber;
        this.sha256Hash = sha256Hash;
        this.qrCodeData = qrCodeData;
        this.issuedAt = issuedAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }

    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getPayerName() { return payerName; }
    public void setPayerName(String payerName) { this.payerName = payerName; }

    public String getPayerMemberNumber() { return payerMemberNumber; }
    public void setPayerMemberNumber(String payerMemberNumber) { this.payerMemberNumber = payerMemberNumber; }

    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }

    public String getQrCodeData() { return qrCodeData; }
    public void setQrCodeData(String qrCodeData) { this.qrCodeData = qrCodeData; }

    public String getIssuedAt() { return issuedAt; }
    public void setIssuedAt(String issuedAt) { this.issuedAt = issuedAt; }
}
