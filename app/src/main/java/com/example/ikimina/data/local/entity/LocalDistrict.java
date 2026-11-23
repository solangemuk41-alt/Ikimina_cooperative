package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_districts")
public class LocalDistrict {
    @PrimaryKey
    private int id;
    private String code;
    private int provinceId;
    private String name;

    public LocalDistrict(int id, String code, int provinceId, String name) {
        this.id = id;
        this.code = code;
        this.provinceId = provinceId;
        this.name = name;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public int getProvinceId() { return provinceId; }
    public void setProvinceId(int provinceId) { this.provinceId = provinceId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    @Override
    public String toString() {
        return name;
    }
}
