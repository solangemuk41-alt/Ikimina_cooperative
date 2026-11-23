package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_contribution_periods")
public class LocalContributionPeriod {
    @PrimaryKey
    private long id;
    private long cooperativeId;
    private String name;
    private String description;
    private String startDatetime;
    private String endDatetime;
    private String status;
    private boolean enableLoans;
    private double sharePrice;
    private double penaltyAmount;
    private int totalSharesCollected;
    private double totalAmountCollected;
    private int contributorsCount;
    private int nonContributorsCount;
    private String openedAt;
    private String closedAt;
    private String createdAt;

    public LocalContributionPeriod(long id, long cooperativeId, String name, String description,
                                   String startDatetime, String endDatetime, String status,
                                   boolean enableLoans, double sharePrice, double penaltyAmount,
                                   int totalSharesCollected, double totalAmountCollected,
                                   int contributorsCount, int nonContributorsCount,
                                   String openedAt, String closedAt, String createdAt) {
        this.id = id;
        this.cooperativeId = cooperativeId;
        this.name = name;
        this.description = description;
        this.startDatetime = startDatetime;
        this.endDatetime = endDatetime;
        this.status = status;
        this.enableLoans = enableLoans;
        this.sharePrice = sharePrice;
        this.penaltyAmount = penaltyAmount;
        this.totalSharesCollected = totalSharesCollected;
        this.totalAmountCollected = totalAmountCollected;
        this.contributorsCount = contributorsCount;
        this.nonContributorsCount = nonContributorsCount;
        this.openedAt = openedAt;
        this.closedAt = closedAt;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStartDatetime() { return startDatetime; }
    public void setStartDatetime(String startDatetime) { this.startDatetime = startDatetime; }

    public String getEndDatetime() { return endDatetime; }
    public void setEndDatetime(String endDatetime) { this.endDatetime = endDatetime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isEnableLoans() { return enableLoans; }
    public void setEnableLoans(boolean enableLoans) { this.enableLoans = enableLoans; }

    public double getSharePrice() { return sharePrice; }
    public void setSharePrice(double sharePrice) { this.sharePrice = sharePrice; }

    public double getPenaltyAmount() { return penaltyAmount; }
    public void setPenaltyAmount(double penaltyAmount) { this.penaltyAmount = penaltyAmount; }

    public int getTotalSharesCollected() { return totalSharesCollected; }
    public void setTotalSharesCollected(int totalSharesCollected) { this.totalSharesCollected = totalSharesCollected; }

    public double getTotalAmountCollected() { return totalAmountCollected; }
    public void setTotalAmountCollected(double totalAmountCollected) { this.totalAmountCollected = totalAmountCollected; }

    public int getContributorsCount() { return contributorsCount; }
    public void setContributorsCount(int contributorsCount) { this.contributorsCount = contributorsCount; }

    public int getNonContributorsCount() { return nonContributorsCount; }
    public void setNonContributorsCount(int nonContributorsCount) { this.nonContributorsCount = nonContributorsCount; }

    public String getOpenedAt() { return openedAt; }
    public void setOpenedAt(String openedAt) { this.openedAt = openedAt; }

    public String getClosedAt() { return closedAt; }
    public void setClosedAt(String closedAt) { this.closedAt = closedAt; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
