package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_villages")
public class LocalVillage {
    @PrimaryKey
    private int id;
    private String code;
    private int cellId;
    private String name;

    public LocalVillage(int id, String code, int cellId, String name) {
        this.id = id;
        this.code = code;
        this.cellId = cellId;
        this.name = name;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public int getCellId() { return cellId; }
    public void setCellId(int cellId) { this.cellId = cellId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    @Override
    public String toString() {
        return name;
    }
}
