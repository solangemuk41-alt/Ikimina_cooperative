package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_cooperatives")
public class LocalCooperative {
    @PrimaryKey
    private long id;
    private String code;
    private String name;
    private String registrationNumber;
    private String category;
    private String province;
    private String district;
    private String sector;
    private String phone;
    private String email;
    private String status;
    private double minContribution;
    private double loanInterestRate;
    private long lastUpdated;

    public LocalCooperative(long id, String code, String name, String registrationNumber, String category,
                            String province, String district, String sector, String phone, String email,
                            String status, double minContribution, double loanInterestRate, long lastUpdated) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.registrationNumber = registrationNumber;
        this.category = category;
        this.province = province;
        this.district = district;
        this.sector = sector;
        this.phone = phone;
        this.email = email;
        this.status = status;
        this.minContribution = minContribution;
        this.loanInterestRate = loanInterestRate;
        this.lastUpdated = lastUpdated;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getMinContribution() { return minContribution; }
    public void setMinContribution(double minContribution) { this.minContribution = minContribution; }

    public double getLoanInterestRate() { return loanInterestRate; }
    public void setLoanInterestRate(double loanInterestRate) { this.loanInterestRate = loanInterestRate; }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }
}
